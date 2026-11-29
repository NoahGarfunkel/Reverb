namespace Reverb.Data.Models;

public class PostEntity
{
    public int Id { get; set; }
    public Guid PostGuid { get; set; } = Guid.CreateVersion7();
    public int AuthorId { get; set; }
    public UserEntity Author { get; set; } = null!;
    public DateTime CreatedAt { get; set; }
    public required string Body { get; set; }
    public ICollection<UserEntity> LikedByUsers { get; set; } = new List<UserEntity>();
}