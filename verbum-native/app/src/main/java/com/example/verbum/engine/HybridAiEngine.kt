package com.example.verbum.engine

import android.content.Context
import com.example.verbum.model.EvaluationResult
import com.example.verbum.model.TheologicalConcept

/**
 * Motor de IA Local e Matriz Híbrida do Verbum (BioBlocks Hybrid Engine).
 * Orquestra o [VerbumEvaluationPipeline] e a consulta teológica local ([BiblicalKnowledgeEngine]),
 * preservando retrocompatibilidade total com os ViewModels e componentes legados.
 */
class HybridAiEngine(
    val pipeline: VerbumEvaluationPipeline = VerbumEvaluationPipeline(),
    private val evaluator: RubricEvaluator? = null,
    private val feedbackGenerator: FeedbackGenerator? = null
) {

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
            gemmaProvider = null
        ),
        evaluator = evaluator,
        feedbackGenerator = feedbackGenerator
    )

    suspend fun evaluateAnswer(
        prompt: String,
        studentAnswer: String,
        concepts: List<TheologicalConcept>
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

        return pipeline.evaluate(prompt, studentAnswer, concepts)
    }

    suspend fun evaluateByRubricId(
        rubricId: String,
        prompt: String,
        studentAnswer: String
    ): EvaluationResult {
        val concepts = TheologicalRubrics.getRubric(rubricId)
        return evaluateAnswer(prompt, studentAnswer, concepts)
    }

    suspend fun generateTutorReply(userMessage: String): KnowledgeQueryResult {
        val rag = BiblicalKnowledgeEngine.query(userMessage)
        val provider = pipeline.gemmaProvider
        if (!rag.found || provider == null || !provider.isModelReady()) {
            return rag
        }
        val reply = provider.generateTutorChatReply(
            userMessage = userMessage,
            atomicFacts = rag.atomicFacts,
            references = rag.biblicalReferences,
            fallbackText = rag.conciseAnswer
        )
        return rag.copy(conciseAnswer = reply)
    }

    fun getConceptsForRubric(rubricId: String): List<TheologicalConcept> {
        return TheologicalRubrics.getRubric(rubricId)
    }
}
