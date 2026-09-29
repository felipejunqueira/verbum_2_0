/**
 * Biblingo Submodular Optimizer Module
 * Implementação de Maximização de Funções Submodulares Monótonas sob Restrição de Cardinalidade.
 * Algoritmo: Lazy Greedy (Minoux, 1978) com garantia teórica (1 - 1/e) ≈ 63.2% do ótimo.
 * Autor: Felipe Junqueira Leite (Ciência da Computação - UFABC)
 */

class SubmodularQuestionOptimizer {
  /**
   * Função de Ganho Marginal com Retornos Decrescentes.
   * f(S) = \sum_{c} w(c) * (1 - e^{-\lambda * count(c, S)})
   */
  static evaluateCoverage(selectedQuestions, lambdaParam = 0.8) {
    const conceptCounts = {};
    let totalScore = 0;

    for (const q of selectedQuestions) {
      const concepts = q.concepts || (q.rubric ? (q.rubric.requiredConcepts || []).map(r => r.id) : [q.id || "gen_concept"]);
      for (const c of concepts) {
        conceptCounts[c] = (conceptCounts[c] || 0) + 1;
      }
    }

    for (const [concept, count] of Object.entries(conceptCounts)) {
      // Função côncava modelando retornos decrescentes (submodularidade)
      const diminishingReturn = 1 - Math.exp(-lambdaParam * count);
      totalScore += 10.0 * diminishingReturn;
    }

    return totalScore;
  }

  /**
   * Seleciona o subconjunto ótimo de k questões a partir de um pool universo V.
   * Utiliza Lazy Greedy com fila de prioridade para complexidade quase O(k log n).
   */
  static selectOptimalSession(allQuestionsPool, sessionBudgetK = 3) {
    if (!allQuestionsPool || allQuestionsPool.length <= sessionBudgetK) {
      return allQuestionsPool ? [...allQuestionsPool] : [];
    }

    const selected = [];
    const remaining = [...allQuestionsPool];

    // Array de nós com ganhos marginais [ { question, marginalGain, lastUpdatedIteration } ]
    let heap = remaining.map(q => ({
      question: q,
      marginalGain: this.evaluateCoverage([q]) - this.evaluateCoverage([]),
      iteration: 0
    }));

    for (let step = 0; step < sessionBudgetK; step++) {
      let foundBest = false;

      while (!foundBest && heap.length > 0) {
        // Ordena por maior ganho marginal
        heap.sort((a, b) => b.marginalGain - a.marginalGain);
        const top = heap[0];

        // Se o ganho marginal do topo já foi calculado na rodada atual, ele é garantidamente o melhor (Submodularidade)
        if (top.iteration === step) {
          selected.push(top.question);
          heap.shift(); // Remove o topo
          foundBest = true;
        } else {
          // Reavalia o ganho marginal do topo em relação ao conjunto atual S
          const currentVal = this.evaluateCoverage(selected);
          const newVal = this.evaluateCoverage([...selected, top.question]);
          top.marginalGain = newVal - currentVal;
          top.iteration = step;
        }
      }
    }

    console.log(`[SubmodularOptimizer] Sessão ótima de ${selected.length} questões selecionada via Lazy Greedy (Score: ${this.evaluateCoverage(selected).toFixed(2)})`);
    return selected;
  }
}
