using Microsoft.EntityFrameworkCore;
using Reverb.Business.Posts;
using Reverb.Data.Models;

namespace Reverb.Data.Repositories;

public class EfPostsRepository(ReverbDbContext dbContext) : IPostsRepository
{
    public async Task<CreatePostResult> CreatePostAsync(
        Guid authorId,
        string body,
        CancellationToken cancellationToken)
    {
        var author = await dbContext.Users
            .Where(user => user.UserGuid == authorId)
            .Select(user => new { user.Id, user.UserGuid, user.Username })
            .SingleOrDefaultAsync(cancellationToken);
        if (author is null)
        {
            return new CreatePostResult.UnknownAuthorId();
        }

        var entity = new PostEntity
        {
            AuthorId = author.Id,
            Body = body
        };

        dbContext.Posts.Add(entity);
        await dbContext.SaveChangesAsync(cancellationToken);

        return new CreatePostResult.Created(
            new Post(entity.PostGuid, author.UserGuid, author.Username, entity.CreatedAt, entity.Body, entity.LikedByUsers.Count));
    }

    public Task<Post?> GetPostAsync(Guid id, CancellationToken cancellationToken)
    {
        return dbContext.Posts
            .Where(post => post.PostGuid == id)
            .Select(post => new Post(post.PostGuid, post.Author.UserGuid, post.Author.Username, post.CreatedAt, post.Body, post.LikedByUsers.Count))
            .SingleOrDefaultAsync(cancellationToken);
    }

    public async Task<IReadOnlyList<Post>> GetPostsAsync(string? username, CancellationToken cancellationToken)
    {
        return await dbContext.Posts
            .Where(post => username == null || post.Author.Username == username)
            .OrderByDescending(post => post.CreatedAt)
            .ThenByDescending(post => post.Id)
            .Select(post => new Post(post.PostGuid, post.Author.UserGuid, post.Author.Username, post.CreatedAt, post.Body, post.LikedByUsers.Count))
            .ToListAsync(cancellationToken);
    }
}
