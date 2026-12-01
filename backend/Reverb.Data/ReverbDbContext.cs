using Microsoft.AspNetCore.Identity.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore;
using Reverb.Data.Configurations;
using Reverb.Data.Models;

namespace Reverb.Data;

public class ReverbDbContext(DbContextOptions<ReverbDbContext> options)
    : IdentityUserContext<UserEntity, Guid>(options)
{
    public DbSet<PostEntity> Posts => Set<PostEntity>();

    protected override void OnModelCreating(ModelBuilder modelBuilder)
    {
        base.OnModelCreating(modelBuilder);

        modelBuilder.Entity<UserEntity>().ToTable("Users");

        modelBuilder.ApplyConfiguration(new PostConfiguration());
    }
}