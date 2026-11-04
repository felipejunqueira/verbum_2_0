package com.example.verbum.engine

import com.example.verbum.model.TheologicalConcept

/**
 * Módulo 1 da Matriz Híbrida do BioBlocks:
 * Avaliador Semântico / Determinístico em Kotlin puro.
 *
 * Atualizado para utilizar internamente o motor científico [AsagScoringEngine]
 * (Burrows et al., 2015 / BioBlocks Fase 1), mantendo 100% de retrocompatibilidade
 * com as interfaces de domínio e fluxos existentes do Verbum.
 *
 * Características:
 * - 0 MB de consumo de tensores adicionais
 * - Execução ultra-rápida (< 1 milissegundo)
 * - Imune a alucinações de modelos generativos e ataques adversários
 * - Fatiamento de sentenças e janela de negação deslizante W = 3
 * - Fuzzy Match tolerante a digitação via Levenshtein (limiar >= 0.75)
 */
class RubricEvaluator(
    private val asagEngine: AsagScoringEngine = AsagScoringEngine()
) {

    companion object {
        // Expressões de negação comuns em português bíblico e coloquial
        val NEGATION_PATTERNS = AsagScoringEngine.NEGATION_PATTERNS
    }

    /**
     * Resultado bruto determinístico para consumo do Módulo 2 e ViewModel.
     */
    data class RawEvaluation(
        val score: Float,
        val isPassed: Boolean,
        val matched: List<TheologicalConcept>,
        val missing: List<TheologicalConcept>,
        val negatedConcepts: List<String>,
        val diagnosticResult: AsagDiagnosticResult? = null
    )

    /**
     * Avalia uma resposta textual contra uma lista de conceitos teológicos da rubrica.
     */
    fun evaluate(
        concepts: List<TheologicalConcept>,
        studentAnswer: String
    ): RawEvaluation {
        val diagnostic = asagEngine.evaluate(concepts, studentAnswer)

        return RawEvaluation(
            score = diagnostic.score,
            isPassed = diagnostic.isPassed,
            matched = diagnostic.matchedConcepts,
            missing = diagnostic.missingConcepts,
            negatedConcepts = diagnostic.negatedConcepts,
            diagnosticResult = diagnostic
        )
    }

    /**
     * Executa a avaliação completa retornando o objeto imutável de diagnóstico detalhado ASAG.
     */
    fun evaluateDiagnostic(
        concepts: List<TheologicalConcept>,
        studentAnswer: String,
        maxScore: Float = 10.0f
    ): AsagDiagnosticResult {
        return asagEngine.evaluate(concepts, studentAnswer, maxScore)
    }

    /**
     * Remove acentos, pontuação excessiva e converte para minúsculas.
     */
    fun normalizeText(input: String): String = asagEngine.normalizeText(input)
}
