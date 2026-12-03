package com.example.verbum.model

/**
 * Veredito semântico-lógico produzido para cada proposição atômica (F_i, w_i).
 */
enum class PropositionVerdict {
    ENTAILMENT,
    PARTIAL,
    CONTRADICTION,
    OMISSION
}

/**
 * Probabilidades calibradas de NLI (Natural Language Inference) via Cross-Encoder bidirecional.
 */
data class NliProbabilities(
    val entailment: Float,
    val neutral: Float,
    val contradiction: Float
)

/**
 * Proposição atômica verificável de uma rubrica discursiva (∑ weight = 10.0).
 *
 * @param id Identificador único (ex: "ouro_babilonia").
 * @param label Rótulo pedagógico curto exibido no checklist.
 * @param statement Afirmação atômica declarativa em português para inferência NLI (Premissa -> Hipótese).
 * @param weight Peso numérico da proposição na nota total (0..10).
 * @param keywords Termos-chave primários (usados no fallback simbólico e coerência Orbis-4).
 * @param synonyms Sinônimos aceitáveis.
 * @param negations Padrões explícitos de negação/contradição.
 * @param chronologicalOrder Sequência ordenada opcional de entidades para checagem no grafo (ex: ["babilonia", "medo_persia", "grecia", "roma"]).
 */
data class AtomicProposition(
    val id: String,
    val label: String,
    val statement: String,
    val weight: Float,
    val keywords: List<String>,
    val synonyms: List<String> = emptyList(),
    val negations: List<String> = emptyList(),
    val chronologicalOrder: List<String> = emptyList(),
    val alternativeStatements: List<String> = emptyList()
) {
    fun allStatements(): List<String> = (listOf(statement) + alternativeStatements).filter { it.isNotBlank() }.distinct()
}

/**
 * Resultado individual da avaliação de uma proposição atômica.
 */
data class PropositionEvaluation(
    val proposition: AtomicProposition,
    val verdict: PropositionVerdict,
    val probabilities: NliProbabilities? = null,
    val scoreDelta: Float = 0f,
    val reason: String = "",
    val awardedWeight: Float = scoreDelta.coerceAtLeast(0f),
    val creditRatio: Float = if (proposition.weight > 0f && scoreDelta > 0f) {
        (scoreDelta / proposition.weight).coerceIn(0f, 1f)
    } else 0f,
    val embeddingCosine: Float? = null
)

/**
 * Plano de Conteúdo Imutável (Content Planning) entregue ao Realizador de Superfície.
 * Separa o raciocínio factual/lógico (Cross-Encoder NLI + Grafo) da redação em português (2-4 linhas).
 */
data class FactualPlan(
    val score: Float,
    val maxScore: Float = 10.0f,
    val isPassed: Boolean,
    val status: String,
    val propositionEvaluations: List<PropositionEvaluation>,
    val orderViolations: List<String> = emptyList(),
    val graphBridges: List<String> = emptyList(),
    val biblicalReference: String = "",
    val scoringSource: String = "Rubrica Simbólica + Grafo",
    val subgraphEdges: List<String> = emptyList(),
    val chronologicalDiagnostic: String? = null,
    val onnxCallCount: Int = 0,
    val pprTopNodes: List<Pair<String, Float>> = emptyList(),
    val topologicalNegativeProof: Boolean = false
) {
    val hits: List<PropositionEvaluation>
        get() = propositionEvaluations.filter { it.verdict == PropositionVerdict.ENTAILMENT }

    val partials: List<PropositionEvaluation>
        get() = propositionEvaluations.filter { it.verdict == PropositionVerdict.PARTIAL }

    val contradictions: List<PropositionEvaluation>
        get() = propositionEvaluations.filter { it.verdict == PropositionVerdict.CONTRADICTION }

    val omissions: List<PropositionEvaluation>
        get() = propositionEvaluations.filter { it.verdict == PropositionVerdict.OMISSION }

    /**
     * Premissa factual compacta usada pelo verificador NLI no Best-of-N (Test-Time Compute).
     */
    fun toVerificationPremise(): String {
        val fullHits = hits.map { it.proposition.label }
        val partialHits = partials.map { "${it.proposition.label} (parcial)" }
        val allHits = fullHits + partialHits
        val hitsStr = if (allHits.isEmpty()) "Nenhum" else allHits.joinToString("; ")
        val errList = contradictions.map { it.proposition.label } + orderViolations
        val errStr = if (errList.isEmpty()) "Nenhum" else errList.joinToString("; ")
        val missStr = if (omissions.isEmpty()) "Nenhum" else omissions.joinToString("; ") { it.proposition.label }
        return "Nota: $score/10. Acertos: $hitsStr. Erros: $errStr. Faltou: $missStr."
    }
}
