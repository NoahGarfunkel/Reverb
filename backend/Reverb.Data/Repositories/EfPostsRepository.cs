using Microsoft.EntityFrameworkCore;
using Reverb.Business.Posts;
using Reverb.Data.Models;

namespace Reverb.Data.Repositories;

public class EfPostsRepository(ReverbDbContext dbContext) : IPostsRepository
{
    public async Task<CreatePostResult> CreatePostAsync(
        Guid userGuid,
        string body,
        CancellationToken cancellationToken)
    {
        var author = await dbContext.Users
            .Where(user => user.UserGuid == userGuid)
            .Select(user => new { user.Id, user.Username })
            .SingleOrDefaultAsync(cancellationToken);
        if (author is null)
        {
            return new CreatePostResult.UnknownUserGuid();
        }

        var entity = new PostEntity
        {
            AuthorId = author.Id,
            Body = body
        };

        dbContext.Posts.Add(entity);
        await dbContext.SaveChangesAsync(cancellationToken);

        return new CreatePostResult.Created(
            new Post(entity.PostGuid, author.Username, entity.CreatedAt, entity.Body, entity.LikedByUsers.Count));
    }

    public Task<Post?> GetPostAsync(Guid id, CancellationToken cancellationToken)
    {
        return dbContext.Posts
            .Where(post => post.PostGuid == id)
            .Select(post => new Post(post.PostGuid, post.Author.Username, post.CreatedAt, post.Body, post.LikedByUsers.Count))
            .SingleOrDefaultAsync(cancellationToken);
    }

    public async Task<IReadOnlyList<Post>> GetPostsAsync(string? username, CancellationToken cancellationToken)
    {
        return await dbContext.Posts
            .Where(post => username == null || post.Author.Username == username)
            .OrderByDescending(post => post.CreatedAt)
            .ThenByDescending(post => post.Id)
            .Select(post => new Post(post.PostGuid, post.Author.Username, post.CreatedAt, post.Body, post.LikedByUsers.Count))
            .ToListAsync(cancellationToken);
    }
}
