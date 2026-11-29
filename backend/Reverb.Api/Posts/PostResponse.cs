using Reverb.Business.Posts;

namespace Reverb.Api.Posts;

public record PostResponse(Guid Id, string Username, DateTime CreatedAt, string Body, int Likes)
{
    public static PostResponse FromPost(Post post) =>
        new(post.Id, post.Username, post.CreatedAt, post.Body, post.Likes);
}