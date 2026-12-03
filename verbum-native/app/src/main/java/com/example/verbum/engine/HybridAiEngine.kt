package com.example.verbum.engine

import android.content.Context
import com.example.verbum.domain.ActiveDomainPack
import com.example.verbum.model.EvaluationResult
import com.example.verbum.model.TheologicalConcept
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

/**
 * Motor de IA Local Neuro-Simbólico do Verbum (implementa [BibleAiProvider]).
 * Orquestra o [VerbumEvaluationPipeline] (Cross-Encoder NLI + Grafo + Surface Realizer Best-of-N)
 * e a consulta relacional ([KnowledgeGraphEngine] PPR/BFS + [BiblicalKnowledgeEngine]),
 * preservando retrocompatibilidade total com os ViewModels e testes existentes.
 */
class HybridAiEngine(
    val pipeline: VerbumEvaluationPipeline = VerbumEvaluationPipeline(),
    private val evaluator: RubricEvaluator? = null,
    private val feedbackGenerator: FeedbackGenerator? = null
) : BibleAiProvider {

    override val providerId: String = "local_neuro_symbolic"

    val nliWarmupState: StateFlow<NliWarmupState>
        get() = pipeline.nliWarmupState

    suspend fun warmUpNli(): Boolean = pipeline.warmUpNli()

    fun triggerNliWarmUp(scope: CoroutineScope) = pipeline.triggerNliWarmUp(scope)

    constructor(
        context: Context,
        explicitModelPath: String? = null
    ) : this(
        pipeline = VerbumEvaluationPipeline(context, explicitModelPath = explicitModelPath)
    )

    constructor(
        evaluator: RubricEvaluator,
        feedbackGenerator: FeedbackGenerator = FeedbackGenerator()
    ) : this(
        pipeline = VerbumEvaluationPipeline(
            asagEngine = AsagScoringEngine(),
            gemmaProvider = null,
            nliEncoder = null
        ),
        evaluator = evaluator,
        feedbackGenerator = feedbackGenerator
    )

    override suspend fun evaluateDiscursive(
        prompt: String,
        studentAnswer: String,
        concepts: List<TheologicalConcept>,
        biblicalReference: String
    ): EvaluationResult = evaluateAnswer(prompt, studentAnswer, concepts, biblicalReference)

    suspend fun evaluateAnswer(
        prompt: String,
        studentAnswer: String,
        concepts: List<TheologicalConcept>,
        biblicalReference: String = "",
        enableBestOfNSurface: Boolean = false
    ): EvaluationResult {
        if (evaluator != null && feedbackGenerator != null) {
            val raw = evaluator.evaluate(concepts, studentAnswer)
            val feedback = feedbackGenerator.generateFeedback(
                prompt = prompt,
                studentAnswer = studentAnswer,
                score = raw.score,
                matched = raw.matched,
                missing = raw.missing,
                negated = raw.negatedConcepts
            )
            return EvaluationResult(
                score = raw.score,
                isPassed = raw.isPassed,
                matchedConcepts = raw.matched,
                missingConcepts = raw.missing,
                formativeFeedback = feedback,
                detectedNegations = raw.negatedConcepts,
                engineUsed = "ASAG Legacy Evaluator",
                isNeuralFeedback = false
            )
        }

        return pipeline.evaluate(prompt, studentAnswer, concepts, biblicalReference, enableBestOfNSurface)
    }

    suspend fun evaluateByRubricId(
        rubricId: String,
        prompt: String,
        studentAnswer: String,
        biblicalReference: String = "",
        enableBestOfNSurface: Boolean = false
    ): EvaluationResult {
        val concepts = TheologicalRubrics.getRubric(rubricId)
        return evaluateAnswer(prompt, studentAnswer, concepts, biblicalReference, enableBestOfNSurface)
    }

    override suspend fun answerBibleQuestion(userMessage: String): KnowledgeQueryResult =
        generateTutorReply(userMessage)

    suspend fun generateTutorReply(userMessage: String): KnowledgeQueryResult {
        val hybridSearch = pipeline.hybridSearchEngine.search(userMessage, topK = 3)
        val graphContext = pipeline.knowledgeGraph.queryRelationalContext(userMessage)
        val rag = BiblicalKnowledgeEngine.query(userMessage)

        val hybridFacts = hybridSearch.hits.map { "${it.reference}: ${it.snippet}" }
        val hybridRefs = hybridSearch.hits.map { it.reference }

        val hasDomainMatch = hybridFacts.isNotEmpty() || graphContext.anchorNodes.isNotEmpty()
        val enrichedFacts = if (hasDomainMatch && !rag.found) {
            (hybridFacts + graphContext.bridges).distinct()
        } else {
            (rag.atomicFacts + hybridFacts + graphContext.bridges).distinct()
        }
        val enrichedRefs = if (hasDomainMatch && !rag.found) {
            (hybridRefs + graphContext.references).distinct()
        } else {
            (rag.biblicalReferences + hybridRefs + graphContext.references).distinct()
        }

        val baseConciseAnswer = when {
            rag.found -> rag.conciseAnswer
            hybridFacts.isNotEmpty() -> {
                val topPassage = hybridSearch.hits.first()
                "${topPassage.reference} — ${topPassage.snippet}"
            }
            graphContext.bridges.isNotEmpty() ->
                "Encontrei estas conexões no Grafo de Conhecimento (${ActiveDomainPack.current.displayName}): ${graphContext.bridges.take(2).joinToString("; ")}."
            graphContext.topologicalNegativeProof ->
                "A base verificada não estabelece essa relação ou passagem no domínio ativo (${ActiveDomainPack.current.displayName})."
            else -> rag.conciseAnswer
        }

        val provider = pipeline.gemmaProvider
        if ((!rag.found && !hasDomainMatch) || provider == null || !provider.isModelReady()) {
            return if (!rag.found && hasDomainMatch) {
                KnowledgeQueryResult(
                    found = true,
                    title = graphContext.anchorNodes.firstOrNull()?.name?.replace("_", " ")
                        ?: ActiveDomainPack.current.displayName,
                    atomicFacts = enrichedFacts,
                    conciseAnswer = baseConciseAnswer,
                    biblicalReferences = enrichedRefs,
                    confidence = hybridSearch.hits.firstOrNull()?.cosineSimilarity?.coerceIn(0.55f, 0.99f)
                        ?: 0.70f
                )
            } else {
                rag.copy(
                    atomicFacts = enrichedFacts,
                    conciseAnswer = baseConciseAnswer,
                    biblicalReferences = enrichedRefs
                )
            }
        }

        val reply = pipeline.memoryManager.runWith(ActiveEngine.MINI_LLM) {
            provider.generateTutorChatReply(
                userMessage = userMessage,
                atomicFacts = enrichedFacts,
                references = enrichedRefs,
                fallbackText = baseConciseAnswer
            )
        }
        return KnowledgeQueryResult(
            found = rag.found || hasDomainMatch,
            title = if (rag.found) rag.title else ActiveDomainPack.current.displayName,
            atomicFacts = enrichedFacts,
            conciseAnswer = reply,
            biblicalReferences = enrichedRefs,
            confidence = if (rag.found) rag.confidence else 0.80f
        )
    }

    fun getConceptsForRubric(rubricId: String): List<TheologicalConcept> {
        return TheologicalRubrics.getRubric(rubricId)
    }
}
