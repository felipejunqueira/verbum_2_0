package com.example.verbum.engine

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.coroutines.coroutineContext

/**
 * Estado observável do ciclo de disponibilidade e download do modelo neural on-device.
 */
sealed interface ModelDownloadState {
    data object Idle : ModelDownloadState
    data class Downloading(val progressPercent: Int, val fileName: String) : ModelDownloadState
    data class Ready(val path: String, val fileName: String, val sizeMb: Float) : ModelDownloadState
    data class Error(val message: String) : ModelDownloadState
}

/**
 * Catálogo oficial 2026 de modelos `.litertlm` ungated na `litert-community` (HuggingFace)
 * entregue por faixa de memória RAM do dispositivo Android.
 */
enum class LiteRtModelSpec(
    val id: String,
    val displayName: String,
    val fileName: String,
    val downloadUrl: String,
    val sizeBytes: Long,
    val sizeLabel: String,
    val recommendedTier: HardwareTier,
    val subtitle: String,
    val requiresHfToken: Boolean = false
) {
    LFM25_350M_INT4(
        id = "lfm25_350m_int4",
        displayName = "LFM2.5-350M (INT4)",
        fileName = "LFM2.5-350M_int4.litertlm",
        downloadUrl = "https://huggingface.co/litert-community/LFM2.5-350M/resolve/main/LFM2.5-350M_int4.litertlm",
        sizeBytes = 247_808_000L,
        sizeLabel = "236 MB",
        recommendedTier = HardwareTier.TIER_1_ENTRY,
        subtitle = "Tier 1 (≤ 4 GB RAM) · Padrão leve (~543 MB total c/ NLI)"
    ),
    LFM25_350M_INT8(
        id = "lfm25_350m_int8",
        displayName = "LFM2.5-350M (INT8)",
        fileName = "LFM2.5-350M_int8.litertlm",
        downloadUrl = "https://huggingface.co/litert-community/LFM2.5-350M/resolve/main/LFM2.5-350M_int8.litertlm",
        sizeBytes = 403_472_384L,
        sizeLabel = "385 MB",
        recommendedTier = HardwareTier.TIER_1_ENTRY,
        subtitle = "Tier 1 Avançado · Maior fidelidade (~700 MB total c/ NLI)"
    ),
    QWEN35_08B_INT8(
        id = "qwen35_08b_int8",
        displayName = "Qwen3.5-0.8B (INT8)",
        fileName = "Qwen3.5-0.8B_int8.litertlm",
        downloadUrl = "https://huggingface.co/litert-community/Qwen3.5-0.8B/resolve/main/Qwen3.5-0.8B_int8.litertlm",
        sizeBytes = 964_657_152L,
        sizeLabel = "920 MB",
        recommendedTier = HardwareTier.TIER_2_MID,
        subtitle = "Tier 2 (6 GB RAM) · Híbrido Gated DeltaNet (~1,26 GB total)"
    ),
    LFM3_17B_MIXED_INT4(
        id = "lfm3_17b_mixed_int4",
        displayName = "LFM3-1.7B (Mixed INT4)",
        fileName = "LFM3-1.7B_mixed_int4_ekv2048.litertlm",
        downloadUrl = "https://huggingface.co/litert-community/LFM3-1.7B-LiteRT/resolve/main/LFM3-1.7B_mixed_int4_ekv2048.litertlm",
        sizeBytes = 1_441_620_928L,
        sizeLabel = "1.37 GB",
        recommendedTier = HardwareTier.TIER_3_HIGH,
        subtitle = "Tier 3 (8+ GB RAM) · Tri-híbrido Liquid AI (~1,74 GB total)"
    ),
    GEMMA3_270M_Q8(
        id = "gemma3_270m_q8",
        displayName = "Gemma 3 270M (Q8)",
        fileName = "gemma3-270m-it-q8.litertlm",
        downloadUrl = "https://huggingface.co/litert-community/gemma-3-270m-it/resolve/main/gemma3-270m-it-q8.litertlm",
        sizeBytes = 304_005_120L,
        sizeLabel = "304 MB",
        recommendedTier = HardwareTier.TIER_1_ENTRY,
        subtitle = "Tier 1 · Transformer puro (reutiliza Engine) · Gated HF/ADB",
        requiresHfToken = true
    ),
    GEMMA3_1B_INT4(
        id = "gemma3_1b_int4",
        displayName = "Gemma 3 1B (INT4)",
        fileName = "Gemma3-1B-IT_multi-prefill-seq_q4_ekv4096.litertlm",
        downloadUrl = "https://huggingface.co/litert-community/Gemma3-1B-IT/resolve/main/Gemma3-1B-IT_multi-prefill-seq_q4_ekv4096.litertlm",
        sizeBytes = 584_417_280L,
        sizeLabel = "584 MB",
        recommendedTier = HardwareTier.TIER_2_MID,
        subtitle = "Tier 2 · Transformer puro (reutiliza Engine) · Gated HF/ADB",
        requiresHfToken = true
    );

    companion object {
        fun recommendedForTier(tier: HardwareTier): LiteRtModelSpec = when (tier) {
            HardwareTier.TIER_1_ENTRY -> LFM25_350M_INT4
            HardwareTier.TIER_2_MID -> QWEN35_08B_INT8
            HardwareTier.TIER_3_HIGH -> LFM3_17B_MIXED_INT4
        }

        fun fromFileName(fileName: String): LiteRtModelSpec? =
            entries.firstOrNull { it.fileName.equals(fileName, ignoreCase = true) }
    }
}

/**
 * Gerenciador de Armazenamento, Descoberta e Download de Modelos Neurais On-Device (Google AI Edge / LiteRT).
 */
object ModelFileManager {

    private const val MIN_WILDCARD_MODEL_BYTES = 1024L * 1024L
    private const val IO_BUFFER_SIZE = 64 * 1024
    private const val MAX_REDIRECTS = 5
    private const val AI_PREFS_NAME = "verbum_ai_prefs"
    private const val KEY_PREFERRED_LLM_FILE = "preferred_llm_file_name"
    private const val KEY_HF_ACCESS_TOKEN = "hf_access_token"
    private val SUPPORTED_EXTENSIONS = setOf("litertlm")

    /**
     * Prioriza modelos `.litertlm` escalonados por Tier de RAM (LFM2.5 -> Qwen3.5 -> LFM3 -> Gemma 3).
     */
    val SUPPORTED_MODEL_NAMES: List<String> = listOf(
        "LFM2.5-350M_int4.litertlm",
        "LFM2.5-350M_int8.litertlm",
        "Qwen3.5-0.8B_int8.litertlm",
        "LFM3-1.7B_mixed_int4_ekv2048.litertlm",
        "gemma3-270m-it-q8.litertlm",
        "gemma-3-270m-it.litertlm",
        "Gemma3-1B-IT_multi-prefill-seq_q4_ekv4096.litertlm",
        "gemma3-1b-it-int4.litertlm",
        "model.litertlm"
    )

    @JvmField
    val DEFAULT_MODEL_NAME: String = LiteRtModelSpec.LFM25_350M_INT4.fileName

    // Cross-Encoder NLI (ONNX Runtime Mobile — MiniLMv2-L6 FP16 204 MB e mDeBERTa-v3 Selective INT8 384 MB / FP16 533 MB)
    const val NLI_MODEL_FILE_NAME: String = "nli_minilm_fp16.onnx"
    const val NLI_TOKENIZER_FILE_NAME: String = "nli_tokenizer.json"
    const val NLI_CONFIG_FILE_NAME: String = "nli_config.json"

    const val NLI_MDEBERTA_SELECTIVE_INT8_FILE_NAME: String = "nli_mdeberta_selective_int8.onnx"
    const val NLI_MDEBERTA_FP16_FILE_NAME: String = "nli_mdeberta_fp16.onnx"
    const val NLI_MDEBERTA_TOKENIZER_FILE_NAME: String = "mdeberta_tokenizer.json"
    const val NLI_MDEBERTA_CONFIG_FILE_NAME: String = "mdeberta_config.json"

    // Bi-Encoder Dense Embeddings INT8 (ONNX Runtime Mobile — multilingual-e5-small INT8)
    const val EMB_MODEL_FILE_NAME: String = "emb_e5_small_int8.onnx"
    const val EMB_TOKENIZER_FILE_NAME: String = "emb_e5_tokenizer.json"
    const val EMB_CONFIG_FILE_NAME: String = "emb_e5_config.json"
    const val PASSAGE_VECTORS_ASSET_NAME: String = "vetores_passagens_int8.bin"

    val SUPPORTED_EMBEDDING_MODEL_NAMES: List<String> = listOf(
        EMB_MODEL_FILE_NAME,
        "multilingual_e5_small_int8.onnx",
        "e5_small_int8.onnx"
    )

    const val NLI_MINILM_MODEL_URL: String =
        "https://huggingface.co/onnx-community/multilingual-MiniLMv2-L6-mnli-xnli-ONNX/resolve/main/onnx/model_fp16.onnx"
    const val NLI_MINILM_TOKENIZER_URL: String =
        "https://huggingface.co/onnx-community/multilingual-MiniLMv2-L6-mnli-xnli-ONNX/resolve/main/tokenizer.json"
    const val NLI_MINILM_CONFIG_URL: String =
        "https://huggingface.co/onnx-community/multilingual-MiniLMv2-L6-mnli-xnli-ONNX/resolve/main/config.json"

    enum class NliModelSpec(
        val id: String,
        val displayName: String,
        val fileName: String,
        val architecture: String,
        val sizeLabel: String,
        val recommendedEntailmentThreshold: Float
    ) {
        MINILM_V2_FP16(
            id = "minilm_v2_fp16",
            displayName = "MiniLMv2-L6 (FP16)",
            fileName = NLI_MODEL_FILE_NAME,
            architecture = NliModelProfile.ARCH_MINILM,
            sizeLabel = "204 MB",
            recommendedEntailmentThreshold = NliModelProfile.DEFAULT_MINILM_ENTAILMENT_THRESHOLD
        ),
        MDEBERTA_V3_SELECTIVE_INT8(
            id = "mdeberta_v3_selective_int8",
            displayName = "mDeBERTa-v3 (Selective INT8)",
            fileName = NLI_MDEBERTA_SELECTIVE_INT8_FILE_NAME,
            architecture = NliModelProfile.ARCH_MDEBERTA,
            sizeLabel = "384 MB",
            recommendedEntailmentThreshold = NliModelProfile.DEFAULT_MDEBERTA_INT8_ENTAILMENT_THRESHOLD
        ),
        MDEBERTA_V3_FP16(
            id = "mdeberta_v3_fp16",
            displayName = "mDeBERTa-v3 (Clean FP16)",
            fileName = NLI_MDEBERTA_FP16_FILE_NAME,
            architecture = NliModelProfile.ARCH_MDEBERTA,
            sizeLabel = "533 MB",
            recommendedEntailmentThreshold = NliModelProfile.DEFAULT_MDEBERTA_FP16_ENTAILMENT_THRESHOLD
        );

        companion object {
            fun fromFileName(fileName: String): NliModelSpec? =
                entries.firstOrNull { it.fileName.equals(fileName, ignoreCase = true) }
        }
    }

    val SUPPORTED_NLI_MODEL_NAMES: List<String> = listOf(
        NLI_MDEBERTA_SELECTIVE_INT8_FILE_NAME,
        "model_selective_matmul_int8.onnx",
        NLI_MDEBERTA_FP16_FILE_NAME,
        "model_fp16_clean.onnx",
        "mdeberta_nli_int8.onnx",
        NLI_MODEL_FILE_NAME,
        "model_fp16.onnx",
        "nli_minilm_int8.onnx",
        "model_int8.onnx",
        "model_quantized.onnx"
    )

    data class NliBundlePaths(
        val modelPath: String,
        val tokenizerPath: String,
        val configPath: String?
    )

    data class EmbeddingBundlePaths(
        val modelPath: String,
        val tokenizerPath: String,
        val configPath: String?
    )

    @JvmStatic
    fun getEmbeddingBundlePaths(context: Context): EmbeddingBundlePaths? {
        val dirs = getSearchDirectories(context)
        val modelPath = findModelInDirectories(dirs, SUPPORTED_EMBEDDING_MODEL_NAMES, allowWildcard = false)
            ?: findEmbeddingWildcard(dirs)
            ?: return null
        val modelDir = File(modelPath).parentFile
        val tokenizerNames = listOf(EMB_TOKENIZER_FILE_NAME, "e5_tokenizer.json", "tokenizer.json")
        val tokenizerCandidates = tokenizerNames.mapNotNull { name -> modelDir?.let { File(it, name) } } +
            dirs.flatMap { dir -> tokenizerNames.map { name -> File(dir, name) } }
        val tokenizerFile = tokenizerCandidates.firstOrNull { it.exists() && it.isFile && it.length() > 1024L }
            ?: return null

        val configNames = listOf(EMB_CONFIG_FILE_NAME, "e5_config.json", "config.json")
        val configCandidates = configNames.mapNotNull { name -> modelDir?.let { File(it, name) } } +
            dirs.flatMap { dir -> configNames.map { name -> File(dir, name) } }
        val configPath = configCandidates.firstOrNull { it.exists() && it.isFile && it.length() > 16L }?.absolutePath

        return EmbeddingBundlePaths(
            modelPath = modelPath,
            tokenizerPath = tokenizerFile.absolutePath,
            configPath = configPath
        )
    }

    @JvmStatic
    fun isEmbeddingModelAvailable(context: Context): Boolean = getEmbeddingBundlePaths(context) != null

    @JvmStatic
    fun getEmbeddingDisplayName(context: Context): String? {
        val bundle = getEmbeddingBundlePaths(context) ?: return null
        val file = File(bundle.modelPath)
        val sizeMb = file.length() / (1024f * 1024f)
        return String.format(Locale.US, "%s (%.0f MB)", file.name, sizeMb)
    }

    @JvmStatic
    fun getNliBundlePaths(context: Context): NliBundlePaths? {
        val dirs = getSearchDirectories(context)
        val modelPath = findModelInDirectories(dirs, SUPPORTED_NLI_MODEL_NAMES, allowWildcard = false)
            ?: findOnnxWildcard(dirs)
            ?: return null
        val modelFile = File(modelPath)
        val modelDir = modelFile.parentFile
        val isMdebertaModel = modelFile.name.lowercase(Locale.US).let {
            it.contains("deberta") || it.contains("selective_matmul") || it.contains("fp16_clean")
        }

        val tokenizerNames = if (isMdebertaModel) {
            listOf(NLI_MDEBERTA_TOKENIZER_FILE_NAME, NLI_TOKENIZER_FILE_NAME, "tokenizer.json")
        } else {
            listOf(NLI_TOKENIZER_FILE_NAME, "tokenizer.json")
        }
        val tokenizerCandidates = tokenizerNames.mapNotNull { name -> modelDir?.let { File(it, name) } } +
            dirs.flatMap { dir -> tokenizerNames.map { name -> File(dir, name) } }

        val tokenizerFile = tokenizerCandidates.firstOrNull { it.exists() && it.isFile && it.length() > 1024L }
            ?: return null

        val configNames = if (isMdebertaModel) {
            listOf(NLI_MDEBERTA_CONFIG_FILE_NAME, NLI_CONFIG_FILE_NAME, "config.json")
        } else {
            listOf(NLI_CONFIG_FILE_NAME, "config.json")
        }
        val configCandidates = configNames.mapNotNull { name -> modelDir?.let { File(it, name) } } +
            dirs.flatMap { dir -> configNames.map { name -> File(dir, name) } }
        val configPath = configCandidates.firstOrNull { it.exists() && it.isFile && it.length() > 16L }?.absolutePath

        return NliBundlePaths(
            modelPath = modelPath,
            tokenizerPath = tokenizerFile.absolutePath,
            configPath = configPath
        )
    }

    @JvmStatic
    fun isNliModelAvailable(context: Context): Boolean = getNliBundlePaths(context) != null

    @JvmStatic
    fun getNliDisplayName(context: Context): String? {
        val bundle = getNliBundlePaths(context) ?: return null
        val file = File(bundle.modelPath)
        val sizeMb = file.length() / (1024f * 1024f)
        return String.format(Locale.US, "%s (%.0f MB)", file.name, sizeMb)
    }

    private fun findOnnxWildcard(directories: List<File>): String? {
        for (dir in directories) {
            if (!dir.exists() || !dir.isDirectory) continue
            val found = runCatching { dir.listFiles() }.getOrNull()
                ?.firstOrNull {
                    val lower = it.name.lowercase(Locale.US)
                    it.isFile && it.canRead() && it.length() > MIN_WILDCARD_MODEL_BYTES &&
                        it.extension.equals("onnx", true) &&
                        !lower.startsWith("emb_") && !lower.contains("e5")
                }
            if (found != null) return found.absolutePath
        }
        return null
    }

    private fun findEmbeddingWildcard(directories: List<File>): String? {
        for (dir in directories) {
            if (!dir.exists() || !dir.isDirectory) continue
            val found = runCatching { dir.listFiles() }.getOrNull()
                ?.firstOrNull {
                    val lower = it.name.lowercase(Locale.US)
                    it.isFile && it.canRead() && it.length() > MIN_WILDCARD_MODEL_BYTES &&
                        it.extension.equals("onnx", true) &&
                        (lower.startsWith("emb_") || lower.contains("e5"))
                }
            if (found != null) return found.absolutePath
        }
        return null
    }

    suspend fun downloadNliCrossEncoderBundle(
        context: Context,
        onProgress: (ModelDownloadState) -> Unit = {}
    ): ModelDownloadState {
        val cfgRes = downloadModelToInternalStorage(
            context = context,
            url = NLI_MINILM_CONFIG_URL,
            targetFileName = NLI_CONFIG_FILE_NAME
        )
        if (cfgRes is ModelDownloadState.Error) {
            onProgress(cfgRes)
            return cfgRes
        }
        val tokRes = downloadModelToInternalStorage(
            context = context,
            url = NLI_MINILM_TOKENIZER_URL,
            targetFileName = NLI_TOKENIZER_FILE_NAME
        ) { state ->
            if (state is ModelDownloadState.Downloading) {
                onProgress(ModelDownloadState.Downloading((state.progressPercent * 0.15f).toInt(), "Tokenizer NLI"))
            }
        }
        if (tokRes is ModelDownloadState.Error) {
            onProgress(tokRes)
            return tokRes
        }
        return downloadModelToInternalStorage(
            context = context,
            url = NLI_MINILM_MODEL_URL,
            targetFileName = NLI_MODEL_FILE_NAME
        ) { state ->
            if (state is ModelDownloadState.Downloading) {
                val overall = 15 + (state.progressPercent * 0.85f).toInt()
                onProgress(ModelDownloadState.Downloading(overall.coerceIn(0, 100), "Cross-Encoder NLI FP16"))
            } else {
                onProgress(state)
            }
        }
    }

    @JvmStatic
    fun savePreferredLlmFileName(context: Context, fileName: String) {
        if (fileName.isBlank()) return
        runCatching {
            context.getSharedPreferences(AI_PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_PREFERRED_LLM_FILE, fileName)
                .apply()
        }
    }

    @JvmStatic
    fun getPreferredLlmFileName(context: Context): String? =
        runCatching {
            context.getSharedPreferences(AI_PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_PREFERRED_LLM_FILE, null)
                ?.takeIf { it.isNotBlank() }
        }.getOrNull()

    @JvmStatic
    fun saveHfAccessToken(context: Context, token: String) {
        runCatching {
            context.getSharedPreferences(AI_PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_HF_ACCESS_TOKEN, token.trim())
                .apply()
        }
    }

    @JvmStatic
    fun getHfAccessToken(context: Context): String =
        runCatching {
            context.getSharedPreferences(AI_PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_HF_ACCESS_TOKEN, "")
                .orEmpty()
        }.getOrDefault("")

    @JvmStatic
    fun isSpecInstalled(context: Context, spec: LiteRtModelSpec): Boolean =
        findModelInDirectories(getSearchDirectories(context), listOf(spec.fileName), allowWildcard = false) != null

    @JvmStatic
    fun isModelAvailable(context: Context): Boolean = getModelPath(context) != null

    @JvmStatic
    fun getModelPath(context: Context): String? {
        val dirs = getSearchDirectories(context)
        val preferred = getPreferredLlmFileName(context)
        if (!preferred.isNullOrBlank()) {
            findModelInDirectories(dirs, listOf(preferred), allowWildcard = false)?.let { return it }
        }
        return findModelInDirectories(dirs, SUPPORTED_MODEL_NAMES)
    }

    @JvmStatic
    fun getLoadedModelDisplayName(context: Context): String? {
        val file = getModelPath(context)?.let(::File) ?: return null
        if (!file.exists() || !file.isFile) return null
        val sizeMb = file.length() / (1024f * 1024f)
        return String.format(Locale.US, "%s (%.0f MB)", file.name, sizeMb)
    }

    @JvmStatic
    fun getCurrentModelState(context: Context): ModelDownloadState {
        val path = getModelPath(context) ?: return ModelDownloadState.Idle
        val file = File(path)
        return ModelDownloadState.Ready(path, file.name, file.length() / (1024f * 1024f))
    }

    internal fun getSearchDirectories(context: Context): List<File> {
        val dirs = mutableListOf<File>()
        runCatching {
            context.filesDir?.let {
                dirs.add(it)
                dirs.add(File(it, "models"))
            }
        }
        runCatching {
            context.getExternalFilesDir(null)?.let { dirs.add(it) }
            context.getExternalFilesDir("models")?.let { dirs.add(it) }
        }
        runCatching { dirs.add(File("/storage/emulated/0/Download")) }
        return dirs
    }

    internal fun findModelInDirectories(
        directories: List<File>,
        modelNames: List<String> = SUPPORTED_MODEL_NAMES,
        allowWildcard: Boolean = true
    ): String? {
        for (name in modelNames) {
            for (dir in directories) {
                if (!dir.exists() || !dir.isDirectory) continue
                val candidate = File(dir, name)
                if (candidate.exists() && candidate.isFile && candidate.canRead() && candidate.length() > 0) {
                    return candidate.absolutePath
                }
            }
        }
        if (!allowWildcard) return null
        for (dir in directories) {
            if (!dir.exists() || !dir.isDirectory) continue
            val files = runCatching { dir.listFiles() }.getOrNull() ?: continue
            val wildcard = files
                .filter {
                    it.isFile && it.canRead() && it.length() > MIN_WILDCARD_MODEL_BYTES &&
                        it.extension.lowercase(Locale.US) in SUPPORTED_EXTENSIONS
                }
                .minByOrNull { it.name.lowercase(Locale.US) }
            if (wildcard != null) return wildcard.absolutePath
        }
        return null
    }

    @JvmStatic
    fun copyFromUri(context: Context, uri: Uri, targetFileName: String = DEFAULT_MODEL_NAME): Boolean {
        return try {
            val targetDir = File(context.filesDir, "models").apply { if (!exists()) mkdirs() }
            val targetFile = File(targetDir, targetFileName)
            val tempFile = File(targetDir, "$targetFileName.transfer.tmp")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output -> input.copyTo(output) }
            } ?: return false
            promoteTempFile(tempFile, targetFile)
        } catch (_: Exception) {
            false
        }
    }

    suspend fun downloadModelToInternalStorage(
        context: Context,
        url: String,
        targetFileName: String = DEFAULT_MODEL_NAME,
        authToken: String? = null,
        onProgress: (ModelDownloadState) -> Unit = {}
    ): ModelDownloadState = withContext(Dispatchers.IO) {
        val modelsDir = File(context.filesDir, "models").apply { if (!exists()) mkdirs() }
        val targetFile = File(modelsDir, targetFileName)
        val tempFile = File(modelsDir, "$targetFileName.download.tmp")
        var connection: HttpURLConnection? = null

        try {
            onProgress(ModelDownloadState.Downloading(0, targetFileName))
            connection = openFollowingRedirects(url, authToken)
            val status = connection.responseCode
            if (status == 401 || status == 403) {
                return@withContext ModelDownloadState.Error(
                    "HTTP $status: modelo restrito (gated). Aceite a licença na Hugging Face e informe seu Token no Perfil, ou importe o .litertlm localmente."
                ).also(onProgress)
            }
            if (status !in 200..299) {
                return@withContext ModelDownloadState.Error("Falha HTTP $status ao baixar $targetFileName").also(onProgress)
            }

            val totalBytes = connection.contentLengthLong
            var downloadedBytes = 0L
            var lastPct = -1
            val buffer = ByteArray(IO_BUFFER_SIZE)

            connection.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    while (true) {
                        if (!coroutineContext.isActive) throw InterruptedException("Download cancelado")
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloadedBytes += read
                        val pct = if (totalBytes > 0) ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100) else 0
                        if (pct != lastPct) {
                            lastPct = pct
                            onProgress(ModelDownloadState.Downloading(pct, targetFileName))
                        }
                    }
                    output.flush()
                }
            }

            if (!promoteTempFile(tempFile, targetFile)) {
                return@withContext ModelDownloadState.Error("Arquivo baixado inválido ou vazio.").also(onProgress)
            }
            val sizeMb = targetFile.length() / (1024f * 1024f)
            ModelDownloadState.Ready(targetFile.absolutePath, targetFile.name, sizeMb).also(onProgress)
        } catch (t: Throwable) {
            tempFile.delete()
            ModelDownloadState.Error(t.message ?: "Erro ao baixar modelo neural.").also(onProgress)
        } finally {
            connection?.disconnect()
        }
    }

    private fun openFollowingRedirects(initialUrl: String, authToken: String? = null): HttpURLConnection {
        var currentUrl = initialUrl
        val trimmedToken = authToken?.trim().orEmpty()
        repeat(MAX_REDIRECTS) {
            val parsedUrl = URL(currentUrl)
            val host = parsedUrl.host.orEmpty().lowercase(Locale.US)
            val conn = (parsedUrl.openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = false
                requestMethod = "GET"
                if (trimmedToken.isNotEmpty() && (host == "huggingface.co" || host.endsWith(".huggingface.co"))) {
                    setRequestProperty("Authorization", "Bearer $trimmedToken")
                }
            }
            if (conn.responseCode in listOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) throw IllegalStateException("Redirecionamento HTTP sem destino.")
                currentUrl = URL(parsedUrl, location).toString()
            } else {
                return conn
            }
        }
        throw IllegalStateException("Muitos redirecionamentos HTTP ao baixar modelo.")
    }

    private fun promoteTempFile(tempFile: File, targetFile: File): Boolean {
        if (!tempFile.exists() || tempFile.length() <= 0L) {
            tempFile.delete()
            return false
        }
        if (targetFile.exists()) targetFile.delete()
        if (!tempFile.renameTo(targetFile)) {
            tempFile.copyTo(targetFile, overwrite = true)
            tempFile.delete()
        }
        return targetFile.exists() && targetFile.length() > 0L
    }
}
