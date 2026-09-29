using System;
using System.Threading.Tasks;
using Microsoft.AspNetCore.SignalR;
using Verbum.Application.Services;

namespace Verbum.Api.Hubs;

public class TournamentHub : Hub
{
    private readonly ITournamentService _tournamentService;

    public TournamentHub(ITournamentService tournamentService)
    {
        _tournamentService = tournamentService;
    }

    public async Task JoinTournament(string userId)
    {
        var bracket = await _tournamentService.JoinTournamentAsync(userId);
        
        await Clients.Caller.SendAsync("TournamentStatus", new 
        { 
            Status = bracket.Status, 
            RegisteredPlayers = bracket.RegisteredPlayers.Count 
        });

        if (bracket.Status == "InProgress")
        {
            // Dispara para todos que o torneio começou
            await Clients.All.SendAsync("TournamentStarted", bracket.Matches);
        }
    }
}
