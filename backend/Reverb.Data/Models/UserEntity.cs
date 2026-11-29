namespace Reverb.Data.Models;

public class UserEntity
{
    public int Id { get; set; }
    public Guid UserGuid { get; set; } = Guid.CreateVersion7();
    public required string Username { get; set; }
}
