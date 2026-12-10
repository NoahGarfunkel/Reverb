using System.Security.Claims;
using Microsoft.AspNetCore.Authentication.BearerToken;
using Microsoft.AspNetCore.Identity;
using Microsoft.Extensions.Options;
using Reverb.Data.Models;

namespace Reverb.Api.Auth;

public class IdentityAuthService(
    SignInManager<UserEntity> signInManager,
    IOptionsMonitor<BearerTokenOptions> bearerTokenOptionsMonitor)
{
    /// <summary>
    /// On successful sign-in, writes the bearer-token response to the HTTP response.
    /// </summary>
    public Task<SignInResult> LoginAsync(string username, string password)
    {
        signInManager.AuthenticationScheme = BearerTokenDefaults.AuthenticationScheme;

        return signInManager.PasswordSignInAsync(
            username, password, isPersistent: false, lockoutOnFailure: true);
    }

    public async Task<ClaimsPrincipal?> RefreshAsync(string refreshToken)
    {
        if (string.IsNullOrWhiteSpace(refreshToken))
        {
            return null;
        }

        var bearerTokenOptions = bearerTokenOptionsMonitor.Get(BearerTokenDefaults.AuthenticationScheme);
        var authenticationTicket = bearerTokenOptions.RefreshTokenProtector.Unprotect(refreshToken);
        
        var expiresUtc = authenticationTicket?.Properties?.ExpiresUtc;
        if (authenticationTicket is null || !expiresUtc.HasValue ||
            TimeProvider.System.GetUtcNow() >= expiresUtc.Value)
        {
            return null;
        }

        var user = await signInManager.ValidateSecurityStampAsync(authenticationTicket.Principal);
        if (user is null)
        {
            return null;
        }

        return await signInManager.CreateUserPrincipalAsync(user);
    }
}
