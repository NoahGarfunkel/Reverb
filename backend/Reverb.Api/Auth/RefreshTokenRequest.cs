namespace Reverb.Api.Auth;

public sealed class RefreshTokenRequest
{
    public required string RefreshToken { get; init; }
}
