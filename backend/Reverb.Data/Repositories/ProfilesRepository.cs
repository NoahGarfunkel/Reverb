using Microsoft.EntityFrameworkCore;
using Reverb.Business.Profiles;

namespace Reverb.Data.Repositories;

public class ProfilesRepository(ReverbDbContext dbContext) : IProfilesRepository
{
    public Task<Profile?> GetProfileAsync(Guid userId, CancellationToken cancellationToken) =>
        dbContext.Users
            .Where(user => user.Id == userId)
            .Select(user => new Profile(
                user.UserName!,
                dbContext.Posts.Count(post => post.AuthorId == user.Id)))
            .SingleOrDefaultAsync(cancellationToken);
}
