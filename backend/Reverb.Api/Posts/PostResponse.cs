using Reverb.Business.Posts;

namespace Reverb.Api.Posts;

public record PostResponse(Guid Id, Guid AuthorId, string Username, DateTime CreatedAt, string Body, int Likes)
{
    public static PostResponse FromPost(Post post) =>
        new(post.Id, post.AuthorId, post.Username, post.CreatedAt, post.Body, post.Likes);
}