using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;
using Reverb.Data.Models;

namespace Reverb.Data.Configurations;

public class PostConfiguration : IEntityTypeConfiguration<PostEntity>
{
    public void Configure(EntityTypeBuilder<PostEntity> builder)
    {
        builder.HasIndex(post => post.PostGuid).IsUnique();

        builder.Property(post => post.CreatedAt).HasDefaultValueSql("now()");

        builder.HasOne(post => post.Author)
            .WithMany()
            .HasForeignKey(post => post.AuthorId);

        builder.HasMany(post => post.LikedByUsers)
            .WithMany()
            .UsingEntity<Dictionary<string, object>>(
                "PostLike",
                userRelationship => userRelationship.HasOne<UserEntity>()
                    .WithMany()
                    .HasForeignKey("UserId"),
                postRelationship => postRelationship.HasOne<PostEntity>()
                    .WithMany()
                    .HasForeignKey("PostId"),
                joinEntity =>
                {
                    joinEntity.ToTable("PostLikes");
                    joinEntity.HasKey("PostId", "UserId");
                });
    }
}
