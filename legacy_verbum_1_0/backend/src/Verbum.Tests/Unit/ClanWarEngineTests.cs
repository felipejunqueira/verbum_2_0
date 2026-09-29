using System.Collections.Generic;
using Xunit;
using Verbum.Application.Engines;
using Verbum.Application.Interfaces;
using Verbum.Domain.Entities;
using Verbum.Domain.Enums;

namespace Verbum.Tests.Unit;

public class ClanWarEngineTests
{
    private readonly ClanWarEngine _engine;

    public ClanWarEngineTests()
    {
        _engine = new ClanWarEngine();
    }

    private ClanSquad CreateTestSquad(TribeType tribe)
    {
        var units = new List<CombatUnit>
        {
            new CombatUnit("1", "Cmdr", UnitRole.Commander, 30, 10),
            new CombatUnit("2", "Front1", UnitRole.Frontline, 20, 8),
            new CombatUnit("3", "Front2", UnitRole.Frontline, 20, 8),
            new CombatUnit("4", "Ranged1", UnitRole.Ranged, 15, 6),
            new CombatUnit("5", "Ranged2", UnitRole.Ranged, 15, 6),
            new CombatUnit("6", "Support", UnitRole.Support, 18, 2)
        };
        return new ClanSquad(tribe, units);
    }

    [Fact]
    public void ExecuteOrder_Charge_AppliesDamageWithModifier()
    {
        var state = new ClanWarState
        {
            PlayerSquad = CreateTestSquad(TribeType.Juda),
            EnemySquad = CreateTestSquad(TribeType.Levi)
        };

        // Total Attack = 10 + 8 + 8 + 6 + 6 + 2 = 40.
        // Ratio = 6/6 = 1.0. Raw = 40.
        // Charge Mod = 1.3 => 40 * 1.3 = 52.

        var result = _engine.ExecuteOrder(state, TacticalOrder.Charge, true);

        Assert.Equal(52, result.DamageDealt);
    }

    [Fact]
    public void ExecuteOrder_Shield_HealsAndReducesNextDamage()
    {
        var state = new ClanWarState
        {
            PlayerSquad = CreateTestSquad(TribeType.Juda),
            EnemySquad = CreateTestSquad(TribeType.Levi)
        };

        // Força algum dano prévio para testar a cura
        state.PlayerSquad.Units[0].TakeDamage(10);

        var result = _engine.ExecuteOrder(state, TacticalOrder.Shield, true);

        Assert.Equal(0, result.DamageDealt);
        Assert.Equal(5, result.HealingDone);
        Assert.True(state.PlayerHasShield);

        // Turno do Inimigo Atacando com Charge
        // Ataque Inimigo = 40. Charge = 52.
        // Com PlayerHasShield, deve cair pela metade = 26.
        var enemyResult = _engine.ExecuteOrder(state, TacticalOrder.Charge, false);

        Assert.Equal(26, enemyResult.DamageDealt);
        Assert.False(state.PlayerHasShield); // Consumiu o escudo
    }
}
