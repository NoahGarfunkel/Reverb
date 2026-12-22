using System.Security.Claims;
using Microsoft.AspNetCore.Authentication;
using Microsoft.AspNetCore.Authentication.BearerToken;
using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.Identity;
using Microsoft.Extensions.Logging.Abstractions;
using Microsoft.Extensions.Options;
using Moq;
using Reverb.Api.Auth;
using Reverb.Data.Models;

namespace Reverb.Api.UnitTests.Auth;

public sealed class IdentityAuthServiceTests
{
    private readonly Mock<SignInManager<UserEntity>> signInManager;
    private readonly Mock<IOptionsMonitor<BearerTokenOptions>> options = new();
    private readonly Mock<ISecureDataFormat<AuthenticationTicket>> protector = new();
    private readonly IdentityAuthService service;

    public IdentityAuthServiceTests()
    {
        var userManager = new UserManager<UserEntity>(
            store: Mock.Of<IUserStore<UserEntity>>(),
            optionsAccessor: Options.Create(new IdentityOptions()),
            passwordHasher: new PasswordHasher<UserEntity>(),
            userValidators: [],
            passwordValidators: [],
            keyNormalizer: new UpperInvariantLookupNormalizer(),
            errors: new IdentityErrorDescriber(),
            services: Mock.Of<IServiceProvider>(),
            logger: NullLogger<UserManager<UserEntity>>.Instance);

        signInManager = new Mock<SignInManager<UserEntity>>(
            userManager,
            new HttpContextAccessor(),
            Mock.Of<IUserClaimsPrincipalFactory<UserEntity>>(),
            Options.Create(new IdentityOptions()),
            NullLogger<SignInManager<UserEntity>>.Instance,
            Mock.Of<IAuthenticationSchemeProvider>(),
            Mock.Of<IUserConfirmation<UserEntity>>());
        options.Setup(monitor => monitor.Get(BearerTokenDefaults.AuthenticationScheme))
            .Returns(new BearerTokenOptions { RefreshTokenProtector = protector.Object });
        service = new IdentityAuthService(signInManager.Object, options.Object);
    }

    [Fact]
    public async Task LoginAsync_SignInSucceeds_UsesBearerSchemeAndReturnsSuccess()
    {
        signInManager.Setup(manager => manager.PasswordSignInAsync("alice", "password", false, true))
            .ReturnsAsync(SignInResult.Success);

        var result = await service.LoginAsync("alice", "password");

        Assert.Same(SignInResult.Success, result);
        Assert.Equal(BearerTokenDefaults.AuthenticationScheme, signInManager.Object.AuthenticationScheme);
        signInManager.Verify(manager => manager.PasswordSignInAsync("alice", "password", false, true), Times.Once);
    }

    [Fact]
    public async Task LoginAsync_SignInFails_ReturnsFailure()
    {
        signInManager.Setup(manager => manager.PasswordSignInAsync("alice", "password", false, true))
            .ReturnsAsync(SignInResult.Failed);

        var result = await service.LoginAsync("alice", "password");

        Assert.Same(SignInResult.Failed, result);
    }

    [Theory]
    [InlineData("")]
    [InlineData("  ")]
    public async Task RefreshAsync_BlankToken_ReturnsNullWithoutAccessingBearerOptions(string token)
    {
        var result = await service.RefreshAsync(token);

        Assert.Null(result);
        options.Verify(monitor => monitor.Get(It.IsAny<string>()), Times.Never);
    }

    [Fact]
    public async Task RefreshAsync_UnreadableTicket_ReturnsNull()
    {
        protector.Setup(format => format.Unprotect("invalid")).Returns((AuthenticationTicket?)null);

        var result = await service.RefreshAsync("invalid");

        Assert.Null(result);
        signInManager.Verify(manager => manager.ValidateSecurityStampAsync(It.IsAny<ClaimsPrincipal>()), Times.Never);
    }

    [Fact]
    public async Task RefreshAsync_MissingExpiration_ReturnsNull()
    {
        protector.Setup(format => format.Unprotect("token")).Returns(Ticket(null));

        var result = await service.RefreshAsync("token");

        Assert.Null(result);
        signInManager.Verify(manager => manager.ValidateSecurityStampAsync(It.IsAny<ClaimsPrincipal>()), Times.Never);
    }

    [Fact]
    public async Task RefreshAsync_ExpiredTicket_ReturnsNull()
    {
        protector.Setup(format => format.Unprotect("token")).Returns(Ticket(DateTimeOffset.UtcNow.AddDays(-1)));

        var result = await service.RefreshAsync("token");

        Assert.Null(result);
        signInManager.Verify(manager => manager.ValidateSecurityStampAsync(It.IsAny<ClaimsPrincipal>()), Times.Never);
    }

    [Fact]
    public async Task RefreshAsync_InvalidSecurityStamp_ReturnsNull()
    {
        var ticket = Ticket(DateTimeOffset.UtcNow.AddDays(1));
        protector.Setup(format => format.Unprotect("token")).Returns(ticket);
        signInManager.Setup(manager => manager.ValidateSecurityStampAsync(ticket.Principal))
            .ReturnsAsync((UserEntity?)null);

        var result = await service.RefreshAsync("token");

        Assert.Null(result);
        signInManager.Verify(manager => manager.CreateUserPrincipalAsync(It.IsAny<UserEntity>()), Times.Never);
    }

    [Fact]
    public async Task RefreshAsync_ValidTicket_ReturnsFreshUserPrincipal()
    {
        var ticket = Ticket(DateTimeOffset.UtcNow.AddDays(1));
        var user = new UserEntity
        {
            Id = Guid.NewGuid(),
            UserName = "alice",
            Profile = new ProfileEntity { DisplayName = "alice", Bio = "" }
        };
        var freshPrincipal = new ClaimsPrincipal(new ClaimsIdentity([new Claim(ClaimTypes.Name, "updated")]));
        protector.Setup(format => format.Unprotect("token")).Returns(ticket);
        signInManager.Setup(manager => manager.ValidateSecurityStampAsync(ticket.Principal)).ReturnsAsync(user);
        signInManager.Setup(manager => manager.CreateUserPrincipalAsync(user)).ReturnsAsync(freshPrincipal);

        var result = await service.RefreshAsync("token");

        Assert.Same(freshPrincipal, result);
        signInManager.Verify(manager => manager.ValidateSecurityStampAsync(ticket.Principal), Times.Once);
        signInManager.Verify(manager => manager.CreateUserPrincipalAsync(user), Times.Once);
    }

    private static AuthenticationTicket Ticket(DateTimeOffset? expiresUtc) =>
        new(new ClaimsPrincipal(new ClaimsIdentity()), new AuthenticationProperties { ExpiresUtc = expiresUtc }, "Bearer");
}
