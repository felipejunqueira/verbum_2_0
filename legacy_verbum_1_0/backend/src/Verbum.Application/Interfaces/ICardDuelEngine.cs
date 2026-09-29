using System.Collections.Generic;
using Verbum.Domain.Entities;
using Verbum.Domain.Enums;

namespace Verbum.Application.Interfaces;

public class DuelState
{
    public int PlayerHp { get; set; } = 30;
    public int EnemyHp { get; set; } = 30;
    public int PlayerFaith { get; set; } = 3;
    public int MaxPlayerFaith { get; set; } = 3;
    
    public TribeType? PlayerClan { get; set; }
    
    // Status vindos da Armadura
    public bool HasBeltOfTruth { get; set; } = false;
    public bool HasHelmetOfSalvation { get; set; } = false;
    public int SwordOfSpiritBonus { get; set; } = 0;
    
    // Para passivas como Paulo
    public bool HasUsedPauloPassive { get; set; } = false;
}

public class DuelResult
{
    public bool Success { get; set; }
    public string Message { get; set; }
    public int DamageDealt { get; set; }
    public int HealingDone { get; set; }
    public int EnemyDamageDealt { get; set; }
    public int FaithCost { get; set; }
}

public interface ICardDuelEngine
{
    DuelResult PlayCard(SacredCard card, DuelState state);
    void EnemyTurn(DuelState state, out int enemyDamage);
    void EndTurn(DuelState state);
}
