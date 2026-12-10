using Microsoft.AspNetCore.Identity;

namespace Reverb.Data.Identity;

public record UserRegistrationResult(Guid UserId, string Username, IdentityResult IdentityResult);
