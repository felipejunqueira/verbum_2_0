using System;
using Verbum.Domain.Enums;

namespace Verbum.Domain.Entities;

public class SacredCard
{
    public string Id { get; private set; }
    public string Name { get; private set; }
    public CardType Type { get; private set; }
    public CardRarity Rarity { get; private set; }
    public int FaithCost { get; private set; }
    public int Attack { get; private set; }
    public int Defense { get; private set; }
    public string PassiveName { get; private set; }
    
    // Construtor protegido para EF/Dapper
    protected SacredCard() { }

    public SacredCard(string id, string name, CardType type, CardRarity rarity, int faithCost, int attack, int defense, string passiveName)
    {
        Id = id ?? throw new ArgumentNullException(nameof(id));
        Name = name ?? throw new ArgumentNullException(nameof(name));
        Type = type;
        Rarity = rarity;
        FaithCost = faithCost;
        Attack = attack;
        Defense = defense;
        PassiveName = passiveName;
    }
}
