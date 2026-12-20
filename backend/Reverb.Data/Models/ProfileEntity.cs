namespace Reverb.Data.Models;

public class ProfileEntity
{
    public Guid UserId { get; set; }
    public UserEntity User { get; set; } = null!;
    public required string DisplayName { get; set; }
    public required string Bio { get; set; }
}
