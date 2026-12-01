package com.example.verbum.model

/**
 * Resultado completo gerado pela Matriz Híbrida do BioBlocks (Módulo 1 + Módulo 2).
 *
 * @param score Nota exata de 0.0 a 10.0.
 * @param isPassed Indica se o aluno alcançou o limiar de aprovação (nota >= 6.0).
 * @param matchedConcepts Lista de conceitos teológicos atendidos com sucesso na resposta.
 * @param missingConcepts Lista de conceitos teológicos obrigatórios ausentes.
 * @param formativeFeedback Micro-feedback didático e acolhedor no tom Duolingo (2-3 frases).
 * @param detectedNegations Conceitos que foram invalidados por negações explícitas detectadas.
 * @param engineUsed Identificador do motor responsável pela avaliação e feedback exibido.
 * @param isNeuralFeedback Indica se o micro-feedback textual foi gerado e validado pelo SLM local.
 */
/**
 * Telemetria real em milissegundos de cada estágio da avaliação Neuro-Simbólica (para auditoria via adb).
 */
data class EvaluationTimings(
    val tokenizerLoadMs: Long = 0L,
    val nliSessionLoadMs: Long = 0L,
    val stage1Ms: Long = 0L,
    val stage2SurfaceMs: Long = 0L,
    val totalMs: Long = 0L,
    val onnxCallCount: Int = 0,
    val ramPssMb: Float = 0f,
    val nativeHeapMb: Float = 0f
)

data class EvaluationResult(
    val score: Float,
    val isPassed: Boolean,
    val matchedConcepts: List<TheologicalConcept>,
    val missingConcepts: List<TheologicalConcept>,
    val formativeFeedback: String,
    val detectedNegations: List<String> = emptyList(),
    val engineUsed: String = "ASAG Determinístico",
    val isNeuralFeedback: Boolean = false,
    val propositionEvaluations: List<PropositionEvaluation> = emptyList(),
    val orderViolations: List<String> = emptyList(),
    val graphBridges: List<String> = emptyList(),
    val nliEngineActive: Boolean = false,
    val bestOfNVerified: Boolean = false,
    val timings: EvaluationTimings? = null,
    val subgraphEdges: List<String> = emptyList(),
    val chronologicalDiagnostic: String? = null
) {
    val totalConceptsCount: Int
        get() = matchedConcepts.size + missingConcepts.size

    val progressFraction: Float
        get() = if (totalConceptsCount > 0) matchedConcepts.size.toFloat() / totalConceptsCount else 0f

    val hasContradictionsOrOrderErrors: Boolean
        get() = detectedNegations.isNotEmpty() || orderViolations.isNotEmpty()
}
