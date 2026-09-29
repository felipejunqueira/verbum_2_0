using System;
using System.Collections.Generic;
using Verbum.Domain.Enums;

namespace Verbum.Domain.Entities;

public class CombatUnit
{
    public string Id { get; private set; }
    public string Name { get; private set; }
    public UnitRole Role { get; private set; }
    public int MaxHp { get; private set; }
    public int CurrentHp { get; private set; }
    public int AttackPower { get; private set; }
    public bool IsAlive => CurrentHp > 0;

    protected CombatUnit() { }

    public CombatUnit(string id, string name, UnitRole role, int maxHp, int attackPower)
    {
        Id = id ?? throw new ArgumentNullException(nameof(id));
        Name = name ?? throw new ArgumentNullException(nameof(name));
        Role = role;
        MaxHp = maxHp;
        CurrentHp = maxHp;
        AttackPower = attackPower;
    }

    public void TakeDamage(int amount)
    {
        if (amount < 0) return;
        CurrentHp = Math.Max(0, CurrentHp - amount);
    }

    public void Heal(int amount)
    {
        if (amount < 0 || !IsAlive) return;
        CurrentHp = Math.Min(MaxHp, CurrentHp + amount);
    }
}
