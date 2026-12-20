using System.Security.Claims;
using Microsoft.AspNetCore.Authentication.BearerToken;
using Reverb.Business.Profiles;

namespace Reverb.Api.Profiles;

public static class ProfileEndpoints
{
    public static void MapProfileEndpoints(this IEndpointRouteBuilder endpoints)
    {
        endpoints.MapGet("/profiles/me", GetCurrentUserProfile)
            .WithTags("Profiles")
            .RequireAuthorization(policy => policy
                .AddAuthenticationSchemes(BearerTokenDefaults.AuthenticationScheme)
                .RequireAuthenticatedUser())
            .Produces<ProfileResponse>()
            .Produces(StatusCodes.Status401Unauthorized)
            .Produces(StatusCodes.Status403Forbidden);

        endpoints.MapPut("/profiles/me", UpdateCurrentUserProfile)
            .WithTags("Profiles")
            .RequireAuthorization(policy => policy
                .AddAuthenticationSchemes(BearerTokenDefaults.AuthenticationScheme)
                .RequireAuthenticatedUser())
            .Produces<ProfileResponse>()
            .Produces<HttpValidationProblemDetails>(StatusCodes.Status400BadRequest)
            .Produces(StatusCodes.Status401Unauthorized)
            .Produces(StatusCodes.Status403Forbidden)
            .Produces(StatusCodes.Status404NotFound);
    }

    private static async Task<IResult> GetCurrentUserProfile(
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

    private static async Task<IResult> UpdateCurrentUserProfile(
        UpdateProfileRequest request,
        ClaimsPrincipal user,
        IProfilesRepository profilesRepository,
        CancellationToken cancellationToken)
    {
        if (!Guid.TryParse(user.FindFirstValue(ClaimTypes.NameIdentifier), out var userId) ||
            userId == Guid.Empty)
        {
            return TypedResults.Forbid(authenticationSchemes: [BearerTokenDefaults.AuthenticationScheme]);
        }

        var profile = await profilesRepository.UpdateProfileAsync(
            userId, request.DisplayName, request.Bio, cancellationToken);

        return profile is null
            ? TypedResults.NotFound()
            : TypedResults.Ok(ProfileResponse.FromProfile(profile));
    }
}
