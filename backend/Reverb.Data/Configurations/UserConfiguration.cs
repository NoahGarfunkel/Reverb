using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;
using Reverb.Data.Models;

namespace Reverb.Data.Configurations;

public class UserConfiguration : IEntityTypeConfiguration<UserEntity>
{
    public void Configure(EntityTypeBuilder<UserEntity> builder)
    {
        builder.Property(user => user.Username).UseCollation("username_case_insensitive");
        builder.HasIndex(user => user.UserGuid).IsUnique();
        builder.HasIndex(user => user.Username).IsUnique();
    }
}
