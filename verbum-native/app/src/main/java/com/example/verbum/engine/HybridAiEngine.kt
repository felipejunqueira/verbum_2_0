package com.example.verbum.engine

import android.content.Context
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
        biblicalReference: String = ""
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

        return pipeline.evaluate(prompt, studentAnswer, concepts, biblicalReference)
    }

    suspend fun evaluateByRubricId(
        rubricId: String,
        prompt: String,
        studentAnswer: String,
        biblicalReference: String = ""
    ): EvaluationResult {
        val concepts = TheologicalRubrics.getRubric(rubricId)
        return evaluateAnswer(prompt, studentAnswer, concepts, biblicalReference)
    }

    override suspend fun answerBibleQuestion(userMessage: String): KnowledgeQueryResult =
        generateTutorReply(userMessage)

    suspend fun generateTutorReply(userMessage: String): KnowledgeQueryResult {
        val rag = BiblicalKnowledgeEngine.query(userMessage)
        val graphContext = pipeline.knowledgeGraph.queryRelationalContext(userMessage)
        val enrichedFacts = (rag.atomicFacts + graphContext.bridges).distinct()
        val enrichedRefs = (rag.biblicalReferences + graphContext.references).distinct()

        val provider = pipeline.gemmaProvider
        if (!rag.found || provider == null || !provider.isModelReady()) {
            return if (!rag.found && graphContext.bridges.isNotEmpty()) {
                val bridgeText = "Encontrei estas conexões no Grafo Bíblico: ${graphContext.bridges.take(2).joinToString("; ")}."
                KnowledgeQueryResult(
                    found = true,
                    title = graphContext.anchorNodes.firstOrNull()?.name?.replace("_", " ") ?: "Grafo Bíblico",
                    conciseAnswer = bridgeText,
                    atomicFacts = graphContext.bridges,
                    biblicalReferences = graphContext.references,
                    confidence = 0.65f
                )
            } else {
                rag.copy(atomicFacts = enrichedFacts, biblicalReferences = enrichedRefs)
            }
        }

        val reply = pipeline.memoryManager.runWith(ActiveEngine.MINI_LLM) {
            provider.generateTutorChatReply(
                userMessage = userMessage,
                atomicFacts = enrichedFacts,
                references = enrichedRefs,
                fallbackText = rag.conciseAnswer
            )
        }
        return rag.copy(
            conciseAnswer = reply,
            atomicFacts = enrichedFacts,
            biblicalReferences = enrichedRefs
        )
    }

    fun getConceptsForRubric(rubricId: String): List<TheologicalConcept> {
        return TheologicalRubrics.getRubric(rubricId)
    }
}
