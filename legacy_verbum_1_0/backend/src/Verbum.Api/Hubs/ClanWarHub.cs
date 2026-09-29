using System;
using System.Threading.Tasks;
using Microsoft.AspNetCore.SignalR;

namespace Verbum.Api.Hubs;

public class ClanWarHub : Hub
{
    public async Task JoinMatchmaking(string userId, string clanId)
    {
        // Fila separada para Clan War
        await Clients.Caller.SendAsync("MatchmakingJoined", "Procurando esquadrão oponente...");
    }

    public async Task ExecuteTacticalOrder(Guid matchId, string orderId)
    {
        // Integração com ClanWarEngine (Fase 1)
        await Clients.Group(matchId.ToString()).SendAsync("OrderExecuted", new { Order = orderId, Log = "Muralha de oração levantada!" });
    }
}
