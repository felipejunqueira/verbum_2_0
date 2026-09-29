using System.Collections.Generic;

namespace Verbum.Domain.Entities;

public enum ArmorType
{
    Helmet,
    Breastplate,
    Belt,
    Boots,
    Shield,
    Sword
}

public class SacredArmor
{
    public string Id { get; private set; }
    public string Name { get; private set; }
    public ArmorType Type { get; private set; }
    public int Level { get; private set; } // +1 a +10
    public string PassiveEffect { get; private set; }

    public SacredArmor(string id, string name, ArmorType type, string passiveEffect)
    {
        Id = id;
        Name = name;
        Type = type;
        Level = 1;
        PassiveEffect = passiveEffect;
    }

    public void Upgrade()
    {
        if (Level < 10)
        {
            Level++;
        }
    }
}
