package com.example.verbum.engine

import com.example.verbum.model.AtomicProposition
import com.example.verbum.model.FactualPlan
import com.example.verbum.model.NliProbabilities
import com.example.verbum.model.PropositionEvaluation
import com.example.verbum.model.PropositionVerdict
import com.example.verbum.model.TheologicalConcept
import kotlin.math.round

/**
 * Perfil calibrado de operação do Cross-Encoder NLI (ponto ótimo 0-FP validado no benchmark).
 */
enum class AsagModelProfile(
    val entailmentThreshold: Float,
    val contradictionThreshold: Float = NeuroSymbolicAsagEngine.DEFAULT_CONTRADICTION_THRESHOLD
) {
    MINILM_V2_FP16(entailmentThreshold = 0.50f),
    MDEBERTA_V3_FP16(entailmentThreshold = 0.50f),
    MDEBERTA_V3_SELECTIVE_INT8(entailmentThreshold = 0.65f);

    companion object {
        fun inferFromEngineName(engineName: String?): AsagModelProfile {
            val lower = engineName?.lowercase().orEmpty()
            return when {
                lower.contains("mdeberta") && (lower.contains("int8") || lower.contains("selective") || lower.contains("quant")) ->
                    MDEBERTA_V3_SELECTIVE_INT8
                lower.contains("mdeberta") ->
                    MDEBERTA_V3_FP16
                else ->
                    MINILM_V2_FP16
            }
        }
    }
}

/**
 * Estágio 1 da Arquitetura Compound AI Neuro-Simbólica (ASAG):
 * Combina Cross-Encoder NLI Bidirecional (ONNX FP16/INT8) sobre Proposições Atômicas (AlgoV2)
 * + Verificação Cronológica/Relacional no Grafo de Conhecimento (SUCEDIDO_POR + PPR)
 * + Fallback Simbólico Determinístico quando o modelo ONNX ainda não foi baixado.
 */
class NeuroSymbolicAsagEngine(
    private val nliEncoder: NliCrossEncoder? = null,
    private val knowledgeGraph: KnowledgeGraphEngine = KnowledgeGraphEngine.createBuiltInCoreGraph(),
    private val symbolicEngine: AsagScoringEngine = AsagScoringEngine(),
    private val memoryManager: NeuroSymbolicMemoryManager = NeuroSymbolicMemoryManager(),
    entailmentThreshold: Float? = null,
    private val contradictionThreshold: Float = DEFAULT_CONTRADICTION_THRESHOLD,
    private val contradictionPenaltyFactor: Float = DEFAULT_CONTRADICTION_PENALTY,
    val modelProfile: AsagModelProfile = AsagModelProfile.inferFromEngineName(nliEncoder?.engineName)
) {
    private val explicitEntailmentThreshold: Float? = entailmentThreshold
    private val entailmentThreshold: Float
        get() = explicitEntailmentThreshold
            ?: (nliEncoder as? OnnxNliCrossEncoder)?.recommendedEntailmentThreshold
            ?: modelProfile.entailmentThreshold

    companion object {
        const val DEFAULT_ENTAILMENT_THRESHOLD = 0.50f
        const val MDEBERTA_SELECTIVE_INT8_ENTAILMENT_THRESHOLD = 0.65f
        const val DEFAULT_CONTRADICTION_THRESHOLD = 0.72f
        const val DEFAULT_CONTRADICTION_VETO = 0.50f
        const val DEFAULT_CONTRADICTION_PENALTY = 0.50f
        private const val LONG_RUNON_WORD_THRESHOLD = 14
        private const val SLIDING_WINDOW_WORDS = 11
        private const val SLIDING_WINDOW_STRIDE = 5
        private const val MAX_CLAUSE_UNITS = 8

        private val PUNCTUATION_CLAUSE_REGEX = Regex(
            "[.?!;\\n]+|,\\s+(?=(?:e|mas|por[eé]m|depois|j[aá]|enquanto|o |a |os |as ))"
        )
        private val MOBILE_CONJUNCTION_SPLIT_REGEX = Regex(
            "\\s+(?=(?:mas\\s+|por[eé]m\\s+|porque\\s+|pq\\s+|a[ií]\\s+|depois\\s+|dps\\s+|j[aá]\\s+|e\\s+(?:o|a|os|as|no|na|nos|nas|de|do|da|em|que|q|depois|dps)\\s+))",
            RegexOption.IGNORE_CASE
        )
        private val BARE_E_SPLIT_REGEX = Regex("\\s+(?=e\\s+)", RegexOption.IGNORE_CASE)
        private val WHITESPACE_REGEX = Regex("\\s+")
        private val CANONICAL_NEGATION_MARKERS = setOf(
            "sem", "nao", "nunca", "jamais", "nem", "tampouco", "nada"
        )
        private val GENERIC_TOPIC_STOPWORDS = setOf(
            "representa", "representam", "simboliza", "simbolizam", "significa", "significam",
            "mostra", "mostram", "indica", "indicam", "corresponde", "correspondem",
            "equivale", "equivalem", "refere", "referem", "ocorre", "ocorrem",
            "acontece", "acontecem", "possui", "possuem", "trata", "tratam",
            "envolve", "envolvem", "havia", "tambem"
        )

        internal data class ClauseUnit(
            val text: String,
            val isFullAnswer: Boolean
        )

        internal data class ClauseNliScore(
            val clause: String,
            val probs: NliProbabilities,
            val isFullAnswer: Boolean = false
        )

        internal data class AggregatedNliResult(
            val probabilities: NliProbabilities,
            val contradictingClauseHasTopicOverlap: Boolean
        )

        /**
         * Verifica se o aluno ao menos tocou no assunto da proposição antes de classificar uma
         * saída NLI como CONTRADIÇÃO (evita o artefato clássico do XNLI de marcar tópicos omitidos
         * como contradição).
         */
        internal fun hasTopicOverlap(studentAnswer: String, prop: AtomicProposition): Boolean {
            val studentTokens = AsagTextUtils.tokenize(studentAnswer)
                .filter { it.length >= 4 && it !in GENERIC_TOPIC_STOPWORDS }
                .toSet()
            if (studentTokens.isEmpty()) return false
            val propTokens = (prop.keywords + prop.synonyms + listOf(prop.statement))
                .flatMap { AsagTextUtils.tokenize(it) }
                .filter { it.length >= 4 && it !in GENERIC_TOPIC_STOPWORDS }
                .toSet()
            return studentTokens.any { st ->
                st in propTokens || propTokens.any { pt -> AsagTextUtils.isStemMatch(st, pt) }
            }
        }

        /**
         * Detecta se a própria proposição/rubrica expressa uma negação canônica positiva
         * (ex.: "pedra cortada sem mãos", "não se curvaram", "sem gasto de ATP", "não requer oxigênio"),
         * evitando que a janela lexical W=3 converta respostas corretas em falsas contradições.
         */
        internal fun propositionHasNegationMarker(
            concept: TheologicalConcept,
            prop: AtomicProposition = concept.toAtomicProposition()
        ): Boolean {
            val sources = prop.allStatements() + prop.keywords + prop.synonyms + listOf(concept.description)
            return sources.any { text ->
                AsagTextUtils.tokenize(text).any { tok ->
                    tok in CANONICAL_NEGATION_MARKERS || tok.startsWith("nenhum")
                }
            }
        }

        internal fun matchesExplicitNegations(concept: TheologicalConcept, studentAnswer: String): Boolean {
            if (concept.negations.isEmpty()) return false
            val sentenceTokens = AsagTextUtils.splitIntoSentences(studentAnswer)
                .map { AsagTextUtils.tokenize(it) }
                .filter { it.isNotEmpty() }
            if (sentenceTokens.isEmpty()) return false
            return concept.negations.any { explicitNegation ->
                val negTokens = AsagTextUtils.tokenize(explicitNegation)
                negTokens.isNotEmpty() && sentenceTokens.any { st ->
                    AsagTextUtils.containsContiguousSequence(st, negTokens)
                }
            }
        }

        /**
         * Divide respostas compostas em cláusulas atômicas + janelas deslizantes (para texto móvel sem pontuação)
         * + texto integral para maximizar a precisão do Cross-Encoder NLI (AlgoV2).
         */
        internal fun splitIntoClauses(answer: String): List<String> =
            splitIntoClauseUnits(answer).map { it.text }

        internal fun splitIntoClauseUnits(answer: String): List<ClauseUnit> {
            val cleaned = answer.trim()
            if (cleaned.isEmpty()) return emptyList()

            val punctParts = cleaned
                .split(PUNCTUATION_CLAUSE_REGEX)
                .map { it.trim() }
                .filter { it.length >= 4 }

            val subParts = mutableListOf<String>()
            for (part in punctParts) {
                subParts.add(part)
                val words = part.split(WHITESPACE_REGEX).filter { it.isNotBlank() }
                if (punctParts.size <= 1 && words.size > LONG_RUNON_WORD_THRESHOLD) {
                    val conjParts = part
                        .split(MOBILE_CONJUNCTION_SPLIT_REGEX)
                        .map { it.trim() }
                        .filter { it.length >= 4 && it.split(WHITESPACE_REGEX).count { w -> w.isNotBlank() } >= 2 }
                    if (conjParts.size > 1) {
                        subParts.addAll(conjParts)
                    } else if (punctParts.size <= 1) {
                        val bareEParts = part
                            .split(BARE_E_SPLIT_REGEX)
                            .map { it.trim() }
                            .filter { it.length >= 4 && it.split(WHITESPACE_REGEX).count { w -> w.isNotBlank() } >= 2 }
                        if (bareEParts.size > 1) {
                            subParts.addAll(bareEParts)
                        }
                    }

                    var start = 0
                    while (start < words.size) {
                        val end = (start + SLIDING_WINDOW_WORDS).coerceAtMost(words.size)
                        val window = words.subList(start, end).joinToString(" ")
                        if (window.length >= 4) {
                            subParts.add(window)
                        }
                        if (end >= words.size) break
                        start += SLIDING_WINDOW_STRIDE
                    }
                }
            }

            if (punctParts.size >= 2) {
                for (i in 0 until punctParts.size - 1) {
                    subParts.add("${punctParts[i]} ${punctParts[i + 1]}")
                }
            }

            val units = ArrayList<ClauseUnit>(MAX_CLAUSE_UNITS)
            val seen = HashSet<String>()
            seen.add(cleaned)
            units.add(ClauseUnit(cleaned, isFullAnswer = true))
            for (part in subParts) {
                if (seen.add(part)) {
                    units.add(ClauseUnit(part, isFullAnswer = false))
                    if (units.size >= MAX_CLAUSE_UNITS) break
                }
            }
            return units
        }
    }

    data class Stage1Output(
        val factualPlan: FactualPlan,
        val matchedConcepts: List<TheologicalConcept>,
        val missingConcepts: List<TheologicalConcept>,
        val negatedLabels: List<String>,
        val nliActive: Boolean
    )

    suspend fun evaluate(
        concepts: List<TheologicalConcept>,
        studentAnswer: String,
        biblicalReference: String = "",
        maxScore: Float = 10.0f
    ): Stage1Output {
        val propositions = normalizePropositions(concepts, maxScore)
        if (propositions.isEmpty()) {
            val emptyPlan = FactualPlan(
                score = maxScore,
                maxScore = maxScore,
                isPassed = true,
                status = "CORRETO",
                propositionEvaluations = emptyList(),
                biblicalReference = biblicalReference,
                scoringSource = "Rubrica Simbólica"
            )
            return Stage1Output(emptyPlan, emptyList(), emptyList(), emptyList(), nliActive = false)
        }

        val trimmed = studentAnswer.trim()
        if (trimmed.length < 3 || AsagTextUtils.isNonAnswer(trimmed)) {
            val omissions = propositions.map {
                PropositionEvaluation(it, PropositionVerdict.OMISSION, null, 0f, "Resposta ausente ou insuficiente.")
            }
            val zeroPlan = FactualPlan(
                score = 0.0f,
                maxScore = maxScore,
                isPassed = false,
                status = "EM_DESENVOLVIMENTO",
                propositionEvaluations = omissions,
                biblicalReference = biblicalReference,
                scoringSource = if (nliEncoder?.isReady() == true) "Cross-Encoder NLI + Grafo" else "Grafo + Rubrica Simbólica"
            )
            return Stage1Output(zeroPlan, emptyList(), concepts, emptyList(), nliActive = nliEncoder?.isReady() == true)
        }

        // 1) Verificação simbólica de ordem cronológica no Grafo de Conhecimento (SUCEDIDO_POR)
        val orderViolationsByProp = HashMap<String, List<String>>()
        val allOrderViolations = mutableListOf<String>()
        for (prop in propositions) {
            if (prop.chronologicalOrder.size >= 2) {
                val check = knowledgeGraph.verifyChronologicalOrder(trimmed, prop.chronologicalOrder)
                if (!check.isValid) {
                    orderViolationsByProp[prop.id] = check.violations
                    allOrderViolations.addAll(check.violations)
                }
            }
        }

        // 2) Diagnóstico simbólico base (rápido, detecta negações explícitas e janela W=3)
        val symbolicDiag = symbolicEngine.evaluateDiagnostic(concepts, trimmed, maxScore)
        val symbolicMatchedIds = symbolicDiag.matchedConcepts.map { it.id }.toSet()
        val symbolicNegatedLabels = symbolicDiag.negatedConcepts.toSet()

        // 3) Inferência Neural via Cross-Encoder NLI Bidirecional em nível de cláusula + paráfrases atômicas (AlgoV2)
        var nliAggResults: List<AggregatedNliResult>? = null
        var nliUsed = false
        val encoder = nliEncoder
        if (encoder != null && encoder.isReady()) {
            val clauseUnits = splitIntoClauseUnits(trimmed)
            nliAggResults = runCatching {
                memoryManager.runWith(ActiveEngine.NLI_ENCODER) {
                    propositions.map { prop ->
                        val statements = prop.allStatements()
                        val pairs = ArrayList<Pair<String, String>>(clauseUnits.size * statements.size)
                        val pairUnits = ArrayList<ClauseUnit>(clauseUnits.size * statements.size)
                        for (stmt in statements) {
                            for (unit in clauseUnits) {
                                pairs.add(unit.text to stmt)
                                pairUnits.add(unit)
                            }
                        }
                        val batch = encoder.scoreBatch(pairs)
                            ?: return@runWith null
                        val scored = batch.mapIndexed { i, probs ->
                            ClauseNliScore(
                                clause = pairUnits[i].text,
                                probs = probs,
                                isFullAnswer = pairUnits[i].isFullAnswer
                            )
                        }
                        aggregateClauseProbabilities(scored, prop)
                    }
                }
            }.getOrNull()
            if (nliAggResults != null && nliAggResults.size == propositions.size) {
                nliUsed = true
            }
        }

        // 4) Fusão Neuro-Simbólica + Fórmula Determinística de Nota (0.0 .. 10.0)
        val evaluations = mutableListOf<PropositionEvaluation>()
        val matchedConcepts = mutableListOf<TheologicalConcept>()
        val missingConcepts = mutableListOf<TheologicalConcept>()
        val negatedLabels = mutableListOf<String>()
        var rawScore = 0.0f

        for (idx in propositions.indices) {
            val prop = propositions[idx]
            val concept = concepts[idx]
            val aggResult = if (nliUsed) nliAggResults!![idx] else null
            val probs = aggResult?.probabilities
            val propOrderErrors = orderViolationsByProp[prop.id].orEmpty()
            val explicitRubricNeg = matchesExplicitNegations(concept, trimmed)
            val w3SymbolicNeg = (concept.label in symbolicNegatedLabels) && !explicitRubricNeg
            val propHasCanonicalNeg = propositionHasNegationMarker(concept, prop)
            val nliStrongEntailment = probs != null &&
                probs.entailment >= entailmentThreshold &&
                probs.entailment > probs.contradiction &&
                probs.contradiction < DEFAULT_CONTRADICTION_VETO
            val effectiveSymbolicNeg = explicitRubricNeg || (w3SymbolicNeg && !propHasCanonicalNeg && !nliStrongEntailment)

            val evaluation = when {
                propOrderErrors.isNotEmpty() -> {
                    val delta = -contradictionPenaltyFactor * prop.weight
                    rawScore += delta
                    negatedLabels.add("${concept.label} (ordem cronológica invertida)")
                    missingConcepts.add(concept)
                    PropositionEvaluation(
                        proposition = prop,
                        verdict = PropositionVerdict.CONTRADICTION,
                        probabilities = probs,
                        scoreDelta = delta,
                        reason = propOrderErrors.first()
                    )
                }

                effectiveSymbolicNeg -> {
                    val delta = -contradictionPenaltyFactor * prop.weight
                    rawScore += delta
                    negatedLabels.add(concept.label)
                    missingConcepts.add(concept)
                    PropositionEvaluation(
                        proposition = prop,
                        verdict = PropositionVerdict.CONTRADICTION,
                        probabilities = probs,
                        scoreDelta = delta,
                        reason = "Negação ou contradição textual explícita."
                    )
                }

                probs != null -> {
                    when {
                        probs.contradiction >= contradictionThreshold &&
                            probs.contradiction > probs.entailment &&
                            aggResult.contradictingClauseHasTopicOverlap -> {
                            val delta = -contradictionPenaltyFactor * prop.weight
                            rawScore += delta
                            negatedLabels.add(concept.label)
                            missingConcepts.add(concept)
                            PropositionEvaluation(
                                proposition = prop,
                                verdict = PropositionVerdict.CONTRADICTION,
                                probabilities = probs,
                                scoreDelta = delta,
                                reason = "Contradição semântica detectada pelo Cross-Encoder NLI."
                            )
                        }

                        probs.entailment >= entailmentThreshold &&
                            probs.entailment > probs.contradiction &&
                            probs.contradiction < DEFAULT_CONTRADICTION_VETO -> {
                            rawScore += prop.weight
                            matchedConcepts.add(concept)
                            PropositionEvaluation(
                                proposition = prop,
                                verdict = PropositionVerdict.ENTAILMENT,
                                probabilities = probs,
                                scoreDelta = prop.weight,
                                reason = "Implicação validada pelo Cross-Encoder NLI."
                            )
                        }

                        else -> {
                            missingConcepts.add(concept)
                            PropositionEvaluation(
                                proposition = prop,
                                verdict = PropositionVerdict.OMISSION,
                                probabilities = probs,
                                scoreDelta = 0f,
                                reason = "Proposição não evidenciada na resposta."
                            )
                        }
                    }
                }

                concept.id in symbolicMatchedIds -> {
                    rawScore += prop.weight
                    matchedConcepts.add(concept)
                    PropositionEvaluation(
                        proposition = prop,
                        verdict = PropositionVerdict.ENTAILMENT,
                        probabilities = null,
                        scoreDelta = prop.weight,
                        reason = "Conceito identificado pela rubrica simbólica."
                    )
                }

                else -> {
                    missingConcepts.add(concept)
                    PropositionEvaluation(
                        proposition = prop,
                        verdict = PropositionVerdict.OMISSION,
                        probabilities = null,
                        scoreDelta = 0f,
                        reason = "Conceito ausente na resposta."
                    )
                }
            }
            evaluations.add(evaluation)
        }

        val finalScore = (round(rawScore.coerceIn(0.0f, maxScore) * 10.0f) / 10.0f)
        val isPassed = finalScore >= 6.0f && allOrderViolations.isEmpty()
        val status = when {
            finalScore >= 9.0f && allOrderViolations.isEmpty() -> "CORRETO"
            isPassed -> "PARCIALMENTE_CORRETO"
            else -> "EM_DESENVOLVIMENTO"
        }

        val graphQuery = knowledgeGraph.queryRelationalContext(trimmed)
        val scoringSource = if (nliUsed) {
            "${nliEncoder?.engineName ?: "Cross-Encoder NLI"} + Grafo"
        } else {
            "Grafo + Rubrica Simbólica"
        }

        val plan = FactualPlan(
            score = finalScore,
            maxScore = maxScore,
            isPassed = isPassed,
            status = status,
            propositionEvaluations = evaluations,
            orderViolations = allOrderViolations.distinct(),
            graphBridges = graphQuery.bridges,
            biblicalReference = biblicalReference.ifBlank { graphQuery.references.firstOrNull().orEmpty() },
            scoringSource = scoringSource
        )

        return Stage1Output(
            factualPlan = plan,
            matchedConcepts = matchedConcepts,
            missingConcepts = missingConcepts,
            negatedLabels = negatedLabels.distinct(),
            nliActive = nliUsed
        )
    }

    internal fun aggregateClauseProbabilities(
        clauseScores: List<ClauseNliScore>,
        prop: AtomicProposition
    ): AggregatedNliResult {
        if (clauseScores.isEmpty()) {
            return AggregatedNliResult(NliProbabilities(0f, 1f, 0f), contradictingClauseHasTopicOverlap = false)
        }
        val bestEntail = clauseScores.maxBy { it.probs.entailment }
        val isSingleClause = clauseScores.asSequence()
            .filter { !it.isFullAnswer }
            .map { it.clause }
            .distinct()
            .count() <= 1
        val eligibleContra = clauseScores.filter { score ->
            (!score.isFullAnswer || isSingleClause) && hasTopicOverlap(score.clause, prop)
        }
        val strongestEligibleContra = eligibleContra.maxByOrNull { it.probs.contradiction }

        return if (bestEntail.probs.entailment >= entailmentThreshold &&
            bestEntail.probs.entailment > bestEntail.probs.contradiction &&
            bestEntail.probs.contradiction < DEFAULT_CONTRADICTION_VETO
        ) {
            AggregatedNliResult(bestEntail.probs, contradictingClauseHasTopicOverlap = false)
        } else if (strongestEligibleContra != null &&
            strongestEligibleContra.probs.contradiction >= contradictionThreshold &&
            strongestEligibleContra.probs.contradiction > bestEntail.probs.entailment
        ) {
            AggregatedNliResult(strongestEligibleContra.probs, contradictingClauseHasTopicOverlap = true)
        } else {
            AggregatedNliResult(bestEntail.probs, contradictingClauseHasTopicOverlap = false)
        }
    }

    private fun normalizePropositions(
        concepts: List<TheologicalConcept>,
        maxScore: Float
    ): List<AtomicProposition> {
        val totalWeight = concepts.sumOf { it.weight.toDouble() }.toFloat().coerceAtLeast(0.0001f)
        return concepts.map { c ->
            val scaledWeight = (c.weight / totalWeight) * maxScore
            c.toAtomicProposition(normalizedWeight = scaledWeight)
        }
    }
}
