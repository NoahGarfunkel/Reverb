using Reverb.Business.Profiles;

namespace Reverb.Api.Profiles;

public record ProfileResponse(string Username, int PostCount)
{
    public static ProfileResponse FromProfile(Profile profile) =>
        new(profile.Username, profile.PostCount);
}
