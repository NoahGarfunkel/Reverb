using System.Security.Claims;
using Microsoft.AspNetCore.Authentication.BearerToken;
using Reverb.Business.Posts;

namespace Reverb.Api.Posts;

public static class PostEndpoints
{
    public static void MapPostEndpoints(this IEndpointRouteBuilder endpoints)
    {
        var group = endpoints.MapGroup("/posts").WithTags("Posts");

        group.MapGet("", Get)
            .Produces<IEnumerable<PostResponse>>();

        group.MapGet("/me", GetAuthenticatedUserPosts)
            .RequireAuthorization(policy => policy.AddAuthenticationSchemes(BearerTokenDefaults.AuthenticationScheme).RequireAuthenticatedUser())
            .Produces<IEnumerable<PostResponse>>()
            .Produces(StatusCodes.Status401Unauthorized)
            .Produces(StatusCodes.Status403Forbidden);

        group.MapGet("/{id:guid}", GetById)
            .WithName("GetPostById")
            .Produces<PostResponse>()
            .Produces(StatusCodes.Status404NotFound);

        group.MapPost("", Create)
            .RequireAuthorization(policy => policy.AddAuthenticationSchemes(BearerTokenDefaults.AuthenticationScheme).RequireAuthenticatedUser())
            .Produces<PostResponse>(StatusCodes.Status201Created)
            .Produces<HttpValidationProblemDetails>(StatusCodes.Status400BadRequest)
            .Produces(StatusCodes.Status401Unauthorized)
            .Produces(StatusCodes.Status403Forbidden);
    }

    private static async Task<IResult> Get(
        string? username,
        IPostsRepository postsRepository,
        CancellationToken cancellationToken)
    {
        var posts = await postsRepository.GetPostsAsync(username, cancellationToken);
        return TypedResults.Ok(posts.Select(PostResponse.FromPost));
    }

    private static async Task<IResult> GetById(
        Guid id,
        IPostsRepository postsRepository,
        CancellationToken cancellationToken)
    {
        var post = await postsRepository.GetPostAsync(id, cancellationToken);
        return post is null
            ? TypedResults.NotFound()
            : TypedResults.Ok(PostResponse.FromPost(post));
    }

    private static async Task<IResult> GetAuthenticatedUserPosts(
        ClaimsPrincipal user,
        IPostsRepository postsRepository,
        CancellationToken cancellationToken)
    {
        if (!TryGetUserId(user, out var authorId))
        {
            return TypedResults.Forbid(authenticationSchemes: [BearerTokenDefaults.AuthenticationScheme]);
        }

        var posts = await postsRepository.GetPostsByAuthorIdAsync(authorId, cancellationToken);
        return TypedResults.Ok(posts.Select(PostResponse.FromPost));
    }

    private static async Task<IResult> Create(
        CreatePostRequest request,
        ClaimsPrincipal user,
        IPostsRepository postsRepository,
        CancellationToken cancellationToken)
    {
        if (!TryGetUserId(user, out var authorId))
        {
            return TypedResults.Forbid(authenticationSchemes: [BearerTokenDefaults.AuthenticationScheme]);
        }

        var result = await postsRepository.CreatePostAsync(authorId, request.Body, cancellationToken);
        return result switch
        {
            CreatePostResult.Created created => TypedResults.CreatedAtRoute(
                PostResponse.FromPost(created.Post),
                "GetPostById",
                new { id = created.Post.Id }),
            CreatePostResult.UnknownAuthorId => TypedResults.Forbid(authenticationSchemes: [BearerTokenDefaults.AuthenticationScheme]),
            _ => throw new InvalidOperationException($"Unhandled result type: {result.GetType().Name}."),
        };
    }

    private static bool TryGetUserId(ClaimsPrincipal user, out Guid userId) =>
        Guid.TryParse(user.FindFirstValue(ClaimTypes.NameIdentifier), out userId) && userId != Guid.Empty;
}
