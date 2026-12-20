namespace Reverb.Business.Profiles;

public interface IProfilesRepository
{
    Task<Profile?> GetProfileAsync(Guid userId, CancellationToken cancellationToken);
    Task<Profile?> UpdateProfileAsync(Guid userId, string displayName, string bio, CancellationToken cancellationToken);
}
