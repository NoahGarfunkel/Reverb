using Microsoft.AspNetCore.Identity;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using Npgsql;
using Reverb.Api.Auth;
using Reverb.Data.Models;

namespace Reverb.Api.Controllers;

[ApiController]
[Route("auth")]
public class AuthController(
    UserManager<UserEntity> userManager) : ControllerBase
{
    [HttpPost("register")]
    public async Task<IActionResult> Register(CredentialsRequest request)
    {
        var user = new UserEntity
        {
            Id = Guid.CreateVersion7(),
            UserName = request.Username
        };

        IdentityResult result;
        try
        {
            result = await userManager.CreateAsync(user, request.Password);
        }
        catch (DbUpdateException ex) when (ex.InnerException is PostgresException
            { SqlState: PostgresErrorCodes.UniqueViolation, ConstraintName: "UserNameIndex" })
        {
            ModelState.AddModelError(nameof(request.Username), "That username is already in use.");
            return ValidationProblem(ModelState);
        }

        if (!result.Succeeded)
        {
            foreach (var error in result.Errors)
            {
                var key = error.Code switch
                {
                    nameof(IdentityErrorDescriber.DuplicateUserName) or
                    nameof(IdentityErrorDescriber.InvalidUserName) => nameof(request.Username),
                    var code when code.StartsWith("Password", StringComparison.Ordinal) => nameof(request.Password),
                    _ => error.Code
                };
                ModelState.AddModelError(key, error.Description);
            }

            return ValidationProblem(ModelState);
        }

        return Ok(new UserResponse(user.Id, request.Username));
    }
}
