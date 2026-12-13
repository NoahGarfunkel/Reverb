namespace Reverb.Business.Posts;

public interface IPostsRepository
{
    Task<CreatePostResult> CreatePostAsync(
        Guid authorId,
        string body,
        CancellationToken cancellationToken);

    Task<Post?> GetPostAsync(Guid id, CancellationToken cancellationToken);

    Task<IReadOnlyList<Post>> GetPostsAsync(string? username, CancellationToken cancellationToken);

    Task<IReadOnlyList<Post>> GetPostsByAuthorIdAsync(Guid authorId, CancellationToken cancellationToken);
}
