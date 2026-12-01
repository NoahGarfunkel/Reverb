using System.ComponentModel.DataAnnotations;

namespace Reverb.Api.Auth;

public record CredentialsRequest(
    [Required, StringLength(256)] string Username,
    [Required, StringLength(256)] string Password);
