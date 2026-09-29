using System;
using System.Collections.Generic;
using System.Linq;
using Verbum.Domain.Enums;

namespace Verbum.Domain.Entities;

public class ClanSquad
{
    public TribeType Tribe { get; private set; }
    public IReadOnlyList<CombatUnit> Units => _units.AsReadOnly();
    
    private readonly List<CombatUnit> _units = new();

    public bool IsDefeated => _units.All(u => !u.IsAlive);
    public double AliveRatio => (double)_units.Count(u => u.IsAlive) / 6.0;

    public ClanSquad(TribeType tribe, IEnumerable<CombatUnit> units)
    {
        Tribe = tribe;
        var unitList = units.ToList();
        
        if (unitList.Count != 6)
            throw new ArgumentException("A squad must have exactly 6 units.");
            
        _units = unitList;
    }

    public int GetTotalAttackPower()
    {
        return _units.Where(u => u.IsAlive).Sum(u => u.AttackPower);
    }
}
