package com.example.verbum.engine

import com.example.verbum.model.EvaluationResult
import com.example.verbum.model.TheologicalConcept

/**
 * Interface Strategy (Padrão Provider) desacoplando a UI do motor de IA.
 * Permite operar 100% offline com [LocalNeuroSymbolicProvider] e acoplar
 * futuramente um RemoteAiProvider (ex.: FastAPI/Ollama ou nuvem) sem alterar telas.
 */
interface BibleAiProvider {
    val providerId: String

    suspend fun evaluateDiscursive(
        prompt: String,
        studentAnswer: String,
        concepts: List<TheologicalConcept>,
        biblicalReference: String = ""
    ): EvaluationResult

    suspend fun answerBibleQuestion(userMessage: String): KnowledgeQueryResult
}
