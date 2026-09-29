using System;
using System.Threading.Tasks;
using Microsoft.AspNetCore.SignalR;

namespace Verbum.Api.Hubs;

public class RaidHub : Hub
{
    public async Task JoinRaid(string raidBossId)
    {
        // 4 jogadores sincronizados na mesma sala de Boss
        string groupName = $"Raid_{raidBossId}";
        await Groups.AddToGroupAsync(Context.ConnectionId, groupName);
        await Clients.Group(groupName).SendAsync("PlayerJoinedRaid", new { Message = "Um novo guerreiro se uniu à batalha contra o Chefe!" });
    }

    public async Task AttackBoss(string raidBossId, int damage)
    {
        string groupName = $"Raid_{raidBossId}";
        // Aqui o dano seria validado no backend usando a RaidEngine, 
        // descontando do HP global do Boss e repassando o estado atualizado.
        await Clients.Group(groupName).SendAsync("BossDamaged", new { DamageDealt = damage, User = Context.ConnectionId });
    }

    public async Task HealParty(string raidBossId, int amount)
    {
        string groupName = $"Raid_{raidBossId}";
        await Clients.Group(groupName).SendAsync("PartyHealed", new { Amount = amount, Healer = Context.ConnectionId });
    }
}
