namespace Reverb.Business.Profiles;

public interface IProfilesRepository
{
    Task<Profile?> GetProfileAsync(Guid userId, CancellationToken cancellationToken);
}
