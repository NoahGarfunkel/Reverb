using Microsoft.EntityFrameworkCore;
using Reverb.Data.Configurations;
using Reverb.Data.Models;

namespace Reverb.Data;

public class ReverbDbContext(DbContextOptions<ReverbDbContext> options)
    : DbContext(options)
{
    public DbSet<PostEntity> Posts => Set<PostEntity>();
    public DbSet<UserEntity> Users => Set<UserEntity>();

    protected override void OnModelCreating(ModelBuilder modelBuilder)
    {
        modelBuilder.HasCollation("username_case_insensitive", locale: "und-u-ks-level2", provider: "icu", deterministic: false);
        modelBuilder.ApplyConfiguration(new PostConfiguration());
        modelBuilder.ApplyConfiguration(new UserConfiguration());
    }
}