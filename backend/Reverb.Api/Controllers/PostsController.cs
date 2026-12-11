using System.Security.Claims;
using Microsoft.AspNetCore.Authentication.BearerToken;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Identity;
using Microsoft.AspNetCore.Mvc;
using Microsoft.Extensions.Options;
using Reverb.Api.Posts;
using Reverb.Business.Posts;

namespace Reverb.Api.Controllers;

[ApiController]
[Route("posts")]
public class PostsController(
    IPostsRepository postsRepository,
    IOptions<IdentityOptions> identityOptions) : ControllerBase
{
    [HttpGet]
    public async Task<ActionResult<IEnumerable<PostResponse>>> Get(
        [FromQuery] string? username,
        CancellationToken cancellationToken)
    {
        var posts = await postsRepository.GetPostsAsync(username, cancellationToken);

        return Ok(posts.Select(PostResponse.FromPost));
    }

    [HttpGet("{id:guid}")]
    [ProducesResponseType<PostResponse>(StatusCodes.Status200OK)]
    [ProducesResponseType(StatusCodes.Status404NotFound)]
    public async Task<ActionResult<PostResponse>> GetById(Guid id, CancellationToken cancellationToken)
    {
        var post = await postsRepository.GetPostAsync(id, cancellationToken);

        return post is null
            ? NotFound()
            : Ok(PostResponse.FromPost(post));
    }

    [HttpPost]
    [Authorize(AuthenticationSchemes = BearerTokenDefaults.AuthenticationScheme)]
    [ProducesResponseType<PostResponse>(StatusCodes.Status201Created)]
    [ProducesResponseType(StatusCodes.Status400BadRequest)]
    [ProducesResponseType(StatusCodes.Status401Unauthorized)]
    [ProducesResponseType(StatusCodes.Status403Forbidden)]
    public async Task<ActionResult<PostResponse>> Create(
        [FromBody] CreatePostRequest request,
        CancellationToken cancellationToken)
    {
        if (!Guid.TryParse(
                User.FindFirstValue(identityOptions.Value.ClaimsIdentity.UserIdClaimType),
                out var authorId) || authorId == Guid.Empty)
        {
            return Forbid();
        }

        var result = await postsRepository.CreatePostAsync(authorId, request.Body, cancellationToken);

        return result switch
        {
            CreatePostResult.Created created => CreatedAtAction(
                nameof(GetById),
                new { id = created.Post.Id },
                PostResponse.FromPost(created.Post)),
            CreatePostResult.UnknownAuthorId => Forbid(),
            _ => throw new InvalidOperationException(
                $"Unhandled result type: {result.GetType().Name}."),
        };
    }
}