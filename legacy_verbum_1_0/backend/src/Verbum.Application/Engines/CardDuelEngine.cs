using System;
using Verbum.Application.Interfaces;
using Verbum.Domain.Entities;
using Verbum.Domain.Enums;

namespace Verbum.Application.Engines;

public class CardDuelEngine : ICardDuelEngine
{
    public DuelResult PlayCard(SacredCard card, DuelState state)
    {
        if (state.PlayerFaith < card.FaithCost)
        {
            return new DuelResult
            {
                Success = false,
                Message = "Fé insuficiente para invocar esta carta."
            };
        }

        // Dã Clan Perk: +1 Fé se a carta for do tipo Profeta
        if (state.PlayerClan == TribeType.Da && card.Type == CardType.Prophet)
        {
            state.PlayerFaith += 1;
        }
        
        // Judá Clan Perk: +2 Ataque
        int actualAttack = card.Attack + state.SwordOfSpiritBonus;
        if (state.PlayerClan == TribeType.Juda)
        {
            actualAttack += 2;
        }

        int damage = actualAttack;
        int healing = 0;
        
        // Avaliação das Habilidades Passivas da Carta
        switch (card.PassiveName)
        {
            case "Derruba Gigantes":
                // Bônus se o oponente for forte (simulado aqui, o ideal seria ter o Atk do Inimigo no State)
                damage += 5; 
                break;
            case "Força Sobrenatural":
                damage = (int)(damage * 1.5);
                break;
            case "Abertura do Mar":
                healing += 4;
                break;
            case "Fogo do Monte Carmelo":
                damage += 4;
                break;
            case "Glória Shekinah":
                damage += 3;
                break;
            case "Trombetas da Confusão":
                damage += 2;
                break;
            case "Intercessão Real":
                healing += 3;
                break;
            case "Pescador de Homens":
                state.PlayerFaith += 1;
                break;
            case "Cântico de Triunfo":
                damage += 3;
                break;
            case "Muralhas Caídas":
                damage += 2;
                break;
            case "Sol de Gibeom":
                damage += 3; // Dano direto (inesquivável)
                break;
        }

        // Aplica e deduz
        state.PlayerFaith -= card.FaithCost;
        state.EnemyHp = Math.Max(0, state.EnemyHp - damage);
        
        if (healing > 0)
        {
            state.PlayerHp += healing;
        }

        return new DuelResult
        {
            Success = true,
            Message = $"Você jogou {card.Name}!",
            DamageDealt = damage,
            HealingDone = healing,
            FaithCost = card.FaithCost
        };
    }

    public void EnemyTurn(DuelState state, out int enemyDamage)
    {
        if (state.EnemyHp <= 0) 
        {
            enemyDamage = 0;
            return;
        }

        var rng = new Random();
        enemyDamage = rng.Next(4, 9); // Faraó/Golias batem entre 4 e 8

        // Gade Clan Perk: se HP < 10, o inimigo toma 3 de dano de ricochete (sobrevivência)
        if (state.PlayerClan == TribeType.Gade && state.PlayerHp < 10)
        {
            state.EnemyHp = Math.Max(0, state.EnemyHp - 3);
        }

        // Helmet of Salvation: reduz em 20% o dano inimigo
        if (state.HasHelmetOfSalvation)
        {
            enemyDamage = (int)(enemyDamage * 0.8);
        }

        // "Combati o Bom Combate" - Paulo (Lendária): Se for golpe fatal, sobrevive com 1 HP
        if (state.PlayerHp - enemyDamage <= 0 && !state.HasUsedPauloPassive)
        {
            state.HasUsedPauloPassive = true;
            state.PlayerHp = 1;
            enemyDamage = 0; // Evita que caia abaixo de 1
        }
        else
        {
            state.PlayerHp = Math.Max(0, state.PlayerHp - enemyDamage);
        }
    }

    public void EndTurn(DuelState state)
    {
        state.MaxPlayerFaith = Math.Min(10, state.MaxPlayerFaith + 1);
        state.PlayerFaith = state.MaxPlayerFaith;
    }
}
