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
 * Gerenciador de Armazenamento, Descoberta e Download de Modelos Neurais On-Device (Google AI Edge / LiteRT).
 */
object ModelFileManager {

    private const val MIN_WILDCARD_MODEL_BYTES = 1024L * 1024L
    private const val IO_BUFFER_SIZE = 64 * 1024
    private const val MAX_REDIRECTS = 5
    private val SUPPORTED_EXTENSIONS = setOf("task", "litertlm", "bin")

    val SUPPORTED_MODEL_NAMES: List<String> = listOf(
        "gemma3-1b-it-int4.task",
        "gemma3-270m-it-q8.task",
        "gemma-3-270m-it-int4.task",
        "gemma3-270m-it-int4.task",
        "gemma3-270m-it-q4_0-web.task",
        "gemma-3-270m-it.litertlm",
        "gemma-2b-it-cpu-int4.bin",
        "gemma-2b-it-gpu-int4.bin",
        "gemma.task",
        "model.task"
    )

    const val DEFAULT_MODEL_NAME: String = "gemma3-270m-it-q8.task"

    @JvmStatic
    fun isModelAvailable(context: Context): Boolean = getModelPath(context) != null

    @JvmStatic
    fun getModelPath(context: Context): String? =
        findModelInDirectories(getSearchDirectories(context), SUPPORTED_MODEL_NAMES)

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
        modelNames: List<String> = SUPPORTED_MODEL_NAMES
    ): String? {
        for (dir in directories) {
            if (!dir.exists() || !dir.isDirectory) continue
            for (name in modelNames) {
                val candidate = File(dir, name)
                if (candidate.exists() && candidate.isFile && candidate.canRead() && candidate.length() > 0) {
                    return candidate.absolutePath
                }
            }
        }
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
        onProgress: (ModelDownloadState) -> Unit = {}
    ): ModelDownloadState = withContext(Dispatchers.IO) {
        val modelsDir = File(context.filesDir, "models").apply { if (!exists()) mkdirs() }
        val targetFile = File(modelsDir, targetFileName)
        val tempFile = File(modelsDir, "$targetFileName.download.tmp")
        var connection: HttpURLConnection? = null

        try {
            onProgress(ModelDownloadState.Downloading(0, targetFileName))
            connection = openFollowingRedirects(url)
            val status = connection.responseCode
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

    private fun openFollowingRedirects(initialUrl: String): HttpURLConnection {
        var currentUrl = initialUrl
        repeat(MAX_REDIRECTS) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = false
                requestMethod = "GET"
            }
            if (conn.responseCode in listOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) throw IllegalStateException("Redirecionamento HTTP sem destino.")
                currentUrl = URL(URL(currentUrl), location).toString()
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
