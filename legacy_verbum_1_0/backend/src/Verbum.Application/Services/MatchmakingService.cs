using System;
using System.Collections.Concurrent;
using System.Threading;
using System.Threading.Tasks;
using Microsoft.Extensions.Hosting;
using Microsoft.Extensions.Logging;

namespace Verbum.Application.Services;

public class PlayerQueueItem
{
    public string ConnectionId { get; set; } = string.Empty;
    public string UserId { get; set; } = string.Empty;
    public int Xp { get; set; }
    public DateTime QueuedAt { get; set; }
}

public interface IMatchmakingQueue
{
    void Enqueue(PlayerQueueItem item);
    bool TryDequeue(out PlayerQueueItem? item);
    int Count { get; }
}

public class MatchmakingQueue : IMatchmakingQueue
{
    private readonly ConcurrentQueue<PlayerQueueItem> _queue = new();

    public void Enqueue(PlayerQueueItem item) => _queue.Enqueue(item);
    
    public bool TryDequeue(out PlayerQueueItem? item) => _queue.TryDequeue(out item);
    
    public int Count => _queue.Count;
}

public class MatchmakingWorker : BackgroundService
{
    private readonly IMatchmakingQueue _duelQueue;
    private readonly ILogger<MatchmakingWorker> _logger;

    public MatchmakingWorker(IMatchmakingQueue duelQueue, ILogger<MatchmakingWorker> logger)
    {
        _duelQueue = duelQueue;
        _logger = logger;
    }

    protected override async Task ExecuteAsync(CancellationToken stoppingToken)
    {
        _logger.LogInformation("MatchmakingWorker is starting.");

        while (!stoppingToken.IsCancellationRequested)
        {
            try 
            {
                // Process the queue
                if (_duelQueue.Count >= 2)
                {
                    _duelQueue.TryDequeue(out var player1);
                    _duelQueue.TryDequeue(out var player2);
                    
                    if (player1 != null && player2 != null)
                    {
                        // Aqui notificaríamos o Hub via injeção dependência (IHubContext)
                        // Para manter o Application limpo, podemos disparar um evento (MediatR) ou delegate.
                        _logger.LogInformation("Match found: {User1} vs {User2}", player1.UserId, player2.UserId);
                    }
                }
            }
            catch (Exception ex)
            {
                _logger.LogError(ex, "Error in Matchmaking loop");
            }
            
            await Task.Delay(1000, stoppingToken); // Tick a cada 1 segundo
        }
    }
}
