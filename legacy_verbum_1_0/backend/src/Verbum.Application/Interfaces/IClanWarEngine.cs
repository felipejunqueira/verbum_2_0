using System;
using System.Linq;
using Verbum.Domain.Entities;
using Verbum.Domain.Enums;

namespace Verbum.Application.Interfaces;

public class ClanWarState
{
    public ClanSquad PlayerSquad { get; set; }
    public ClanSquad EnemySquad { get; set; }
    public int PlayerMoral { get; set; } = 100;
    public int EnemyMoral { get; set; } = 100;
    
    // Indica se uma muralha de oração está ativa neste turno
    public bool PlayerHasShield { get; set; } = false;
    public bool EnemyHasShield { get; set; } = false;
}

public class WarResult
{
    public int DamageDealt { get; set; }
    public int HealingDone { get; set; }
    public string BattleLog { get; set; }
}

public interface IClanWarEngine
{
    WarResult ExecuteOrder(ClanWarState state, TacticalOrder order, bool isPlayerAttacking);
}
