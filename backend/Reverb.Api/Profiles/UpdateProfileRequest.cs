using System.ComponentModel.DataAnnotations;

namespace Reverb.Api.Profiles;

public record UpdateProfileRequest(
    [Required] string DisplayName,
    [Required(AllowEmptyStrings = true)] string Bio);
