using System;
using System.Collections.Concurrent;
using System.Collections.Generic;
using System.Threading.Tasks;

namespace Verbum.Application.Services;

public class TournamentMatch
{
    public string Player1Id { get; set; } = string.Empty;
    public string Player2Id { get; set; } = string.Empty;
    public string WinnerId { get; set; } = string.Empty;
    public Guid MatchId { get; set; } = Guid.NewGuid();
}

public class TournamentBracket
{
    public string TournamentId { get; set; } = Guid.NewGuid().ToString();
    public List<TournamentMatch> Matches { get; set; } = new();
    public string Status { get; set; } = "AwaitingPlayers";
    public int MaxPlayers { get; set; } = 8;
    public ConcurrentBag<string> RegisteredPlayers { get; set; } = new();
}

public interface ITournamentService
{
    Task<TournamentBracket> JoinTournamentAsync(string userId);
    Task SetMatchWinnerAsync(string tournamentId, Guid matchId, string winnerId);
}

public class TournamentService : ITournamentService
{
    private TournamentBracket _activeBracket = new();

    public async Task<TournamentBracket> JoinTournamentAsync(string userId)
    {
        if (_activeBracket.RegisteredPlayers.Count < _activeBracket.MaxPlayers)
        {
            _activeBracket.RegisteredPlayers.Add(userId);
            
            if (_activeBracket.RegisteredPlayers.Count == _activeBracket.MaxPlayers)
            {
                _activeBracket.Status = "InProgress";
                GenerateInitialMatches();
            }
        }
        
        return await Task.FromResult(_activeBracket);
    }

    private void GenerateInitialMatches()
    {
        var players = _activeBracket.RegisteredPlayers.ToArray();
        for (int i = 0; i < players.Length; i += 2)
        {
            _activeBracket.Matches.Add(new TournamentMatch
            {
                Player1Id = players[i],
                Player2Id = players[i + 1]
            });
        }
    }

    public async Task SetMatchWinnerAsync(string tournamentId, Guid matchId, string winnerId)
    {
        // Simplificação: apenas avança o vencedor. Na prática, criaria as próximas chaves.
        foreach (var match in _activeBracket.Matches)
        {
            if (match.MatchId == matchId)
            {
                match.WinnerId = winnerId;
                break;
            }
        }
        await Task.CompletedTask;
    }
}
