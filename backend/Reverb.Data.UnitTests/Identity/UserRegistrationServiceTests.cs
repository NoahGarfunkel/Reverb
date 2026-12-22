using Microsoft.AspNetCore.Identity;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Logging.Abstractions;
using Microsoft.Extensions.Options;
using Moq;
using Npgsql;
using Reverb.Data.Identity;
using Reverb.Data.Models;

namespace Reverb.Data.UnitTests.Identity;

public sealed class UserRegistrationServiceTests
{
    private const string Username = "alice";
    private const string Password = "password";

    private readonly Mock<UserManager<UserEntity>> userManager = new(
        Mock.Of<IUserStore<UserEntity>>(),
        Options.Create(new IdentityOptions()),
        new PasswordHasher<UserEntity>(),
        Array.Empty<IUserValidator<UserEntity>>(),
        Array.Empty<IPasswordValidator<UserEntity>>(),
        new UpperInvariantLookupNormalizer(),
        new IdentityErrorDescriber(),
        Mock.Of<IServiceProvider>(),
        NullLogger<UserManager<UserEntity>>.Instance);
    private readonly UserRegistrationService service;

    public UserRegistrationServiceTests()
    {
        service = new UserRegistrationService(userManager.Object);
    }

    [Fact]
    public async Task RegisterAsync_IdentitySucceeds_CreatesUserAndDefaultProfile()
    {
        UserEntity? created = null;
        userManager.Setup(manager => manager.CreateAsync(It.IsAny<UserEntity>(), Password))
            .Callback<UserEntity, string>((user, _) => created = user)
            .ReturnsAsync(IdentityResult.Success);

        var result = await service.RegisterAsync(Username, Password);

        Assert.NotNull(created);
        Assert.NotEqual(Guid.Empty, created.Id);
        Assert.Equal(created.Id, result.UserId);
        Assert.Equal(Username, result.Username);
        Assert.Equal(Username, created.UserName);
        Assert.Equal(Username, created.Profile.DisplayName);
        Assert.Equal("", created.Profile.Bio);
        Assert.True(result.IdentityResult.Succeeded);
        userManager.Verify(manager => manager.CreateAsync(It.IsAny<UserEntity>(), Password), Times.Once);
    }

    [Fact]
    public async Task RegisterAsync_IdentityRejectsUser_ReturnsIdentityErrors()
    {
        var failure = IdentityResult.Failed(new IdentityError { Code = "InvalidUserName", Description = "Invalid username." });
        userManager.Setup(manager => manager.CreateAsync(It.IsAny<UserEntity>(), Password)).ReturnsAsync(failure);

        var result = await service.RegisterAsync("bad name", Password);

        Assert.False(result.IdentityResult.Succeeded);
        Assert.Equal("InvalidUserName", Assert.Single(result.IdentityResult.Errors).Code);
    }

    [Fact]
    public async Task RegisterAsync_DuplicateUsernameConstraint_ReturnsIdentityDuplicateError()
    {
        var databaseError = DatabaseException(PostgresErrorCodes.UniqueViolation, "UserNameIndex");
        userManager.Setup(manager => manager.CreateAsync(It.IsAny<UserEntity>(), It.IsAny<string>()))
            .ThrowsAsync(databaseError);

        var result = await service.RegisterAsync(Username, Password);

        Assert.False(result.IdentityResult.Succeeded);
        var error = Assert.Single(result.IdentityResult.Errors);
        Assert.Equal("DuplicateUserName", error.Code);
        Assert.Equal(new IdentityErrorDescriber().DuplicateUserName(Username).Description, error.Description);
        Assert.Equal(Username, result.Username);
    }

    [Theory]
    [InlineData(PostgresErrorCodes.UniqueViolation, "DifferentIndex")]
    [InlineData(PostgresErrorCodes.ForeignKeyViolation, "UserNameIndex")]
    public async Task RegisterAsync_PostgresErrorOtherThanUsernameUniqueViolation_RethrowsDatabaseError(string sqlState, string constraint)
    {
        var databaseError = DatabaseException(sqlState, constraint);
        userManager.Setup(manager => manager.CreateAsync(It.IsAny<UserEntity>(), It.IsAny<string>()))
            .ThrowsAsync(databaseError);

        var thrown = await Assert.ThrowsAsync<DbUpdateException>(() => service.RegisterAsync(Username, Password));

        Assert.Same(databaseError, thrown);
    }

    [Fact]
    public async Task RegisterAsync_DatabaseErrorWithoutInnerException_RethrowsDatabaseError()
    {
        var databaseError = new DbUpdateException("Database error");
        userManager.Setup(manager => manager.CreateAsync(It.IsAny<UserEntity>(), It.IsAny<string>()))
            .ThrowsAsync(databaseError);

        var thrown = await Assert.ThrowsAsync<DbUpdateException>(() => service.RegisterAsync(Username, Password));

        Assert.Same(databaseError, thrown);
    }

    private static DbUpdateException DatabaseException(string sqlState, string constraint) =>
        new("Database error", new PostgresException("Error", "ERROR", "ERROR", sqlState, constraintName: constraint));
}
