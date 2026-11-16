package com.example.verbum.engine

import com.example.verbum.model.TheologicalConcept

/**
 * Interface de abstração para inferência de IA local on-device (MediaPipe GenAI / Fallback determinístico).
 */
interface OnDeviceInferenceProvider {
    val providerName: String
    fun isModelReady(): Boolean

    suspend fun generateMicroFeedback(
        prompt: String,
        studentAnswer: String,
        score: Float,
        matched: List<TheologicalConcept>,
        missing: List<TheologicalConcept>,
        negated: List<String>
    ): String

    suspend fun generateTutorChatReply(
        userMessage: String,
        atomicFacts: List<String>,
        references: List<String>,
        fallbackText: String
    ): String = fallbackText
}

/**
 * Provedor de Feedback Pedagógico Determinístico baseado na Matriz de Regras e Conceitos da Rubrica.
 * Funciona offline, 0 MB adicionais, instantâneo (<1ms), sem sorteios randômicos.
 */
class TemplateFeedbackProvider : OnDeviceInferenceProvider {
    override val providerName: String = "TemplateFeedbackProvider (Regras da Rubrica/Offline)"
    override fun isModelReady(): Boolean = true

    override suspend fun generateMicroFeedback(
        prompt: String,
        studentAnswer: String,
        score: Float,
        matched: List<TheologicalConcept>,
        missing: List<TheologicalConcept>,
        negated: List<String>
    ): String {
        if (score >= 9.0f || (missing.isEmpty() && matched.isNotEmpty())) {
            val primaryPraise = "Excelente raciocínio teológico! Você dominou este fundamento! 📖"
            val details = when {
                matched.size >= 2 ->
                    "Você explicou perfeitamente ${matched[0].label.lowercase()} e ${matched[1].label.lowercase()}."
                matched.isNotEmpty() ->
                    "Você articulou muito bem o conceito de ${matched[0].label.lowercase()}."
                else ->
                    "Sua resposta expressou com fidelidade os princípios proféticos requeridos pela rubrica."
            }
            val conclusion = "Continue avançando na jornada da profecia para desvendar os próximos mistérios!"
            return "$primaryPraise $details $conclusion"
        }

        if (score >= 6.0f) {
            val encouragement = "Muito bem! Sua resposta demonstrou bom discernimento bíblico! 💡"
            val hitDetail = if (matched.isNotEmpty()) {
                "Você acertou ao destacar ${matched.first().label.lowercase()}."
            } else ""
            val missHint = if (missing.isNotEmpty()) {
                "Para aprofundar ainda mais, lembre-se também de incluir ${missing.first().label.lowercase()}."
            } else {
                "Você está no caminho certo!"
            }
            val alertNegation = if (negated.isNotEmpty()) {
                "Atenção: verifique uma possível contradição em relação a ${negated.joinToString(", ") { it.lowercase() }}."
            } else ""
            val closing = "Você passou! Revise esse detalhe para gabaritar na próxima!"
            return listOf(encouragement, hitDetail, missHint, alertNegation, closing)
                .filter { it.isNotBlank() }
                .joinToString(" ")
        }

        val alertNegation = if (negated.isNotEmpty()) {
            "Atenção: parece que houve uma negação involuntária de ${negated.joinToString(", ") { it.lowercase() }}. "
        } else ""

        return when {
            matched.isNotEmpty() -> {
                "Bom começo! Você já identificou ${matched.first().label.lowercase()}, o que é muito positivo. " +
                    (if (missing.isNotEmpty()) "Entretanto, não se esqueça de mencionar ${missing.take(2).joinToString(" e ") { it.label.lowercase() }}. " else "") +
                    "Releia o texto bíblico com atenção e tente de novo — você consegue!"
            }
            else -> {
                "Quase lá! ${alertNegation}Para responder com precisão, focalize os elementos essenciais da profecia, especialmente " +
                    (if (missing.isNotEmpty()) missing.take(2).joinToString(" e ") { it.label.lowercase() } else "o contexto bíblico") +
                    ". Vamos tentar mais uma vez juntos!"
            }
        }
    }
}
