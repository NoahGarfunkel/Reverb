using Microsoft.AspNetCore.Authentication.BearerToken;
using Microsoft.AspNetCore.Identity;
using Reverb.Data.Identity;

namespace Reverb.Api.Auth;

public static class AuthEndpoints
{
    public static void MapAuthEndpoints(this IEndpointRouteBuilder endpoints)
    {
        var group = endpoints.MapGroup("/auth").WithTags("Auth");

        group.MapPost("/register", Register)
            .Produces<RegistrationResponse>()
            .Produces<HttpValidationProblemDetails>(StatusCodes.Status400BadRequest, "application/json", "application/problem+json");

        group.MapPost("/login", Login)
            .Produces<AccessTokenResponse>()
            .Produces<HttpValidationProblemDetails>(StatusCodes.Status400BadRequest)
            .Produces(StatusCodes.Status401Unauthorized);

        group.MapPost("/refresh", Refresh)
            .Produces<AccessTokenResponse>()
            .Produces(StatusCodes.Status400BadRequest)
            .Produces(StatusCodes.Status401Unauthorized);
    }

    private static async Task<IResult> Register(
        CredentialsRequest request,
        UserRegistrationService registrationService)
    {
        var result = await registrationService.RegisterAsync(request.Username, request.Password);
        if (!result.IdentityResult.Succeeded)
        {
            var errors = new Dictionary<string, List<string>>();
            foreach (var error in result.IdentityResult.Errors)
            {
                var key = error.Code switch
                {
                    nameof(IdentityErrorDescriber.DuplicateUserName) or
                    nameof(IdentityErrorDescriber.InvalidUserName) => nameof(request.Username),
                    var code when code.StartsWith("Password", StringComparison.Ordinal) => nameof(request.Password),
                    _ => error.Code
                };
                if (!errors.TryGetValue(key, out var messages))
                {
                    messages = [];
                    errors.Add(key, messages);
                }
                messages.Add(error.Description);
            }

            return TypedResults.ValidationProblem(errors.ToDictionary(entry => entry.Key, entry => entry.Value.ToArray()));
        }

        return TypedResults.Ok(new RegistrationResponse(result.UserId, result.Username));
    }

    private static async Task<IResult> Login(CredentialsRequest request, IdentityAuthService authService)
    {
        var result = await authService.LoginAsync(request.Username, request.Password);
        return result.Succeeded ? TypedResults.Empty : TypedResults.Unauthorized();
    }

    private static async Task<IResult> Refresh(RefreshTokenRequest request, IdentityAuthService authService)
    {
        var userPrincipal = await authService.RefreshAsync(request.RefreshToken);
        return userPrincipal is null
            ? TypedResults.Challenge(authenticationSchemes: [BearerTokenDefaults.AuthenticationScheme])
            : TypedResults.SignIn(userPrincipal, authenticationScheme: BearerTokenDefaults.AuthenticationScheme);
    }
}
