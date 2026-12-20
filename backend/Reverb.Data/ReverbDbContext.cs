using Microsoft.AspNetCore.Identity.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore;
using Reverb.Data.Configurations;
using Reverb.Data.Models;

namespace Reverb.Data;

public class ReverbDbContext(DbContextOptions<ReverbDbContext> options)
    : IdentityUserContext<UserEntity, Guid>(options)
{
    public DbSet<PostEntity> Posts => Set<PostEntity>();
    public DbSet<ProfileEntity> Profiles => Set<ProfileEntity>();

    protected override void OnModelCreating(ModelBuilder modelBuilder)
    {
        base.OnModelCreating(modelBuilder);

        modelBuilder.ApplyConfiguration(new PostConfiguration());
        modelBuilder.ApplyConfiguration(new ProfileConfiguration());
    }
}