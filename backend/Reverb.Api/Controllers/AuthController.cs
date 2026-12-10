using Microsoft.AspNetCore.Authentication.BearerToken;
using Microsoft.AspNetCore.Identity;
using Microsoft.AspNetCore.Mvc;
using Reverb.Api.Auth;
using Reverb.Data.Identity;

namespace Reverb.Api.Controllers;

[ApiController]
[Route("auth")]
public class AuthController(
    UserRegistrationService registrationService,
    IdentityAuthService authService) : ControllerBase
{
    [HttpPost("register")]
    public async Task<IActionResult> Register(CredentialsRequest request)
    {
        var result = await registrationService.RegisterAsync(request.Username, request.Password);

        if (!result.IdentityResult.Succeeded)
        {
            foreach (var error in result.IdentityResult.Errors)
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

        return Ok(new RegistrationResponse(result.UserId, result.Username));
    }

    [HttpPost("login")]
    [ProducesResponseType<AccessTokenResponse>(StatusCodes.Status200OK)]
    [ProducesResponseType(StatusCodes.Status401Unauthorized)]
    public async Task<IActionResult> Login(CredentialsRequest request)
    {
        var result = await authService.LoginAsync(request.Username, request.Password);
        return result.Succeeded ? new EmptyResult() : Unauthorized();
    }

    [HttpPost("refresh")]
    [ProducesResponseType<AccessTokenResponse>(StatusCodes.Status200OK)]
    [ProducesResponseType(StatusCodes.Status401Unauthorized)]
    public async Task<IActionResult> Refresh(RefreshTokenRequest request)
    {
        var userPrincipal = await authService.RefreshAsync(request.RefreshToken);
        if (userPrincipal is null)
        {
            return Challenge(BearerTokenDefaults.AuthenticationScheme);
        }

        return SignIn(userPrincipal, BearerTokenDefaults.AuthenticationScheme);
    }
}
