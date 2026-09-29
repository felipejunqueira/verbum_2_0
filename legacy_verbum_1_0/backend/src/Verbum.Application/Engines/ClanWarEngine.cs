using System;
using Verbum.Application.Interfaces;
using Verbum.Domain.Entities;
using Verbum.Domain.Enums;

namespace Verbum.Application.Engines;

public class ClanWarEngine : IClanWarEngine
{
    public WarResult ExecuteOrder(ClanWarState state, TacticalOrder order, bool isPlayerAttacking)
    {
        var attacker = isPlayerAttacking ? state.PlayerSquad : state.EnemySquad;
        var defender = isPlayerAttacking ? state.EnemySquad : state.PlayerSquad;
        
        bool defenderHasShield = isPlayerAttacking ? state.EnemyHasShield : state.PlayerHasShield;
        
        int baseAttack = attacker.GetTotalAttackPower();
        double ratio = attacker.AliveRatio;
        
        double rawDamage = baseAttack * ratio;
        int finalDamage = 0;
        int healing = 0;
        string log = "";

        switch (order)
        {
            case TacticalOrder.Charge:
                // Modificador 1.3x
                finalDamage = (int)(rawDamage * 1.3);
                log = $"Investida de Fé: Causa {finalDamage} de dano.";
                break;
            case TacticalOrder.Volley:
                // Modificador 1.1x em área
                finalDamage = (int)(rawDamage * 1.1);
                log = $"Chuva de Flechas: Causa {finalDamage} de dano na retaguarda.";
                break;
            case TacticalOrder.Shofar:
                // Buff global (para simplificar na demo, vamos simular como dano extra e moral)
                if (isPlayerAttacking) state.PlayerMoral = Math.Min(100, state.PlayerMoral + 20);
                else state.EnemyMoral = Math.Min(100, state.EnemyMoral + 20);
                log = "Toque do Shofar: Aumenta a moral em 20 pontos.";
                break;
            case TacticalOrder.Shield:
                if (isPlayerAttacking) state.PlayerHasShield = true;
                else state.EnemyHasShield = true;
                healing = 5;
                log = $"Muralha de Oração: Cura +5 HP e reduzirá o próximo dano em 50%.";
                break;
        }

        // Aplicando redução do Escudo (Muralha de Oração)
        if (defenderHasShield && finalDamage > 0)
        {
            finalDamage /= 2;
            log += $" (Dano reduzido para {finalDamage} pelo escudo inimigo!)";
            
            // Consome o escudo
            if (isPlayerAttacking) state.EnemyHasShield = false;
            else state.PlayerHasShield = false;
        }

        // Aplicar dano aleatoriamente às unidades vivas do defensor
        if (finalDamage > 0)
        {
            int remainingDamage = finalDamage;
            foreach (var unit in defender.Units)
            {
                if (!unit.IsAlive) continue;
                
                int damageToTake = Math.Min(remainingDamage, unit.CurrentHp);
                unit.TakeDamage(damageToTake);
                remainingDamage -= damageToTake;
                
                if (remainingDamage <= 0) break;
            }
        }
        
        // Curar as próprias unidades
        if (healing > 0)
        {
            foreach (var unit in attacker.Units)
            {
                unit.Heal(healing);
            }
        }

        return new WarResult
        {
            DamageDealt = finalDamage,
            HealingDone = healing,
            BattleLog = log
        };
    }
}
