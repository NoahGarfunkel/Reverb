using Microsoft.AspNetCore.Identity;

namespace Reverb.Data.Models;

public class UserEntity : IdentityUser<Guid>
{
    public required ProfileEntity Profile { get; set; }
}
