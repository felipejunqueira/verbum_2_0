using System;
using System.Threading.Tasks;
using Microsoft.AspNetCore.SignalR;
using Verbum.Application.Services;
using Verbum.Application.Interfaces;

namespace Verbum.Api.Hubs;

public class DuelHub : Hub
{
    private readonly IMatchmakingQueue _matchmakingQueue;

    public DuelHub(IMatchmakingQueue matchmakingQueue)
    {
        _matchmakingQueue = matchmakingQueue;
    }

    public async Task JoinMatchmaking(string userId, string deckId)
    {
        _matchmakingQueue.Enqueue(new PlayerQueueItem 
        {
            ConnectionId = Context.ConnectionId,
            UserId = userId,
            Xp = 100, // TODO: Obter do banco
            QueuedAt = DateTime.UtcNow
        });

        await Clients.Caller.SendAsync("MatchmakingJoined", "Procurando oponente...");
    }

    public async Task PlayCard(Guid matchId, string cardId, int slotIndex)
    {
        // Aqui integraremos a CardDuelEngine para validar o turno no backend
        await Clients.Group(matchId.ToString()).SendAsync("CardPlayed", new { UserId = "123", CardId = cardId });
    }

    public async Task SendBattleEmote(Guid matchId, string emoteCode)
    {
        // Encaminha apenas para os membros do grupo/partida
        await Clients.OthersInGroup(matchId.ToString()).SendAsync("ReceiveEmote", emoteCode);
    }

    public async Task Surrender(Guid matchId)
    {
        await Clients.Group(matchId.ToString()).SendAsync("MatchEnded", "Oponente se rendeu.");
    }
    
    public async Task JoinSpectator(Guid matchId)
    {
        string groupName = $"Spectators_{matchId}";
        await Groups.AddToGroupAsync(Context.ConnectionId, groupName);
        await Clients.Caller.SendAsync("SpectatorJoined", "Você está assistindo ao duelo!");
    }

    public async Task SendSpectatorReaction(Guid matchId, string emojiCode)
    {
        // Envia a reação do espectador (👏, 🕊️, 🔥) para os jogadores e outros espectadores
        await Clients.Group(matchId.ToString()).SendAsync("ReceiveSpectatorReaction", emojiCode);
        await Clients.Group($"Spectators_{matchId}").SendAsync("ReceiveSpectatorReaction", emojiCode);
    }

    public async Task BroadcastState(Guid matchId, DuelState state)
    {
        // Mascara as mãos para evitar Ghosting pelos espectadores
        var maskedState = new 
        {
            state.PlayerHp,
            state.EnemyHp,
            // As cartas da mão seriam enviadas vazias ou apenas a quantidade
            IsSpectatorMasked = true
        };
        
        await Clients.Group($"Spectators_{matchId}").SendAsync("GameStateUpdated", maskedState);
    }
}
