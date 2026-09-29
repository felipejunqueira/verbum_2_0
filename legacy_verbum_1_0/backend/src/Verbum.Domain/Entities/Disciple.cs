using System;
using Verbum.Domain.Enums;

namespace Verbum.Domain.Entities;

public class Disciple
{
    public string Id { get; private set; }
    public string Name { get; private set; }
    public string Handle { get; private set; }
    public string Avatar { get; private set; }
    public string Title { get; private set; }
    public string Verse { get; private set; }
    
    public int Streak { get; private set; }
    public int Xp { get; private set; }
    public int Hearts { get; private set; }
    public int Level => Math.Max(1, (int)Math.Floor(Math.Sqrt(Xp / 50.0)) + 1);
    
    public TribeType? ActiveClan { get; private set; }
    public DateTime CreatedAt { get; private set; }
    
    public Dictionary<ArmorType, SacredArmor> EquippedArmor { get; private set; } = new();

    protected Disciple() { }

    public Disciple(string id, string name, string handle)
    {
        Id = id ?? throw new ArgumentNullException(nameof(id));
        Name = name ?? throw new ArgumentNullException(nameof(name));
        Handle = handle ?? throw new ArgumentNullException(nameof(handle));
        Avatar = "default";
        Title = "Novato";
        Verse = "Gênesis 1:1";
        Streak = 0;
        Xp = 0;
        Hearts = 5;
        CreatedAt = DateTime.UtcNow;
    }

    public void AddXp(int amount)
    {
        if (amount < 0) throw new ArgumentException("XP cannot be negative");
        Xp += amount;
    }

    public void ReduceHeart()
    {
        if (Hearts > 0)
            Hearts--;
    }

    public void RestoreHearts(int amount = 5)
    {
        Hearts = Math.Min(5, Hearts + amount);
    }

    public void JoinClan(TribeType tribe)
    {
        ActiveClan = tribe;
    }
}
