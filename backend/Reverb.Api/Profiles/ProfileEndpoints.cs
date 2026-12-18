using System.Security.Claims;
using Microsoft.AspNetCore.Authentication.BearerToken;
using Reverb.Business.Profiles;

namespace Reverb.Api.Profiles;

public static class ProfileEndpoints
{
    public static void MapProfileEndpoints(this IEndpointRouteBuilder endpoints)
    {
        endpoints.MapGet("/profiles/me", GetAuthenticatedUserProfile)
            .WithTags("Profiles")
            .RequireAuthorization(policy => policy
                .AddAuthenticationSchemes(BearerTokenDefaults.AuthenticationScheme)
                .RequireAuthenticatedUser())
            .Produces<ProfileResponse>()
            .Produces(StatusCodes.Status401Unauthorized)
            .Produces(StatusCodes.Status403Forbidden);
    }

    private static async Task<IResult> GetAuthenticatedUserProfile(
        ClaimsPrincipal user,
        IProfilesRepository profilesRepository,
        CancellationToken cancellationToken)
    {
        if (!Guid.TryParse(user.FindFirstValue(ClaimTypes.NameIdentifier), out var userId) ||
            userId == Guid.Empty)
        {
            return TypedResults.Forbid(authenticationSchemes: [BearerTokenDefaults.AuthenticationScheme]);
        }

        var profile = await profilesRepository.GetProfileAsync(userId, cancellationToken);
        return profile is null
            ? TypedResults.Forbid(authenticationSchemes: [BearerTokenDefaults.AuthenticationScheme])
            : TypedResults.Ok(ProfileResponse.FromProfile(profile));
    }
}
