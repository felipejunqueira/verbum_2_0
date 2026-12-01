package com.example.verbum.engine

import com.example.verbum.model.AtomicProposition
import com.example.verbum.model.FactualPlan
import com.example.verbum.model.NliProbabilities
import com.example.verbum.model.PropositionEvaluation
import com.example.verbum.model.PropositionVerdict
import com.example.verbum.model.TheologicalConcept
import kotlin.math.round

/**
 * Estágio 1 da Arquitetura Compound AI Neuro-Simbólica (ASAG):
 * Combina Cross-Encoder NLI Bidirecional (ONNX INT8) sobre Proposições Atômicas
 * + Verificação Cronológica/Relacional no Grafo de Conhecimento (SUCEDIDO_POR + PPR)
 * + Fallback Simbólico Determinístico quando o modelo ONNX ainda não foi baixado.
 */
class NeuroSymbolicAsagEngine(
    private val nliEncoder: NliCrossEncoder? = null,
    private val knowledgeGraph: KnowledgeGraphEngine = KnowledgeGraphEngine.createBuiltInCoreGraph(),
    private val symbolicEngine: AsagScoringEngine = AsagScoringEngine(),
    private val memoryManager: NeuroSymbolicMemoryManager = NeuroSymbolicMemoryManager(),
    private val entailmentThreshold: Float = DEFAULT_ENTAILMENT_THRESHOLD,
    private val contradictionThreshold: Float = DEFAULT_CONTRADICTION_THRESHOLD,
    private val contradictionPenaltyFactor: Float = DEFAULT_CONTRADICTION_PENALTY
) {
    companion object {
        const val DEFAULT_ENTAILMENT_THRESHOLD = 0.68f
        const val DEFAULT_CONTRADICTION_THRESHOLD = 0.72f
        const val DEFAULT_CONTRADICTION_VETO = 0.50f
        const val DEFAULT_CONTRADICTION_PENALTY = 0.50f

        /**
         * Verifica se o aluno ao menos tocou no assunto da proposição antes de classificar uma
         * saída NLI como CONTRADIÇÃO (evita o artefato clássico do XNLI de marcar tópicos omitidos
         * como contradição).
         */
        internal fun hasTopicOverlap(studentAnswer: String, prop: AtomicProposition): Boolean {
            val studentTokens = AsagTextUtils.tokenize(studentAnswer).filter { it.length >= 4 }.toSet()
            if (studentTokens.isEmpty()) return false
            val propTokens = (prop.keywords + prop.synonyms + listOf(prop.statement))
                .flatMap { AsagTextUtils.tokenize(it) }
                .filter { it.length >= 4 }
                .toSet()
            return studentTokens.any { st ->
                st in propTokens || propTokens.any { pt -> AsagTextUtils.isStemMatch(st, pt) }
            }
        }

        /**
         * Divide respostas compostas em cláusulas atômicas + texto integral para maximizar
         * a precisão do Cross-Encoder NLI em frases múltiplas (validado empiricamente no benchmark).
         */
        internal fun splitIntoClauses(answer: String): List<String> {
            val cleaned = answer.trim()
            if (cleaned.isEmpty()) return emptyList()
            val parts = cleaned
                .split(Regex("[.!?;\\n]+|,\\s+(?=(?:e|mas|por[eé]m|depois|j[aá]|enquanto|o |a |os |as ))"))
                .map { it.trim() }
                .filter { it.length >= 4 }
            return (listOf(cleaned) + parts).distinct().take(8)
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

        // 3) Inferência Neural via Cross-Encoder NLI Bidirecional em nível de cláusula + paráfrases atômicas
        var nliProbsList: List<NliProbabilities>? = null
        var nliUsed = false
        val encoder = nliEncoder
        if (encoder != null && encoder.isReady()) {
            val clauses = splitIntoClauses(trimmed)
            nliProbsList = runCatching {
                memoryManager.runWith(ActiveEngine.NLI_ENCODER) {
                    propositions.map { prop ->
                        val statements = prop.allStatements()
                        val pairs = ArrayList<Pair<String, String>>(clauses.size * statements.size)
                        for (stmt in statements) {
                            for (clause in clauses) {
                                pairs.add(clause to stmt)
                            }
                        }
                        val batch = encoder.scoreBatch(pairs)
                            ?: return@runWith null
                        aggregateClauseProbabilities(batch)
                    }
                }
            }.getOrNull()
            if (nliProbsList != null && nliProbsList.size == propositions.size) {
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
            val probs = if (nliUsed) nliProbsList!![idx] else null
            val propOrderErrors = orderViolationsByProp[prop.id].orEmpty()
            val explicitSymbolicNeg = concept.label in symbolicNegatedLabels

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

                explicitSymbolicNeg -> {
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
                            hasTopicOverlap(trimmed, prop) -> {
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

                        probs.entailment >= entailmentThreshold && probs.contradiction < DEFAULT_CONTRADICTION_VETO -> {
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

    private fun aggregateClauseProbabilities(clauseScores: List<NliProbabilities>): NliProbabilities {
        if (clauseScores.isEmpty()) return NliProbabilities(0f, 1f, 0f)
        val bestEntail = clauseScores.maxBy { it.entailment }
        val strongestContra = clauseScores.maxBy { it.contradiction }
        return if (bestEntail.entailment >= entailmentThreshold && bestEntail.contradiction < DEFAULT_CONTRADICTION_VETO) {
            bestEntail
        } else if (strongestContra.contradiction >= contradictionThreshold && strongestContra.contradiction > bestEntail.entailment) {
            strongestContra
        } else {
            bestEntail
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
