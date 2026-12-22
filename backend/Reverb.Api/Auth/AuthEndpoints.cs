using Microsoft.AspNetCore.Authentication.BearerToken;
using Reverb.Data.Identity;

namespace Reverb.Api.Auth;

public static class AuthEndpoints
{
    public static void MapAuthEndpoints(this IEndpointRouteBuilder endpoints)
    {
        var group = endpoints.MapGroup("/auth").WithTags("Auth");

        group.MapPost("/register", Register)
            .Produces<AccessTokenResponse>()
            .Produces<HttpValidationProblemDetails>(StatusCodes.Status400BadRequest, "application/json", "application/problem+json")
            .Produces(StatusCodes.Status401Unauthorized);

        group.MapPost("/login", Login)
            .Produces<AccessTokenResponse>()
            .Produces<HttpValidationProblemDetails>(StatusCodes.Status400BadRequest)
            .Produces(StatusCodes.Status401Unauthorized);

        group.MapPost("/refresh", Refresh)
            .Produces<AccessTokenResponse>()
            .Produces(StatusCodes.Status400BadRequest)
            .Produces(StatusCodes.Status401Unauthorized)
            .WithDescription(
                "A 401 response means the refresh credential was rejected and the session cannot be renewed (for example, because it is invalid, expired, or revoked).");
    }

    private static async Task<IResult> Register(
        CredentialsRequest request,
        UserRegistrationService registrationService,
        IdentityAuthService authService)
    {
        var registerResult = await registrationService.RegisterAsync(request.Username, request.Password);
        if (!registerResult.IdentityResult.Succeeded)
        {
            var errors = registerResult.IdentityResult.Errors
                .GroupBy(error => error.Code)
                .ToDictionary(
                    group => group.Key,
                    group => group.Select(error => error.Description).ToArray());

            return TypedResults.ValidationProblem(errors);
        }

        var loginResult = await authService.LoginAsync(request.Username, request.Password);
        return loginResult.Succeeded ? TypedResults.Empty : TypedResults.Unauthorized();
    }

    private static async Task<IResult> Login(CredentialsRequest request, IdentityAuthService authService)
    {
        var loginResult = await authService.LoginAsync(request.Username, request.Password);
        return loginResult.Succeeded ? TypedResults.Empty : TypedResults.Unauthorized();
    }

    private static async Task<IResult> Refresh(RefreshTokenRequest request, IdentityAuthService authService)
    {
        var userPrincipal = await authService.RefreshAsync(request.RefreshToken);
        return userPrincipal is null
            ? TypedResults.Challenge(authenticationSchemes: [BearerTokenDefaults.AuthenticationScheme])
            : TypedResults.SignIn(userPrincipal, authenticationScheme: BearerTokenDefaults.AuthenticationScheme);
    }
}
