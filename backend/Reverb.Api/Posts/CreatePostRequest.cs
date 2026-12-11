using System.ComponentModel.DataAnnotations;

namespace Reverb.Api.Posts;

public record CreatePostRequest([Required] string Body);
