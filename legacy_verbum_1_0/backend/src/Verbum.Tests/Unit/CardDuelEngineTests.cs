using System;
using Xunit;
using Verbum.Application.Engines;
using Verbum.Application.Interfaces;
using Verbum.Domain.Entities;
using Verbum.Domain.Enums;

namespace Verbum.Tests.Unit;

public class CardDuelEngineTests
{
    private readonly CardDuelEngine _engine;

    public CardDuelEngineTests()
    {
        _engine = new CardDuelEngine();
    }

    [Fact]
    public void PlayCard_WithoutEnoughFaith_ReturnsFailure()
    {
        var state = new DuelState { PlayerFaith = 2, EnemyHp = 30 };
        var card = new SacredCard("1", "Davi", CardType.Warrior, CardRarity.Legendary, 4, 9, 10, "Derruba Gigantes");

        var result = _engine.PlayCard(card, state);

        Assert.False(result.Success);
        Assert.Equal(30, state.EnemyHp); // Sem dano
    }

    [Fact]
    public void PlayCard_WithEnoughFaith_DeductsFaithAndDealsDamage()
    {
        var state = new DuelState { PlayerFaith = 5, EnemyHp = 30 };
        var card = new SacredCard("2", "Sansão", CardType.Warrior, CardRarity.Epic, 5, 10, 6, "Força Sobrenatural");

        var result = _engine.PlayCard(card, state);

        Assert.True(result.Success);
        Assert.Equal(0, state.PlayerFaith); // Custou 5
        
        // Passiva Força Sobrenatural aumenta em 50% (10 * 1.5 = 15)
        Assert.Equal(15, state.EnemyHp); // 30 - 15
        Assert.Equal(15, result.DamageDealt);
    }

    [Fact]
    public void PlayCard_DaClanPerk_RestoresFaithWhenProphetPlayed()
    {
        var state = new DuelState { PlayerFaith = 5, PlayerClan = TribeType.Da, EnemyHp = 30 };
        var card = new SacredCard("3", "Elias", CardType.Prophet, CardRarity.Epic, 5, 11, 9, "Fogo do Monte Carmelo");

        var result = _engine.PlayCard(card, state);

        Assert.True(result.Success);
        
        // Fé inicial era 5. Jogou Elias (-5). Mas clã Dã e tipo Profeta dá +1 antes de cobrar.
        // Logo: 5 + 1 = 6. Cobrou 5. Resta 1.
        Assert.Equal(1, state.PlayerFaith);
    }
    
    [Fact]
    public void EnemyTurn_PauloPassive_SavesFromLethalDamageOnce()
    {
        var state = new DuelState { PlayerHp = 5, HasUsedPauloPassive = false };
        
        // Inimigo bate de 4 a 8, podemos forçar testando a lógica no mock ou indiretamente:
        // A lógica de EnemyTurn tem rng interno. Se dano for > 5, HP seria <= 0.
        // Vamos forçar o PlayerHp para 1 para garantir dano letal.
        state.PlayerHp = 1;
        
        _engine.EnemyTurn(state, out int damage);
        
        // A passiva do Paulo tem que segurar o HP em 1 e zerar o dano
        Assert.True(state.HasUsedPauloPassive);
        Assert.Equal(1, state.PlayerHp);
    }
}
