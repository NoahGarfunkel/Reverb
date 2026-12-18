using Microsoft.AspNetCore.Identity;
using Reverb.Api.Auth;
using Reverb.Api.Posts;
using Reverb.Api.Profiles;
using Reverb.Data;
using Reverb.Data.Models;

var builder = WebApplication.CreateBuilder(args);

builder.Services.AddValidation();

builder.Services.AddOpenApi();

var connectionString = builder.Configuration.GetConnectionString("ReverbDb")
    ?? throw new InvalidOperationException("Connection string 'ReverbDb' not found.");

builder.Services.AddData(connectionString);

builder.Services.AddAuthentication()
    .AddBearerToken();
builder.Services.AddAuthorization();
builder.Services.AddIdentityCore<UserEntity>(options =>
{
    if (builder.Environment.IsDevelopment())
    {
        options.Password.RequiredLength = 1;
        options.Password.RequireDigit = false;
        options.Password.RequireLowercase = false;
        options.Password.RequireUppercase = false;
        options.Password.RequireNonAlphanumeric = false;
    }
})
    .AddEntityFrameworkStores<ReverbDbContext>()
    .AddSignInManager();
builder.Services.AddScoped<IdentityAuthService>();

var app = builder.Build();

if (app.Environment.IsDevelopment())
{
    app.MapOpenApi();

    app.UseSwaggerUI(options =>
    {
        options.SwaggerEndpoint("/openapi/v1.json", "v1");
        options.ConfigObject.AdditionalItems["operationsSorter"] = "method";
    });
}

app.UseAuthentication();
app.UseAuthorization();
app.MapAuthEndpoints();
app.MapPostEndpoints();
app.MapProfileEndpoints();

app.Run();
