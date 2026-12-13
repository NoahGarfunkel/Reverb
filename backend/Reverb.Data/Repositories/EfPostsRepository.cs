using Microsoft.AspNetCore.Identity;
using Microsoft.EntityFrameworkCore;
using Reverb.Business.Posts;
using Reverb.Data.Models;

namespace Reverb.Data.Repositories;

public class EfPostsRepository(ReverbDbContext dbContext, ILookupNormalizer normalizer) : IPostsRepository
{
    public async Task<CreatePostResult> CreatePostAsync(
        Guid authorId,
        string body,
        CancellationToken cancellationToken)
    {
        var author = await dbContext.Users
            .Where(user => user.Id == authorId)
            .Select(user => new { user.Id, user.UserName })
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
            new Post(entity.PostGuid, author.Id, author.UserName!, entity.CreatedAt, entity.Body, entity.LikedByUsers.Count));
    }

    public Task<Post?> GetPostAsync(Guid id, CancellationToken cancellationToken)
    {
        return dbContext.Posts
            .Where(post => post.PostGuid == id)
            .Select(post => new Post(post.PostGuid, post.Author.Id, post.Author.UserName!, post.CreatedAt, post.Body, post.LikedByUsers.Count))
            .SingleOrDefaultAsync(cancellationToken);
    }

    public Task<IReadOnlyList<Post>> GetPostsAsync(string? username, CancellationToken cancellationToken)
    {
        var posts = dbContext.Posts.AsQueryable();
        if (username is not null)
        {
            var normalizedUsername = normalizer.NormalizeName(username);
            posts = posts.Where(post => post.Author.NormalizedUserName == normalizedUsername);
        }

        return LoadPostsAsync(posts, cancellationToken);
    }

    public Task<IReadOnlyList<Post>> GetPostsByAuthorIdAsync(Guid authorId, CancellationToken cancellationToken) =>
        LoadPostsAsync(dbContext.Posts.Where(post => post.AuthorId == authorId), cancellationToken);

    private static async Task<IReadOnlyList<Post>> LoadPostsAsync(IQueryable<PostEntity> posts, CancellationToken cancellationToken) =>
        await posts
            .OrderByDescending(post => post.CreatedAt)
            .ThenByDescending(post => post.Id)
            .Select(post => new Post(post.PostGuid, post.Author.Id, post.Author.UserName!, post.CreatedAt, post.Body, post.LikedByUsers.Count))
            .ToListAsync(cancellationToken);
}
