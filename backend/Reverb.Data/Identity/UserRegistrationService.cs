using Microsoft.AspNetCore.Identity;
using Microsoft.EntityFrameworkCore;
using Npgsql;
using Reverb.Data.Models;

namespace Reverb.Data.Identity;

public class UserRegistrationService(UserManager<UserEntity> userManager)
{
    public async Task<UserRegistrationResult> RegisterAsync(string username, string password)
    {
        var user = new UserEntity
        {
            Id = Guid.CreateVersion7(),
            UserName = username,
            Profile = new ProfileEntity
            {
                DisplayName = username,
                Bio = string.Empty
            }
        };

        try
        {
            return new UserRegistrationResult(user.Id, username, await userManager.CreateAsync(user, password));
        }
        catch (DbUpdateException ex) when (ex.InnerException is PostgresException
            { SqlState: PostgresErrorCodes.UniqueViolation, ConstraintName: "UserNameIndex" })
        {
            return new UserRegistrationResult(
                user.Id, username, IdentityResult.Failed(userManager.ErrorDescriber.DuplicateUserName(username)));
        }
    }
}
