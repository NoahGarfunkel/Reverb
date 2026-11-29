using Microsoft.EntityFrameworkCore;
using Reverb.Data.Models;

namespace Reverb.Data;

internal static class SampleData
{
    private const string SchemaExistsSql = """
        SELECT to_regclass('"Users"') IS NOT NULL
           AND to_regclass('"Posts"') IS NOT NULL
           AND to_regclass('"PostLikes"') IS NOT NULL AS "Value"
        """;

    public static void Seed(ReverbDbContext context)
    {
        if (!context.Database.SqlQueryRaw<bool>(SchemaExistsSql).Single() || context.Users.Any())
            return;

        AddSampleData(context);
        context.SaveChanges();
    }

    public static async Task SeedAsync(ReverbDbContext context, CancellationToken cancellationToken)
    {
        if (!await context.Database.SqlQueryRaw<bool>(SchemaExistsSql).SingleAsync(cancellationToken) ||
            await context.Users.AnyAsync(cancellationToken))
            return;

        AddSampleData(context);
        await context.SaveChangesAsync(cancellationToken);
    }

    private static void AddSampleData(ReverbDbContext context)
    {
        var acegickmo = new UserEntity { UserGuid = Guid.Parse("01a2255b-0935-7d88-9975-df86d6f42dca"), Username = "acegickmo" };
        var luna = new UserEntity { UserGuid = Guid.Parse("01a2255b-0938-7cf2-9498-7a854ce5fc90"), Username = "luna" };
        var max = new UserEntity { UserGuid = Guid.Parse("01a2255b-0938-733c-9b20-071f7293a8fe"), Username = "max" };

        context.Users.AddRange(acegickmo, luna, max);
        context.Posts.AddRange(
            new PostEntity
            {
                PostGuid = Guid.Parse("01a2255b-0938-7d04-9952-66ec0e950adf"),
                Author = acegickmo,
                CreatedAt = new DateTime(2026, 11, 28, 10, 0, 0, DateTimeKind.Utc),
                Body = "Morning coffee and a new song.",
                LikedByUsers = [luna, max]
            },
            new PostEntity
            {
                PostGuid = Guid.Parse("01a2255b-0938-773d-b76f-46a2599d5c8c"),
                Author = luna,
                CreatedAt = new DateTime(2026, 11, 28, 10, 5, 0, DateTimeKind.Utc),
                Body = "The light is beautiful today.",
                LikedByUsers = [acegickmo]
            },
            new PostEntity
            {
                PostGuid = Guid.Parse("01a2255b-0938-76bf-9512-4458f604cabd"),
                Author = max,
                CreatedAt = new DateTime(2026, 11, 28, 10, 10, 0, DateTimeKind.Utc),
                Body = "Finally finished the book I started last week.",
                LikedByUsers = [luna]
            },
            new PostEntity
            {
                PostGuid = Guid.Parse("01a2255b-0938-725e-bb8e-924b9e35fe01"),
                Author = acegickmo,
                CreatedAt = new DateTime(2026, 11, 28, 10, 15, 0, DateTimeKind.Utc),
                Body = "A little progress is still progress.",
                LikedByUsers = [max]
            },
            new PostEntity
            {
                PostGuid = Guid.Parse("01a2255b-0938-708b-af9b-7d2081c5b477"),
                Author = luna,
                CreatedAt = new DateTime(2026, 11, 28, 10, 20, 0, DateTimeKind.Utc),
                Body = "Found a quiet place to think.",
                LikedByUsers = [acegickmo]
            },
            new PostEntity
            {
                PostGuid = Guid.Parse("01a2255b-0938-78aa-8ea1-cfeb11d1d928"),
                Author = max,
                CreatedAt = new DateTime(2026, 11, 28, 10, 25, 0, DateTimeKind.Utc),
                Body = "Weekend plans: fresh air and good food."
            });
    }
}
