using System.ComponentModel.DataAnnotations;

namespace Reverb.Api.Posts;

public record CreatePostRequest([Required] string Body, Guid UserGuid) : IValidatableObject
{
    public IEnumerable<ValidationResult> Validate(ValidationContext validationContext)
    {
        if (UserGuid == Guid.Empty)
        {
            yield return new ValidationResult(
                $"{nameof(UserGuid)} must not be empty.",
                [nameof(UserGuid)]);
        }
    }
}
