package com.example.verbum.engine

import android.content.Context
import android.os.Debug
import android.util.Log
import com.example.verbum.domain.ActiveDomainPack
import com.example.verbum.model.EvaluationResult
import com.example.verbum.model.EvaluationTimings
import com.example.verbum.model.TheologicalConcept
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Pipeline Neuro-Simbólico Integrado do Verbum (Compound AI — 2 Estágios + Swap Sequencial de RAM).
 *
 * - Estágio 1 ([NeuroSymbolicAsagEngine]): Cross-Encoder NLI FP16 (ONNX Runtime) sobre Proposições
 *   Atômicas + Verificador Cronológico/Relacional no Grafo de Conhecimento SQLite (`conhecimento.db`)
 *   + Fallback Simbólico Determinístico.
 * - Estágio 2 ([SurfaceRealizerEngine]): Realização de Superfície (2–3 frases, máx. 4 linhas)
 *   com política adaptativa por Tier de RAM (Tier 1 usa N=1 sem 2ª recarga do NLI; Tier 2/3 usa Best-of-N).
 */
class VerbumEvaluationPipeline(
    val asagEngine: AsagScoringEngine = AsagScoringEngine(),
    val gemmaProvider: OnDeviceInferenceProvider? = null,
    val nliEncoder: NliCrossEncoder? = null,
    val knowledgeGraph: KnowledgeGraphEngine = ActiveDomainPack.current.createFallbackGraph(),
    val embeddingEncoder: DenseEmbeddingEncoder? = null,
    val memoryManager: NeuroSymbolicMemoryManager = NeuroSymbolicMemoryManager(
        onUnload = { engine ->
            when (engine) {
                ActiveEngine.EMBEDDING_ENCODER -> runCatching { embeddingEncoder?.close() }
                ActiveEngine.NLI_ENCODER -> runCatching { nliEncoder?.close() }
                ActiveEngine.MINI_LLM -> runCatching { (gemmaProvider as? LiteRtLmProvider)?.close() }
                ActiveEngine.NONE -> Unit
            }
        }
    ),
    val executionPolicy: TierExecutionPolicy = TierExecutionPolicy(nCandidates = 3, enableSecondNliReload = true),
    val timeoutMillis: Long = DEFAULT_TIMEOUT_MS,
    private val appContext: Context? = null
) {
    companion object {
        const val DEFAULT_TIMEOUT_MS: Long = 45_000L
        private const val TELEMETRY_TAG = "VerbumTelemetry"
    }

    val hybridSearchEngine: HybridSearchEngine = HybridSearchEngine(
        knowledgeGraph = knowledgeGraph,
        embeddingEncoder = embeddingEncoder,
        context = appContext,
        memoryManager = memoryManager
    )

    private val neuroSymbolicAsag: NeuroSymbolicAsagEngine = NeuroSymbolicAsagEngine(
        nliEncoder = nliEncoder,
        knowledgeGraph = knowledgeGraph,
        symbolicEngine = asagEngine,
        memoryManager = memoryManager
    )

    private val surfaceRealizer: SurfaceRealizerEngine = SurfaceRealizerEngine(
        memoryManager = memoryManager,
        nCandidates = executionPolicy.nCandidates,
        enableSecondNliReload = executionPolicy.enableSecondNliReload,
        enableLlmSurfaceRealization = executionPolicy.enableLlmSurfaceRealization,
        draftTimeoutMs = timeoutMillis
    )

    constructor(
        context: Context,
        asagEngine: AsagScoringEngine = AsagScoringEngine(),
        explicitModelPath: String? = null,
        timeoutMillis: Long = DEFAULT_TIMEOUT_MS
    ) : this(
        asagEngine = asagEngine,
        gemmaProvider = LiteRtLmProvider(
            context = context,
            explicitModelPath = explicitModelPath,
            hardwareTier = NeuroSymbolicMemoryManager.detectMemoryProfile(context).tier
        ),
        nliEncoder = OnnxNliCrossEncoder(context),
        knowledgeGraph = KnowledgeGraphEngine.fromContext(context),
        embeddingEncoder = OnnxEmbeddingEncoder(context),
        executionPolicy = TierExecutionPolicy.forTier(
            NeuroSymbolicMemoryManager.detectMemoryProfile(context).tier
        ),
        timeoutMillis = timeoutMillis,
        appContext = context.applicationContext
    )

    private val fallbackWarmupState = MutableStateFlow(
        if (nliEncoder?.isReady() == true) NliWarmupState.READY else NliWarmupState.UNAVAILABLE
    )
    private val warmupLaunchLock = Any()
    private var warmupJob: Job? = null

    val nliWarmupState: StateFlow<NliWarmupState>
        get() = (nliEncoder as? OnnxNliCrossEncoder)?.warmupState ?: fallbackWarmupState.asStateFlow()

    val isModelReady: Boolean
        get() = gemmaProvider?.isModelReady() == true

    val isNliReady: Boolean
        get() = nliEncoder?.isReady() == true

    suspend fun warmUpNli(): Boolean {
        val enc = nliEncoder ?: run {
            fallbackWarmupState.value = NliWarmupState.UNAVAILABLE
            return false
        }
        if (enc is OnnxNliCrossEncoder) {
            if (!enc.isReady()) {
                return enc.warmUp()
            }
            return memoryManager.runWith(ActiveEngine.NLI_ENCODER) {
                enc.warmUp()
            }
        }
        val ready = enc.isReady()
        fallbackWarmupState.value = if (ready) NliWarmupState.READY else NliWarmupState.UNAVAILABLE
        return ready
    }

    fun triggerNliWarmUp(scope: CoroutineScope) {
        synchronized(warmupLaunchLock) {
            if (warmupJob?.isActive == true) return
            val onnxEnc = nliEncoder as? OnnxNliCrossEncoder
            if (onnxEnc != null && onnxEnc.isLoaded() && nliWarmupState.value == NliWarmupState.READY) {
                return
            }
            if (onnxEnc == null && nliWarmupState.value == NliWarmupState.READY) {
                return
            }
            warmupJob = scope.launch(Dispatchers.Default) {
                warmUpNli()
            }
        }
    }

    val providerName: String
        get() = when {
            isNliReady && isModelReady -> "Neuro-Simbólico (NLI ONNX + Grafo + Gemma)"
            isNliReady -> "Neuro-Simbólico (Cross-Encoder NLI + Grafo)"
            isModelReady -> "Grafo + Rubrica + ${gemmaProvider?.providerName ?: "Mini-LLM"}"
            else -> "Grafo + Rubrica Simbólica (Offline)"
        }

    suspend fun evaluate(
        prompt: String,
        studentAnswer: String,
        concepts: List<TheologicalConcept>,
        biblicalReference: String = "",
        enableBestOfNSurface: Boolean = false
    ): EvaluationResult {
        val totalStart = System.nanoTime()
        val onnxEnc = nliEncoder as? OnnxNliCrossEncoder
        onnxEnc?.resetBatchMetrics()

        // Estágio 0 (Fluxo 2 ASAG — Matriz.pdf Cap. 4.4): SQLite FTS5 BM25 leve (< 2 ms, 0 MB RAM).
        // NÃO carrega OnnxEmbeddingEncoder para não evictar mDeBERTa-v3 da RAM nem pontuar por cosseno.
        val trimmedAnswer = studentAnswer.trim()
        val hybridResult = withContext(Dispatchers.Default) {
            hybridSearchEngine.searchFtsOnly(trimmedAnswer, topK = 5)
        }

        // Estágio 1 em Dispatchers.Default (Cross-Encoder NLI residente em RAM + Grafo PPR/BFS + Prova Negativa)
        val stage1Start = System.nanoTime()
        val stage1 = withContext(Dispatchers.Default) {
            neuroSymbolicAsag.evaluate(
                concepts = concepts,
                studentAnswer = studentAnswer,
                biblicalReference = biblicalReference
            )
        }
        val stage1Ms = (System.nanoTime() - stage1Start) / 1_000_000L
        val plan = stage1.factualPlan

        val tokLoadMs = onnxEnc?.lastTokenizerLoadMs ?: 0L
        val sessLoadMs = onnxEnc?.lastSessionLoadMs ?: 0L

        // Estágio 2: Realização de Superfície (Template Determinístico ou Best-of-N SLM + NLI sob demanda)
        val stage2Start = System.nanoTime()
        val nliVerifier: (suspend (String, String) -> Float)? =
            if ((enableBestOfNSurface || executionPolicy.enableSecondNliReload) &&
                nliEncoder != null && nliEncoder.isReady()
            ) {
                { premise, draft -> nliEncoder.contradictionRisk(premise, draft) }
            } else {
                null
            }

        val activeRealizer = if (enableBestOfNSurface) {
            SurfaceRealizerEngine(
                memoryManager = memoryManager,
                nCandidates = 2,
                enableSecondNliReload = (nliVerifier != null),
                enableLlmSurfaceRealization = true,
                draftTimeoutMs = timeoutMillis
            )
        } else {
            surfaceRealizer
        }

        val realization = activeRealizer.realize(
            prompt = prompt,
            studentAnswer = studentAnswer,
            factualPlan = plan,
            matchedConcepts = stage1.matchedConcepts,
            missingConcepts = stage1.missingConcepts,
            negatedLabels = stage1.negatedLabels,
            llmProvider = gemmaProvider,
            nliContradictionScorer = nliVerifier
        )
        val stage2Ms = (System.nanoTime() - stage2Start) / 1_000_000L
        val totalMs = (System.nanoTime() - totalStart) / 1_000_000L

        val onnxCalls = if (onnxEnc != null) onnxEnc.lastInferenceCallCount else plan.onnxCallCount
        val ramPssMb = runCatching {
            val memInfo = Debug.MemoryInfo()
            Debug.getMemoryInfo(memInfo)
            memInfo.totalPss / 1024f
        }.getOrDefault(0f)
        val nativeHeapMb = runCatching {
            Debug.getNativeHeapAllocatedSize() / (1024f * 1024f)
        }.getOrDefault(0f)

        val timings = EvaluationTimings(
            tokenizerLoadMs = tokLoadMs,
            nliSessionLoadMs = sessLoadMs,
            stage1Ms = stage1Ms,
            stage2SurfaceMs = stage2Ms,
            totalMs = totalMs,
            onnxCallCount = onnxCalls,
            ramPssMb = ramPssMb,
            nativeHeapMb = nativeHeapMb,
            hybridSearchMs = hybridResult.latencyMs
        )
        runCatching {
            Log.i(
                TELEMETRY_TAG,
                "ASAG score=${plan.score} nli=${stage1.nliActive} llm=${realization.isNeural} " +
                    "bestOfN=${realization.bestOfNVerified} hybridMs=${hybridResult.latencyMs} " +
                    "onnxCalls=$onnxCalls tokMs=$tokLoadMs sessMs=$sessLoadMs " +
                    "stage1Ms=$stage1Ms stage2Ms=$stage2Ms totalMs=$totalMs " +
                    "ramPssMb=$ramPssMb nativeHeapMb=$nativeHeapMb"
            )
        }

        val realizerMode = resolveSurfaceRealizerMode(
            enableBestOfNSurface = enableBestOfNSurface,
            realization = realization
        )

        val engineLabel = buildEngineBadge(
            nliActive = stage1.nliActive,
            isNeuralFeedback = realization.isNeural,
            bestOfNVerified = realization.bestOfNVerified,
            llmName = gemmaProvider?.providerName,
            scoringSource = plan.scoringSource
        )

        return EvaluationResult(
            score = plan.score,
            isPassed = plan.isPassed,
            matchedConcepts = stage1.matchedConcepts,
            missingConcepts = stage1.missingConcepts,
            formativeFeedback = realization.microFeedback,
            detectedNegations = stage1.negatedLabels,
            engineUsed = engineLabel,
            isNeuralFeedback = realization.isNeural,
            propositionEvaluations = plan.propositionEvaluations,
            orderViolations = plan.orderViolations,
            graphBridges = plan.graphBridges,
            nliEngineActive = stage1.nliActive,
            bestOfNVerified = realization.bestOfNVerified,
            timings = timings,
            subgraphEdges = plan.subgraphEdges,
            chronologicalDiagnostic = plan.chronologicalDiagnostic,
            hybridSearchHits = hybridResult.hits,
            hybridSearchUsedEmbeddings = hybridResult.usedDenseEmbeddings,
            hybridSearchMs = hybridResult.latencyMs,
            pprTopNodes = plan.pprTopNodes,
            topologicalNegativeProof = plan.topologicalNegativeProof,
            bestOfNDraftsCount = realization.draftsEvaluated,
            bestOfNLowestContradiction = realization.lowestContradictionRisk,
            surfaceRealizerMode = realizerMode
        )
    }

    private fun resolveSurfaceRealizerMode(
        enableBestOfNSurface: Boolean,
        realization: SurfaceRealizationResult
    ): String = when {
        !enableBestOfNSurface && !executionPolicy.enableLlmSurfaceRealization ->
            "Template Determinístico (FactualPlan)"
        gemmaProvider == null || !gemmaProvider.isModelReady() ->
            "Template Determinístico (SLM não instalado)"
        realization.bestOfNVerified && realization.isNeural ->
            "Best-of-N (SLM + NLI Verificado)"
        realization.bestOfNVerified && !realization.isNeural ->
            "Best-of-N → Fallback Seguro (NLI vetou risco)"
        realization.isNeural ->
            "${gemmaProvider.providerName} + Orbis4OutputGuard"
        else ->
            "Template Determinístico (FactualPlan)"
    }

    suspend fun evaluateByRubricId(
        rubricId: String,
        prompt: String,
        studentAnswer: String,
        biblicalReference: String = "",
        enableBestOfNSurface: Boolean = false
    ): EvaluationResult {
        val concepts = TheologicalRubrics.getRubric(rubricId)
        return evaluate(prompt, studentAnswer, concepts, biblicalReference, enableBestOfNSurface)
    }

    suspend fun evaluateAnswer(
        prompt: String,
        studentAnswer: String,
        concepts: List<TheologicalConcept>,
        biblicalReference: String = "",
        enableBestOfNSurface: Boolean = false
    ): EvaluationResult = evaluate(prompt, studentAnswer, concepts, biblicalReference, enableBestOfNSurface)

    fun evaluateDiagnostic(
        concepts: List<TheologicalConcept>,
        studentAnswer: String,
        maxScore: Float = 10.0f
    ): AsagDiagnosticResult = asagEngine.evaluateDiagnostic(concepts, studentAnswer, maxScore)

    private fun buildEngineBadge(
        nliActive: Boolean,
        isNeuralFeedback: Boolean,
        bestOfNVerified: Boolean,
        llmName: String?,
        scoringSource: String = ""
    ): String = when {
        nliActive && isNeuralFeedback && bestOfNVerified ->
            "Cross-Encoder NLI + Grafo + Best-of-N Verificado"
        nliActive && isNeuralFeedback ->
            "Cross-Encoder NLI + Grafo + ${llmName ?: "Mini-LLM"}"
        nliActive ->
            scoringSource.ifBlank { "Cross-Encoder NLI + Grafo" }
        isNeuralFeedback ->
            llmName ?: "Grafo + Mini-LLM On-Device"
        else ->
            "Grafo + Rubrica Atômica (Offline)"
    }
}
