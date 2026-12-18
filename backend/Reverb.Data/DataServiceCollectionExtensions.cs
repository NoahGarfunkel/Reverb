using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.DependencyInjection;
using Reverb.Business.Posts;
using Reverb.Business.Profiles;
using Reverb.Data.Identity;
using Reverb.Data.Repositories;

namespace Reverb.Data;

public static class DataServiceCollectionExtensions
{
    public static IServiceCollection AddData(this IServiceCollection services, string connectionString) =>
        services
            .AddDbContext<ReverbDbContext>(options =>
                options.UseNpgsql(connectionString))
            .AddScoped<IPostsRepository, PostsRepository>()
            .AddScoped<IProfilesRepository, ProfilesRepository>()
            .AddScoped<UserRegistrationService>();
}
