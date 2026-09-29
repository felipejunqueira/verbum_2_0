using System.Collections.Generic;
using System.Linq;
using Xunit;
using Verbum.Application.Engines;
using Verbum.Domain.Entities;

namespace Verbum.Tests.Unit;

public class SubmodularOptimizerTests
{
    private readonly SubmodularOptimizer _optimizer;

    public SubmodularOptimizerTests()
    {
        _optimizer = new SubmodularOptimizer();
    }

    [Fact]
    public void SelectOptimalLessons_SelectsLessonsWithGreatestMarginalGain()
    {
        // 5 lições disponíveis
        var lesson1 = new Lesson("1", "L1", 1, 10, new[] { "concept_A", "concept_B" });
        var lesson2 = new Lesson("2", "L2", 1, 10, new[] { "concept_A" }); // Redundante com L1
        var lesson3 = new Lesson("3", "L3", 1, 10, new[] { "concept_C", "concept_D" }); // Totalmente nova
        var lesson4 = new Lesson("4", "L4", 1, 10, new[] { "concept_E" });
        
        var available = new List<Lesson> { lesson1, lesson2, lesson3, lesson4 };
        
        // Cobertura atual: já sabemos B e C
        var coverage = new Dictionary<string, int>
        {
            { "concept_B", 1 },
            { "concept_C", 1 }
        };

        // Queremos escolher 2 lições
        var selected = _optimizer.SelectOptimalLessons(available, 2, coverage);

        Assert.Equal(2, selected.Count);
        // Espera-se que escolha lesson3 (traz D inédito) e lesson1 (traz A inédito) 
        // ou lesson4 (E inédito). L2 é a pior (traz apenas A, que L1 tb traz e com B).
        Assert.DoesNotContain(lesson2, selected);
    }
}
