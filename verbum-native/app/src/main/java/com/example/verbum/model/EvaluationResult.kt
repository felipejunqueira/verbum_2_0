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
 * Resultado individual da Busca Híbrida (FTS5 BM25 + Embeddings Densos INT8 + Fusão RRF k=60).
 */
data class HybridSearchHit(
    val passageId: Int,
    val reference: String,
    val snippet: String,
    val ftsRank: Int = 0,
    val vectorRank: Int = 0,
    val cosineSimilarity: Float = 0f,
    val rrfScore: Float = 0f
)

/**
 * Saída agregada da Busca Híbrida sobre o banco do domínio ativo (`conhecimento.db` + `vetores_passagens_int8.bin`).
 */
data class HybridSearchResult(
    val hits: List<HybridSearchHit> = emptyList(),
    val usedDenseEmbeddings: Boolean = false,
    val latencyMs: Long = 0L
)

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
    val nativeHeapMb: Float = 0f,
    val hybridSearchMs: Long = 0L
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
    val chronologicalDiagnostic: String? = null,
    val hybridSearchHits: List<HybridSearchHit> = emptyList(),
    val hybridSearchUsedEmbeddings: Boolean = false,
    val hybridSearchMs: Long = 0L,
    val pprTopNodes: List<Pair<String, Float>> = emptyList(),
    val topologicalNegativeProof: Boolean = false,
    val bestOfNDraftsCount: Int = 0,
    val bestOfNLowestContradiction: Float? = null,
    val surfaceRealizerMode: String = "Template Determinístico (FactualPlan)"
) {
    val totalConceptsCount: Int
        get() = matchedConcepts.size + missingConcepts.size

    val progressFraction: Float
        get() = if (totalConceptsCount > 0) matchedConcepts.size.toFloat() / totalConceptsCount else 0f

    val hasContradictionsOrOrderErrors: Boolean
        get() = detectedNegations.isNotEmpty() || orderViolations.isNotEmpty()
}
