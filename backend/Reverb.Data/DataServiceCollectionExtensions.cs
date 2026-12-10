using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.DependencyInjection;
using Reverb.Business.Posts;
using Reverb.Data.Identity;
using Reverb.Data.Repositories;

namespace Reverb.Data;

public static class DataServiceCollectionExtensions
{
    public static IServiceCollection AddData(this IServiceCollection services, string connectionString)
    {
        return services
            .AddDbContext<ReverbDbContext>(options =>
                options.UseNpgsql(connectionString))
            .AddScoped<IPostsRepository, EfPostsRepository>()
            .AddScoped<UserRegistrationService>();
    }
}
