using System;
using System.Collections.Generic;

namespace Verbum.Domain.Entities;

public class Lesson
{
    public string Id { get; private set; }
    public string Title { get; private set; }
    public int Unit { get; private set; }
    public int XpReward { get; private set; }
    
    private readonly List<string> _conceptKeys = new();
    public IReadOnlyList<string> ConceptKeys => _conceptKeys.AsReadOnly();

    protected Lesson() { }

    public Lesson(string id, string title, int unit, int xpReward, IEnumerable<string> conceptKeys)
    {
        Id = id ?? throw new ArgumentNullException(nameof(id));
        Title = title ?? throw new ArgumentNullException(nameof(title));
        Unit = unit;
        XpReward = xpReward;
        _conceptKeys.AddRange(conceptKeys);
    }
}
