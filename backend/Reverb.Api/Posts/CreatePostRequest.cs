using System.ComponentModel.DataAnnotations;

namespace Reverb.Api.Posts;

public record CreatePostRequest([Required] string Body, Guid AuthorId) : IValidatableObject
{
    public IEnumerable<ValidationResult> Validate(ValidationContext validationContext)
    {
        if (AuthorId == Guid.Empty)
        {
            yield return new ValidationResult(
                $"{nameof(AuthorId)} must not be empty.",
                [nameof(AuthorId)]);
        }
    }
}
