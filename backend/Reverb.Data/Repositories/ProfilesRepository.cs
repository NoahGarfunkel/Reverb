using Microsoft.EntityFrameworkCore;
using Reverb.Business.Profiles;

namespace Reverb.Data.Repositories;

public class ProfilesRepository(ReverbDbContext dbContext) : IProfilesRepository
{
    public Task<Profile?> GetProfileAsync(Guid userId, CancellationToken cancellationToken) =>
        dbContext.Profiles
            .Where(profile => profile.UserId == userId)
            .Select(profile => new Profile(
                profile.User.UserName!,
                dbContext.Posts.Count(post => post.AuthorId == profile.UserId),
                profile.DisplayName,
                profile.Bio))
            .SingleOrDefaultAsync(cancellationToken);

    public async Task<Profile?> UpdateProfileAsync(
        Guid userId, string displayName, string bio, CancellationToken cancellationToken)
    {
        var profile = await dbContext.Profiles
            .SingleOrDefaultAsync(profile => profile.UserId == userId, cancellationToken);
        if (profile is null)
        {
            return null;
        }

        profile.DisplayName = displayName;
        profile.Bio = bio;
        await dbContext.SaveChangesAsync(cancellationToken);

        return await GetProfileAsync(userId, cancellationToken);
    }
}
