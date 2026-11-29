using Microsoft.AspNetCore.Mvc;
using Reverb.Api.Posts;
using Reverb.Business.Posts;

namespace Reverb.Api.Controllers;

[ApiController]
[Route("posts")]
public class PostsController(IPostsRepository postsRepository) : ControllerBase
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
    [ProducesResponseType<PostResponse>(StatusCodes.Status201Created)]
    [ProducesResponseType(StatusCodes.Status400BadRequest)]
    public async Task<ActionResult<PostResponse>> Create(
        [FromBody] CreatePostRequest request,
        CancellationToken cancellationToken)
    {
        var result = await postsRepository.CreatePostAsync(request.UserGuid, request.Body, cancellationToken);

        switch (result)
        {
            case CreatePostResult.Created created:
                return CreatedAtAction(
                    nameof(GetById),
                    new { id = created.Post.Id },
                    PostResponse.FromPost(created.Post));
            case CreatePostResult.UnknownUserGuid:
                ModelState.AddModelError(
                    nameof(request.UserGuid),
                    $"{nameof(request.UserGuid)} must identify an existing user.");
                return ValidationProblem(ModelState);
            default:
                throw new InvalidOperationException($"Unhandled result type: {result?.GetType().Name ?? "null"}.");
        }
    }
}