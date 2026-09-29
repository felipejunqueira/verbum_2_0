using System;
using System.Collections.Generic;
using System.Linq;
using Verbum.Domain.Entities;

namespace Verbum.Application.Engines;

public class SubmodularOptimizer
{
    private const double Lambda = 0.8;

    /// <summary>
    /// Seleciona o subconjunto ideal de K lições utilizando o algoritmo Lazy Greedy (Minoux, 1978).
    /// </summary>
    public List<Lesson> SelectOptimalLessons(List<Lesson> availableLessons, int k, Dictionary<string, int> conceptCoverage)
    {
        if (k <= 0) return new List<Lesson>();
        if (availableLessons.Count <= k) return availableLessons.ToList();

        var selected = new List<Lesson>();
        var candidates = availableLessons.ToList();
        var currentCoverage = new Dictionary<string, int>(conceptCoverage);

        // Fila de prioridade simulada ordenando pela margem
        var priorityQueue = candidates
            .Select(c => new { Lesson = c, MarginalGain = CalculateMarginalGain(c, currentCoverage) })
            .OrderByDescending(x => x.MarginalGain)
            .ToList();

        while (selected.Count < k && priorityQueue.Count > 0)
        {
            var top = priorityQueue.First();
            priorityQueue.RemoveAt(0);

            // Recalcula o ganho marginal atual do topo
            double currentGain = CalculateMarginalGain(top.Lesson, currentCoverage);

            // Verifica se o ganho recalcular é maior ou igual ao próximo da fila (Lazy Evaluation)
            if (priorityQueue.Count == 0 || currentGain >= priorityQueue.First().MarginalGain)
            {
                selected.Add(top.Lesson);
                
                // Atualiza a cobertura
                foreach (var concept in top.Lesson.ConceptKeys)
                {
                    if (currentCoverage.ContainsKey(concept))
                        currentCoverage[concept]++;
                    else
                        currentCoverage[concept] = 1;
                }
            }
            else
            {
                // Re-insere reordenando
                priorityQueue.Add(new { Lesson = top.Lesson, MarginalGain = currentGain });
                priorityQueue = priorityQueue.OrderByDescending(x => x.MarginalGain).ToList();
            }
        }

        return selected;
    }

    private double CalculateMarginalGain(Lesson lesson, Dictionary<string, int> currentCoverage)
    {
        double currentVal = EvaluateSet(currentCoverage);
        
        var hypotheticalCoverage = new Dictionary<string, int>(currentCoverage);
        foreach (var concept in lesson.ConceptKeys)
        {
            if (hypotheticalCoverage.ContainsKey(concept))
                hypotheticalCoverage[concept]++;
            else
                hypotheticalCoverage[concept] = 1;
        }

        double hypotheticalVal = EvaluateSet(hypotheticalCoverage);
        return hypotheticalVal - currentVal;
    }

    private double EvaluateSet(Dictionary<string, int> coverage)
    {
        double score = 0;
        foreach (var kvp in coverage)
        {
            score += 1.0 * (1.0 - Math.Exp(-Lambda * kvp.Value));
        }
        return score;
    }
}
