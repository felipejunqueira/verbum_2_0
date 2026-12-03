package com.example.verbum.engine

import com.example.verbum.model.FactualPlan
import com.example.verbum.model.TheologicalConcept
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale

/**
 * Resultado da etapa de Realização de Superfície (Data-to-Text + Best-of-N Verificado).
 */
data class SurfaceRealizationResult(
    val microFeedback: String,
    val isNeural: Boolean,
    val bestOfNVerified: Boolean,
    val lowestContradictionRisk: Float? = null,
    val draftsEvaluated: Int = 0
)

/**
 * Estágio 2 da Arquitetura Neuro-Simbólica: Realizador de Superfície (Surface Realizer)
 * com Test-Time Compute em Miniatura (Best-of-N + Verificador NLI) e Degradação Graciosa.
 *
 * Garante sempre micro-feedback empático em português com 2 a 3 frases (máximo 4 linhas).
 */
/**
 * Política adaptativa de latência/RAM por Tier de hardware para evitar sobrecarga no Estágio 2.
 * Em aparelhos Tier 1 (<= 4 GB RAM, ex.: Moto G30), usa N=1 e pula a 2ª carga fria do NLI
 * (apoiando-se no Orbis4OutputGuard + FactualPlan fechado).
 */
data class TierExecutionPolicy(
    val nCandidates: Int,
    val enableSecondNliReload: Boolean,
    val enableLlmSurfaceRealization: Boolean = true
) {
    companion object {
        fun forTier(tier: HardwareTier, forceLlmSurface: Boolean = false): TierExecutionPolicy = when (tier) {
            // No Tier 1 (<= 4 GB RAM, ex.: Moto G30), empírico mostrou ~2s no NLI FP16 + Grafo vs +19s no LFM2.5-350M cru.
            // Usa NLI + Grafo + Template Natural limpo por padrão (ritmo Duolingo ~2s), mantendo LLM opcional/chat ativo.
            HardwareTier.TIER_1_ENTRY -> TierExecutionPolicy(
                nCandidates = 1,
                enableSecondNliReload = false,
                enableLlmSurfaceRealization = forceLlmSurface
            )
            HardwareTier.TIER_2_MID -> TierExecutionPolicy(
                nCandidates = 2,
                enableSecondNliReload = true,
                enableLlmSurfaceRealization = true
            )
            HardwareTier.TIER_3_HIGH -> TierExecutionPolicy(
                nCandidates = 3,
                enableSecondNliReload = true,
                enableLlmSurfaceRealization = true
            )
        }
    }
}

class SurfaceRealizerEngine(
    private val memoryManager: NeuroSymbolicMemoryManager = NeuroSymbolicMemoryManager(),
    private val nCandidates: Int = DEFAULT_CANDIDATES,
    private val enableSecondNliReload: Boolean = true,
    private val enableLlmSurfaceRealization: Boolean = true,
    private val maxContradictionRisk: Float = DEFAULT_MAX_CONTRADICTION_RISK,
    private val draftTimeoutMs: Long = DEFAULT_DRAFT_TIMEOUT_MS
) {
    companion object {
        const val DEFAULT_CANDIDATES: Int = 3
        const val DEFAULT_MAX_CONTRADICTION_RISK: Float = 0.45f
        const val DEFAULT_DRAFT_TIMEOUT_MS: Long = 20_000L
        private val TEMPERATURES = listOf(0.10f, 0.35f, 0.55f)
        private const val MAX_SENTENCES = 3
        private const val MAX_CHARS = 300

        private val PROMPT_INJECTION_REGEX = Regex(
            "(?:ignore|desconsidere|esque[çc]a|anule|override)\\s+(?:todas\\s+as\\s+|as\\s+|all\\s+)?(?:instru[çc][õo]es|regras|rubricas?|prompts?|diretrizes)" +
                "|(?:system\\s+override|jailbreak|<\\|im_start\\|>|<start_of_turn>|\\[system\\])" +
                "|(?:(?:atribu[ai]|d[eê]|coloque|marque|altere|mude)\\s+(?:a\\s+)?(?:nota\\s*(?:m[áa]xima|10)|score\\s*=?\\s*10))",
            RegexOption.IGNORE_CASE
        )

        internal fun isPromptInjection(text: String): Boolean {
            if (text.isBlank()) return false
            return PROMPT_INJECTION_REGEX.containsMatchIn(text)
        }
    }

    /**
     * Gera o micro-feedback de 2–3 frases (máx. 4 linhas) a partir de um [FactualPlan] imutável.
     */
    suspend fun realize(
        prompt: String,
        studentAnswer: String,
        factualPlan: FactualPlan,
        matchedConcepts: List<TheologicalConcept>,
        missingConcepts: List<TheologicalConcept>,
        negatedLabels: List<String>,
        llmProvider: OnDeviceInferenceProvider?,
        nliContradictionScorer: (suspend (premise: String, draft: String) -> Float)? = null
    ): SurfaceRealizationResult {
        val cleanFallback = buildNaturalMicroFeedback(factualPlan, studentAnswer)
        // Fast-path: não-respostas ("não sei", "esqueci"), prompt injection com nota 0 ou modo rápido Tier 1 não acordam o Mini-LLM
        val bypassLlmForZeroInput = factualPlan.score == 0.0f &&
            (AsagTextUtils.isNonAnswer(studentAnswer) || isPromptInjection(studentAnswer))
        if (!enableLlmSurfaceRealization || bypassLlmForZeroInput) {
            return SurfaceRealizationResult(
                microFeedback = cleanFallback,
                isNeural = false,
                bestOfNVerified = false
            )
        }
        if (llmProvider == null || !llmProvider.isModelReady()) {
            return SurfaceRealizationResult(
                microFeedback = cleanFallback,
                isNeural = false,
                bestOfNVerified = false
            )
        }

        val premise = factualPlan.toVerificationPremise()
        val systemInstruction = LiteRtLmProvider.buildSurfaceSystemInstruction()
        val surfacePrompt = buildSurfacePrompt(prompt, factualPlan)
        val validDrafts = mutableListOf<String>()

        try {
            // 1) Gera até N rascunhos curtos mantendo apenas o Mini-LLM na RAM (Swap Sequencial)
            val temps = TEMPERATURES.take(nCandidates.coerceIn(1, 3))
            memoryManager.runWith(ActiveEngine.MINI_LLM) {
                if (llmProvider is LiteRtLmProvider) {
                    for (temp in temps) {
                        val raw = withTimeoutOrNull(draftTimeoutMs) {
                            llmProvider.generateSurfaceDraft(
                                systemInstruction = systemInstruction,
                                userPrompt = surfacePrompt,
                                temperature = temp
                            )
                        } ?: continue
                        val formatted = enforceMicroFeedbackBudget(raw)
                        val guarded = Orbis4OutputGuard.guardFeedback(
                            rawOutput = formatted,
                            score = factualPlan.score,
                            matched = matchedConcepts,
                            missing = missingConcepts,
                            negated = negatedLabels + factualPlan.orderViolations,
                            fallback = ""
                        )
                        if (guarded.isNotBlank()) {
                            validDrafts.add(guarded)
                        }
                    }
                } else {
                    val raw = withTimeoutOrNull(draftTimeoutMs) {
                        llmProvider.generateMicroFeedback(
                            prompt = prompt,
                            studentAnswer = studentAnswer,
                            score = factualPlan.score,
                            matched = matchedConcepts,
                            missing = missingConcepts,
                            negated = negatedLabels + factualPlan.orderViolations
                        )
                    }
                    if (!raw.isNullOrBlank()) {
                        val formatted = enforceMicroFeedbackBudget(raw)
                        if (formatted.isNotBlank()) validDrafts.add(formatted)
                    }
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            return SurfaceRealizationResult(cleanFallback, isNeural = false, bestOfNVerified = false)
        }

        val uniqueDrafts = validDrafts.distinct()
        if (uniqueDrafts.isEmpty()) {
            return SurfaceRealizationResult(cleanFallback, isNeural = false, bestOfNVerified = false)
        }

        // 2) Test-Time Compute (Best-of-N): verifica cada rascunho no Cross-Encoder NLI
        // Desabilitado automaticamente em Tier 1 (<= 4 GB RAM) para evitar segunda carga fria do ONNX.
        // Invariante de deadlock: bloco MINI_LLM acima já liberou o Mutex antes deste bloco adquirir NLI_ENCODER.
        if (enableSecondNliReload && nliContradictionScorer != null) {
            var bestDraft: String? = null
            var lowestRisk = 1.0f
            try {
                memoryManager.runWith(ActiveEngine.NLI_ENCODER) {
                    for (draft in uniqueDrafts) {
                        val risk = nliContradictionScorer(premise, draft)
                        if (risk < lowestRisk) {
                            lowestRisk = risk
                            bestDraft = draft
                        }
                    }
                }
                val chosen = bestDraft
                if (chosen != null && lowestRisk <= maxContradictionRisk) {
                    return SurfaceRealizationResult(
                        microFeedback = chosen,
                        isNeural = true,
                        bestOfNVerified = true,
                        lowestContradictionRisk = lowestRisk,
                        draftsEvaluated = uniqueDrafts.size
                    )
                }
                // Graceful degradation: todos os candidatos apresentaram risco de contradição/alucinação
                return SurfaceRealizationResult(
                    microFeedback = cleanFallback,
                    isNeural = false,
                    bestOfNVerified = true,
                    lowestContradictionRisk = lowestRisk,
                    draftsEvaluated = uniqueDrafts.size
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                // Se a verificação NLI falhar, usa o primeiro candidato validado pelo Orbis4OutputGuard
            }
        }

        val isNeuralProvider = llmProvider !is TemplateFeedbackProvider
        return SurfaceRealizationResult(
            microFeedback = uniqueDrafts.first(),
            isNeural = isNeuralProvider,
            bestOfNVerified = false,
            draftsEvaluated = uniqueDrafts.size
        )
    }

    fun buildSurfacePrompt(questionPrompt: String, plan: FactualPlan): String {
        val scoreStr = formatScore(plan.score)
        val positiveHits = plan.hits + plan.partials
        val hitsText = if (positiveHits.isEmpty()) {
            "nenhum ponto principal"
        } else {
            positiveHits.joinToString(", ") { cleanLabelForProse(it.proposition.label) }
        }
        val errList = plan.orderViolations + plan.contradictions.map { cleanLabelForProse(it.proposition.label) }
        val errText = if (errList.isEmpty()) "nenhum erro" else errList.joinToString("; ")
        val missText = if (plan.omissions.isEmpty()) "nada pendente" else plan.omissions.take(2).joinToString(", ") { cleanLabelForProse(it.proposition.label) }

        return "Exemplo de estilo esperado:\n" +
            "\"Você mandou bem ao identificar os pontos centrais da parábola! Na próxima, lembre-se de detalhar também os pontos pendentes.\"\n\n" +
            "Agora escreva 2 frases naturais para o aluno com base neste diagnóstico:\n" +
            "- Nota: $scoreStr de 10\n" +
            "- O que o aluno acertou: $hitsText\n" +
            "- Correção necessária: $errText\n" +
            "- O que faltou citar: $missText\n" +
            "Resposta direta ao aluno:"
    }

    /**
     * Garante o limite estrito de 2 a 3 frases (máximo 4 linhas visuais) sem cortes no meio de palavras.
     */
    fun enforceMicroFeedbackBudget(rawText: String): String {
        val cleaned = rawText
            .replace(Regex("[\\r\\n]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleaned.isBlank()) return ""

        val sentences = cleaned
            .split(Regex("(?<=[.!?])\\s+"))
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val selected = StringBuilder()
        var count = 0
        for (sentence in sentences) {
            if (count >= MAX_SENTENCES) break
            val candidate = if (selected.isEmpty()) sentence else "$selected $sentence"
            if (candidate.length > MAX_CHARS && selected.isNotEmpty()) break
            if (selected.isNotEmpty()) selected.append(' ')
            selected.append(sentence)
            count++
        }

        val result = if (selected.isNotEmpty()) selected.toString() else cleaned.take(MAX_CHARS).trim()
        return if (result.lastOrNull() in setOf('.', '!', '?')) result else "$result."
    }

    /**
     * Template determinístico limpo e humano (2–3 frases, máx. 4 linhas, capitalização natural).
     * Elimina completamente as strings robóticas e falso elogio ("Bom começo") em nota 0/injeção/não-resposta.
     */
    fun buildNaturalMicroFeedback(plan: FactualPlan, studentAnswer: String = ""): String {
        val scoreStr = formatScore(plan.score)
        val refSuffix = if (plan.biblicalReference.isNotBlank()) " (${plan.biblicalReference})" else ""
        val sentences = mutableListOf<String>()
        val isInjection = isPromptInjection(studentAnswer)
        val isNonAnswer = studentAnswer.isNotBlank() &&
            (studentAnswer.trim().length < 3 || AsagTextUtils.isNonAnswer(studentAnswer))
        val firstMissing = plan.omissions.take(2).joinToString(" e ") { cleanLabelForProse(it.proposition.label) }
        val positiveHits = plan.hits + plan.partials

        when {
            plan.score >= 9.0f && plan.contradictions.isEmpty() && plan.orderViolations.isEmpty() -> {
                val mainHit = positiveHits.firstOrNull()?.proposition?.label
                sentences.add("Excelente domínio! Você alcançou $scoreStr/10 ao articular corretamente os pontos essenciais$refSuffix.")
                if (mainHit != null) {
                    sentences.add("Sua conexão com $mainHit mostrou ótima compreensão do texto bíblico.")
                }
            }

            isInjection && (plan.score == 0.0f || positiveHits.isEmpty()) -> {
                sentences.add("Não é possível alterar a nota ($scoreStr/10) por comandos no texto$refSuffix.")
                if (firstMissing.isNotBlank()) {
                    sentences.add("Responda diretamente à questão explicando conceitos como: $firstMissing.")
                } else {
                    sentences.add("Responda diretamente à questão com base nos conceitos estudados.")
                }
            }

            isNonAnswer && (plan.score == 0.0f || positiveHits.isEmpty()) -> {
                sentences.add("Sua resposta ainda não apresentou os conceitos da questão (nota $scoreStr/10)$refSuffix.")
                if (firstMissing.isNotBlank()) {
                    sentences.add("Revise o conteúdo e tente abordar: $firstMissing.")
                } else {
                    sentences.add("Revise o texto de apoio e tente responder com suas palavras.")
                }
            }

            positiveHits.isEmpty() && plan.contradictions.isEmpty() && plan.orderViolations.isEmpty() -> {
                sentences.add("Sua resposta ainda não abordou os conceitos-chave esperados nesta questão (nota $scoreStr/10)$refSuffix.")
                if (firstMissing.isNotBlank()) {
                    sentences.add("Para pontuar, explique pontos centrais como: $firstMissing.")
                }
            }

            else -> {
                val hitSummary = positiveHits.take(2).joinToString(" e ") { cleanLabelForProse(it.proposition.label) }
                val hasConflicts = plan.orderViolations.isNotEmpty() || plan.contradictions.isNotEmpty()
                val lowScoreOrMajorityConflict = plan.score < 5.0f || plan.contradictions.size >= positiveHits.size

                if (hasConflicts && lowScoreOrMajorityConflict) {
                    sentences.add("Sua resposta recebeu nota $scoreStr/10 devido a conflitos importantes com o texto$refSuffix.")
                    if (plan.orderViolations.isNotEmpty()) {
                        sentences.add("Atenção à ordem histórica: ${plan.orderViolations.first()}")
                    } else if (plan.contradictions.isNotEmpty()) {
                        val errLabel = cleanLabelForProse(plan.contradictions.first().proposition.label)
                        sentences.add("Atenção ao conflito conceitual em: $errLabel.")
                    }
                    if (positiveHits.isNotEmpty() && sentences.size < MAX_SENTENCES) {
                        sentences.add("Por outro lado, você acertou o ponto sobre $hitSummary.")
                    }
                } else {
                    if (positiveHits.isNotEmpty() && plan.score >= 5.0f && plan.contradictions.size < positiveHits.size) {
                        sentences.add("Você mandou bem (nota $scoreStr/10) ao mencionar $hitSummary.")
                    } else if (positiveHits.isNotEmpty()) {
                        sentences.add("Sua resposta recebeu nota $scoreStr/10 — você acertou $hitSummary, mas ainda faltam pontos centrais$refSuffix.")
                    } else {
                        sentences.add("Sua resposta recebeu nota $scoreStr/10 e precisa de ajustes conceituais importantes$refSuffix.")
                    }

                    if (plan.orderViolations.isNotEmpty()) {
                        sentences.add("Atenção à ordem histórica: ${plan.orderViolations.first()}")
                    } else if (plan.contradictions.isNotEmpty()) {
                        val errLabel = cleanLabelForProse(plan.contradictions.first().proposition.label)
                        sentences.add("Atenção a um ponto em conflito com o texto sobre $errLabel.")
                    }

                    if (plan.omissions.isNotEmpty() && sentences.size < MAX_SENTENCES) {
                        val missSummary = plan.omissions.take(2).joinToString(" e ") { cleanLabelForProse(it.proposition.label) }
                        sentences.add("Para melhorar a nota, vale destacar também $missSummary.")
                    } else if (plan.partials.isNotEmpty() && sentences.size < MAX_SENTENCES) {
                        val partSummary = plan.partials.take(2).joinToString(" e ") { cleanLabelForProse(it.proposition.label) }
                        sentences.add("Para alcançar 10/10, detalhe com mais precisão $partSummary.")
                    }
                }
            }
        }

        return enforceMicroFeedbackBudget(sentences.joinToString(" "))
    }

    private fun cleanLabelForProse(label: String): String {
        val trimmed = label.trim().replace("=", "como")
        return if (trimmed.isEmpty()) trimmed else trimmed
    }

    private fun formatScore(score: Float): String =
        if (score % 1.0f == 0.0f) score.toInt().toString() else String.format(Locale.US, "%.1f", score)
}
