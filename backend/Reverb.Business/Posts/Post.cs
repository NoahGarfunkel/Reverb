namespace Reverb.Business.Posts;

public record Post(Guid Id, Guid AuthorId, string Username, DateTime CreatedAt, string Body, int Likes);
