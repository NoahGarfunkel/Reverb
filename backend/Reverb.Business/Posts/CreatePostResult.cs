namespace Reverb.Business.Posts;

public closed class CreatePostResult
{
    private CreatePostResult()
    {
    }

    public sealed class Created(Post post) : CreatePostResult
    {
        public Post Post { get; } = post;
    }

    public sealed class UnknownAuthorId : CreatePostResult;
}
