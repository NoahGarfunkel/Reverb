namespace Reverb.Business.Posts;

public record Post(Guid Id, string Username, DateTime CreatedAt, string Body, int Likes);
