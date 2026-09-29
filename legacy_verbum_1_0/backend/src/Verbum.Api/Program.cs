using Microsoft.AspNetCore.RateLimiting;
using Microsoft.AspNetCore.Builder;
using Microsoft.Extensions.DependencyInjection;
using Microsoft.Extensions.Hosting;
using Verbum.Api.Hubs;
using Verbum.Application.Services;

var builder = WebApplication.CreateBuilder(args);

// Configurar JSON e Controllers
builder.Services.AddControllers()
    .AddJsonOptions(options =>
    {
        options.JsonSerializerOptions.PropertyNamingPolicy = System.Text.Json.JsonNamingPolicy.CamelCase;
    });

builder.Services.AddEndpointsApiExplorer();
builder.Services.AddSwaggerGen();

// SignalR para Multiplayer P2P / Websockets
builder.Services.AddSignalR();

// Matchmaking Background Service
builder.Services.AddSingleton<IMatchmakingQueue, MatchmakingQueue>();
builder.Services.AddHostedService<MatchmakingWorker>();
builder.Services.AddSingleton<ITournamentService, TournamentService>();

// Habilitar CORS para o Frontend Web (PWA)
var allowedOrigins = builder.Configuration["AllowedOrigins"]?.Split(',') ?? new[] { "http://localhost:5500", "http://127.0.0.1:5500" };

builder.Services.AddCors(options =>
{
    options.AddDefaultPolicy(policy =>
    {
        policy.WithOrigins(allowedOrigins)
              .AllowAnyHeader()
              .AllowAnyMethod()
              .AllowCredentials();
    });
});

// Implementar Rate Limiting (Proteção contra Flood/DDoS)
builder.Services.AddRateLimiter(options =>
{
    options.AddFixedWindowLimiter("GlobalLimit", limiterOptions =>
    {
        limiterOptions.PermitLimit = 100;
        limiterOptions.Window = TimeSpan.FromSeconds(10);
        limiterOptions.QueueProcessingOrder = System.Threading.RateLimiting.QueueProcessingOrder.OldestFirst;
        limiterOptions.QueueLimit = 5;
    });
});

var app = builder.Build();

// Configure the HTTP request pipeline.
if (app.Environment.IsDevelopment())
{
    app.UseSwagger();
    app.UseSwaggerUI();
}

app.UseHttpsRedirection();
app.UseCors();

// Configurar Headers de Isolamento para suportar SharedArrayBuffer (Web Workers)
app.Use(async (context, next) =>
{
    context.Response.Headers.Append("Cross-Origin-Opener-Policy", "same-origin");
    context.Response.Headers.Append("Cross-Origin-Embedder-Policy", "require-corp");
    await next();
});

app.UseRateLimiter(); // Ativar Middleware de Rate Limiting
app.UseAuthorization();

// Mapear Rotas REST
app.MapControllers();

// Mapear Hubs do SignalR
app.MapHub<DuelHub>("/hubs/duel");
app.MapHub<ClanWarHub>("/hubs/clanwar");
app.MapHub<RaidHub>("/hubs/raid");
app.MapHub<TournamentHub>("/hubs/tournament");

app.MapGet("/healthz", () => Results.Ok(new { Status = "Healthy", Timestamp = DateTime.UtcNow }));

app.Run();
