package com.example.verbum.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.verbum.engine.BiblicalKnowledgeEngine
import com.example.verbum.engine.HybridAiEngine
import com.example.verbum.engine.LiteRtModelSpec
import com.example.verbum.engine.ModelDownloadState
import com.example.verbum.engine.ModelFileManager
import com.example.verbum.engine.NeuroSymbolicMemoryManager
import com.example.verbum.model.ChatMessage
import com.example.verbum.model.EvaluationResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID

/** Item de Desafio Discursivo corrigido ao vivo pela Matriz Orbis-4 no Chat do Mentor. */
data class DiscursiveChallengeItem(
    val id: String,
    val title: String,
    val prompt: String,
    val biblicalReference: String,
    val rubricId: String
)

/** Repositório do Mentor Bíblico Orbis-4 Offline (RAG + Grafo + NLI + LiteRT-LM On-Device). */
class ChatMentorRepository(
    private val context: Context? = null,
    private val aiEngine: HybridAiEngine = HybridAiEngine()
) {
    companion object {
        private const val FALLBACK_STATUS = "Mentor Offline (Grafo + RAG)"
        private const val NEURAL_ACTIVE_STATUS = "Mentor Neural Offline Ativo"
        private const val NLI_FALLBACK_STATUS = "Fallback Simbólico + Grafo (Cross-Encoder não instalado)"
    }

    private val _messages = MutableStateFlow(
        listOf(
            ChatMessage(
                id = "welcome_1",
                isFromUser = false,
                text = "Graça e paz, jovem pesquisador da profecia! 🕊️ Sou Elias, seu Mentor Bíblico Orbis-4. " +
                    "Tire dúvidas bíblicas com base nas Escrituras ou inicie um Desafio Discursivo " +
                    "para receber nota e micro-feedback na hora!",
                biblicalReferences = listOf("Dn 12:4", "Ap 1:3")
            )
        )
    )
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _isTyping = MutableStateFlow(false)
    val isTyping: StateFlow<Boolean> = _isTyping.asStateFlow()

    private val _activeChallenge = MutableStateFlow<DiscursiveChallengeItem?>(null)
    val activeChallenge: StateFlow<DiscursiveChallengeItem?> = _activeChallenge.asStateFlow()

    private val _modelStatusText = MutableStateFlow(resolveInitialStatusText())
    val modelStatusText: StateFlow<String> = _modelStatusText.asStateFlow()

    private val _downloadState = MutableStateFlow(resolveInitialDownloadState())
    val downloadState: StateFlow<ModelDownloadState> = _downloadState.asStateFlow()

    private val _nliStatusText = MutableStateFlow(resolveInitialNliStatusText())
    val nliStatusText: StateFlow<String> = _nliStatusText.asStateFlow()

    private val _nliDownloadState = MutableStateFlow(resolveInitialNliDownloadState())
    val nliDownloadState: StateFlow<ModelDownloadState> = _nliDownloadState.asStateFlow()

    private val _selectedLiteRtModel = MutableStateFlow(resolveInitialSelectedModel())
    val selectedLiteRtModel: StateFlow<LiteRtModelSpec> = _selectedLiteRtModel.asStateFlow()

    private val _hfAccessToken = MutableStateFlow(context?.let(ModelFileManager::getHfAccessToken).orEmpty())
    val hfAccessToken: StateFlow<String> = _hfAccessToken.asStateFlow()

    val suggestedQuestions = listOf(
        "Quem é a pedra que atinge a estátua em Daniel 2?",
        "O que significam as 2300 tardes e manhãs?",
        "Por que Deus enviou o Dilúvio nos dias de Noé?",
        "Qual é a importância do Sábado em Êxodo 20?",
        "Por que os 3 hebreus foram para a fornalha ardente?",
        "Como será a vida dos salvos na Nova Jerusalém?"
    )

    private val challenges = listOf(
        DiscursiveChallengeItem("ch_daniel_2", "Daniel 2 — A Estátua e a Pedra", "Explique os quatro impérios metálicos da estátua de Nabucodonosor, a divisão dos pés de ferro e barro e o significado da pedra.", "Daniel 2:31-45", "daniel_2_estatua"),
        DiscursiveChallengeItem("ch_2300_dias", "Daniel 8:14 — As 2300 Tardes e Manhãs", "Explique como o princípio dia-ano conecta 457 a.C. a 1844 d.C. e o que Cristo iniciou no Santuário Celestial.", "Daniel 8:14; Hebreus 9:23-24", "daniel_8_2300_dias"),
        DiscursiveChallengeItem("ch_diluvio", "Gênesis 6–9 — O Dilúvio e a Arca", "Por que Deus enviou o Dilúvio, como Noé agiu com fé e qual foi o sinal da aliança após as águas?", "Gênesis 6:5-14; 9:13-15", "genesis_6_diluvio"),
        DiscursiveChallengeItem("ch_sabado", "Êxodo 20:8-11 — O Memorial do Sábado", "Explique a origem do Sábado na Criação, seu papel como selo e sinal em Êxodo 20 e sua continuidade segundo Jesus.", "Êxodo 20:8-11; Gênesis 2:1-3", "exodo_20_sabado")
    )
    private var challengeCursor = 0

    fun refreshModelStatus() {
        val ctx = context ?: run {
            _modelStatusText.value = FALLBACK_STATUS
            _nliStatusText.value = NLI_FALLBACK_STATUS
            return
        }
        val displayName = ModelFileManager.getLoadedModelDisplayName(ctx)
        if (displayName != null) {
            _modelStatusText.value = NEURAL_ACTIVE_STATUS
            _downloadState.value = ModelFileManager.getCurrentModelState(ctx)
        } else {
            _modelStatusText.value = FALLBACK_STATUS
            if (_downloadState.value is ModelDownloadState.Ready) _downloadState.value = ModelDownloadState.Idle
        }

        val nliDisplay = ModelFileManager.getNliDisplayName(ctx)
        if (nliDisplay != null) {
            _nliStatusText.value = "Cross-Encoder NLI Ativo: $nliDisplay"
            _nliDownloadState.value = resolveInitialNliDownloadState()
        } else {
            _nliStatusText.value = NLI_FALLBACK_STATUS
            if (_nliDownloadState.value is ModelDownloadState.Ready) _nliDownloadState.value = ModelDownloadState.Idle
        }
    }

    fun startDiscursiveChallenge() {
        val next = challenges[challengeCursor % challenges.size]
        challengeCursor += 1
        _activeChallenge.value = next
        appendMessage(
            ChatMessage(
                id = UUID.randomUUID().toString(),
                isFromUser = false,
                text = "🎯 Desafio Discursivo (${next.title}):\n${next.prompt}\n\n" +
                    "Responda abaixo para correção automática Orbis-4 (nota 0–10 + feedback formativo)!",
                biblicalReferences = listOf(next.biblicalReference)
            )
        )
    }

    suspend fun sendUserMessageAsync(text: String) {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return
        appendMessage(ChatMessage(id = UUID.randomUUID().toString(), isFromUser = true, text = trimmed))

        _isTyping.value = true
        try {
            val challenge = _activeChallenge.value
            val mentorReply = if (challenge != null) {
                val result = withContext(Dispatchers.Default) {
                    aiEngine.evaluateByRubricId(challenge.rubricId, challenge.prompt, trimmed, challenge.biblicalReference)
                }
                _activeChallenge.value = null
                buildChallengeEvaluationMessage(challenge, result)
            } else {
                val rag = withContext(Dispatchers.Default) { aiEngine.generateTutorReply(trimmed) }
                ChatMessage(UUID.randomUUID().toString(), false, rag.conciseAnswer, biblicalReferences = rag.biblicalReferences)
            }
            appendMessage(mentorReply)
            refreshModelStatus()
        } finally {
            _isTyping.value = false
        }
    }

    fun sendUserMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return
        appendMessage(ChatMessage(id = UUID.randomUUID().toString(), isFromUser = true, text = trimmed))
        val rag = BiblicalKnowledgeEngine.query(trimmed)
        appendMessage(ChatMessage(UUID.randomUUID().toString(), false, rag.conciseAnswer, biblicalReferences = rag.biblicalReferences))
    }

    fun selectLiteRtModel(spec: LiteRtModelSpec) {
        _selectedLiteRtModel.value = spec
        val ctx = context ?: return
        if (ModelFileManager.isSpecInstalled(ctx, spec)) {
            ModelFileManager.savePreferredLlmFileName(ctx, spec.fileName)
            refreshModelStatus()
        }
    }

    fun updateHfAccessToken(token: String) {
        val trimmed = token.trim()
        _hfAccessToken.value = trimmed
        context?.let { ModelFileManager.saveHfAccessToken(it, trimmed) }
    }

    suspend fun importModelFromUri(uri: Uri): Boolean {
        val ctx = context ?: return false
        val targetName = resolveImportTargetFileName(queryDisplayName(ctx, uri))
        val isNliAsset = targetName == ModelFileManager.NLI_MODEL_FILE_NAME ||
            targetName == ModelFileManager.NLI_TOKENIZER_FILE_NAME ||
            targetName == ModelFileManager.NLI_CONFIG_FILE_NAME

        val copied = withContext(Dispatchers.IO) { ModelFileManager.copyFromUri(ctx, uri, targetName) }
        if (copied && !isNliAsset) {
            ModelFileManager.savePreferredLlmFileName(ctx, targetName)
            LiteRtModelSpec.fromFileName(targetName)?.let { _selectedLiteRtModel.value = it }
        }
        refreshModelStatus()
        if (copied) {
            appendMessage(
                ChatMessage(
                    id = UUID.randomUUID().toString(),
                    isFromUser = false,
                    text = "✅ Arquivo neural `$targetName` importado para o armazenamento interno do Verbum!",
                    biblicalReferences = listOf("Orbis-4 Local AI")
                )
            )
        } else {
            val err = ModelDownloadState.Error("Não foi possível copiar o arquivo selecionado.")
            if (isNliAsset) _nliDownloadState.value = err else _downloadState.value = err
        }
        return copied
    }

    suspend fun downloadSelectedLiteRtModel() {
        val ctx = context ?: return
        val spec = _selectedLiteRtModel.value
        val token = _hfAccessToken.value.trim().ifBlank { ModelFileManager.getHfAccessToken(ctx).trim() }
        if (spec.requiresHfToken && token.isBlank()) {
            _downloadState.value = ModelDownloadState.Error(
                "Informe seu Hugging Face Token abaixo para baixar ${spec.displayName}, ou importe o .litertlm via botão Importar / adb push."
            )
            return
        }
        val result = ModelFileManager.downloadModelToInternalStorage(
            context = ctx,
            url = spec.downloadUrl,
            targetFileName = spec.fileName,
            authToken = token.ifBlank { null }
        ) { state ->
            _downloadState.value = state
            if (state is ModelDownloadState.Downloading) {
                _modelStatusText.value = "Baixando ${spec.displayName}... ${state.progressPercent}%"
            }
        }
        _downloadState.value = result
        if (result is ModelDownloadState.Ready) {
            ModelFileManager.savePreferredLlmFileName(ctx, spec.fileName)
        }
        refreshModelStatus()
        if (result is ModelDownloadState.Ready) {
            appendMessage(
                ChatMessage(
                    id = UUID.randomUUID().toString(),
                    isFromUser = false,
                    text = "✅ Realizador LiteRT-LM ${spec.displayName} (${String.format(Locale.US, "%.0f MB", result.sizeMb)}) ativo offline!",
                    biblicalReferences = listOf("LiteRT-LM On-Device")
                )
            )
        }
    }

    suspend fun downloadGemma270mModel() = downloadSelectedLiteRtModel()

    suspend fun downloadNliCrossEncoder() {
        val ctx = context ?: return
        val result = ModelFileManager.downloadNliCrossEncoderBundle(ctx) { state ->
            _nliDownloadState.value = state
            if (state is ModelDownloadState.Downloading) _nliStatusText.value = "Baixando ${state.fileName}... ${state.progressPercent}%"
        }
        _nliDownloadState.value = result
        refreshModelStatus()
    }

    private fun buildChallengeEvaluationMessage(challenge: DiscursiveChallengeItem, result: EvaluationResult): ChatMessage {
        val scoreStr = String.format(Locale.US, "%.1f", result.score)
        val header = if (result.isPassed) "🏆 Excelente resposta!" else "📖 Continue praticando!"
        val sb = StringBuilder("$header Nota: $scoreStr / 10.0\nMotor: ${result.engineUsed}\n\n${result.formativeFeedback}")
        if (result.matchedConcepts.isNotEmpty()) sb.append("\n\n✅ Acertos: ${result.matchedConcepts.joinToString(", ") { it.label }}")
        if (result.missingConcepts.isNotEmpty()) sb.append("\n💡 Faltou abordar: ${result.missingConcepts.joinToString(", ") { it.label }}")
        if (result.detectedNegations.isNotEmpty()) sb.append("\n⚠️ Equívocos/Negações: ${result.detectedNegations.joinToString(", ")}")
        return ChatMessage(UUID.randomUUID().toString(), false, sb.toString(), biblicalReferences = listOf(challenge.biblicalReference))
    }

    private fun queryDisplayName(ctx: Context, uri: Uri): String? = runCatching {
        ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && c.moveToFirst()) c.getString(idx) else null
        }
    }.getOrNull()?.trim()

    private fun resolveImportTargetFileName(queried: String?): String {
        if (queried.isNullOrBlank()) return ModelFileManager.DEFAULT_MODEL_NAME
        val baseName = queried.substringAfterLast('/').trim()
        val lower = baseName.lowercase(Locale.US)
        return when {
            lower.endsWith(".onnx") -> ModelFileManager.NLI_MODEL_FILE_NAME
            lower.endsWith(".json") && lower.contains("tokenizer") -> ModelFileManager.NLI_TOKENIZER_FILE_NAME
            lower.endsWith(".json") && lower.contains("config") -> ModelFileManager.NLI_CONFIG_FILE_NAME
            lower.endsWith(".json") -> ModelFileManager.NLI_TOKENIZER_FILE_NAME
            lower.endsWith(".litertlm") -> baseName.ifBlank { ModelFileManager.DEFAULT_MODEL_NAME }
            else -> ModelFileManager.DEFAULT_MODEL_NAME
        }
    }

    private fun resolveInitialSelectedModel(): LiteRtModelSpec {
        val preferred = context?.let(ModelFileManager::getPreferredLlmFileName)
            ?.let(LiteRtModelSpec::fromFileName)
        if (preferred != null) return preferred
        val tier = NeuroSymbolicMemoryManager.detectMemoryProfile(context).tier
        return LiteRtModelSpec.recommendedForTier(tier)
    }

    private fun appendMessage(msg: ChatMessage) = _messages.update { it + msg }

    private fun resolveInitialStatusText(): String =
        if (context != null && ModelFileManager.isModelAvailable(context)) NEURAL_ACTIVE_STATUS else FALLBACK_STATUS

    private fun resolveInitialDownloadState(): ModelDownloadState =
        context?.let(ModelFileManager::getCurrentModelState) ?: ModelDownloadState.Idle

    private fun resolveInitialNliStatusText(): String {
        val display = context?.let(ModelFileManager::getNliDisplayName)
        return if (display != null) "Cross-Encoder NLI Ativo: $display" else NLI_FALLBACK_STATUS
    }

    private fun resolveInitialNliDownloadState(): ModelDownloadState {
        val bundle = context?.let(ModelFileManager::getNliBundlePaths) ?: return ModelDownloadState.Idle
        val file = File(bundle.modelPath)
        return ModelDownloadState.Ready(bundle.modelPath, file.name, file.length() / (1024f * 1024f))
    }
}
