using Reverb.Business.Profiles;

namespace Reverb.Api.Profiles;

public record ProfileResponse(string Username, int PostCount, string DisplayName, string Bio)
{
    public static ProfileResponse FromProfile(Profile profile) =>
        new(profile.Username, profile.PostCount, profile.DisplayName, profile.Bio);
}
