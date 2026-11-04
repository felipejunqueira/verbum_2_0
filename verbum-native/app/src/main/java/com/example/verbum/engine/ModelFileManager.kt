package com.example.verbum.engine

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/**
 * Gerenciador de Armazenamento e Verificação de Modelos Neurais On-Device (Google AI Edge / MediaPipe).
 *
 * Arquitetura de Compliance com a Google Play Store:
 * A Google Play impõe um limite estrito de 150 MB no download inicial de APK/AAB. Modelos LLM quantizados
 * para silício mobile (como Gemma 3 270M int4 com ~200MB ou Gemma 2B int4 com ~1.5GB) NÃO podem ser
 * empacotados como assets fixos dentro do APK.
 *
 * Esta classe localiza arquivos de modelos disponibilizados no armazenamento local da aplicação (`filesDir`
 * ou armazenamento externo privado) e fornece utilitários para importação via [Uri] (Storage Access Framework,
 * download em background ou transferência manual pelo usuário).
 */
object ModelFileManager {

    /**
     * Nomes canônicos e suportados de arquivos de pesos neurais quantizados.
     * Prioriza o modelo ultraleve Gemma 3 270M, seguido pelas quantizações de Gemma 2B.
     */
    val SUPPORTED_MODEL_NAMES: List<String> = listOf(
        "gemma-3-270m-it-int4.task",
        "gemma-2b-it-cpu-int4.bin",
        "gemma-2b-it-gpu-int4.bin",
        "gemma.task",
        "model.task"
    )

    /**
     * Nome de arquivo padrão utilizado para o modelo recomendado Gemma 3 270M IT int4.
     */
    const val DEFAULT_MODEL_NAME: String = "gemma-3-270m-it-int4.task"

    /**
     * Verifica se existe um arquivo de modelo quantizado válido no armazenamento do aparelho.
     */
    @JvmStatic
    fun isModelAvailable(context: Context): Boolean {
        return getModelPath(context) != null
    }

    /**
     * Localiza o caminho absoluto no sistema de arquivos do primeiro modelo válido encontrado.
     * Retorna `null` caso nenhum modelo compatível esteja presente.
     */
    @JvmStatic
    fun getModelPath(context: Context): String? {
        val candidateDirs = getSearchDirectories(context)
        return findModelInDirectories(candidateDirs, SUPPORTED_MODEL_NAMES)
    }

    /**
     * Resolve os diretórios monitorados no armazenamento interno e externo da aplicação.
     */
    internal fun getSearchDirectories(context: Context): List<File> {
        val dirs = mutableListOf<File>()
        try {
            context.filesDir?.let { dirs.add(it) }
            context.filesDir?.let { dirs.add(File(it, "models")) }
        } catch (_: Throwable) {}

        try {
            context.getExternalFilesDir(null)?.let { dirs.add(it) }
            context.getExternalFilesDir("models")?.let { dirs.add(it) }
        } catch (_: Throwable) {}

        return dirs
    }

    /**
     * Busca sequencialmente pelos modelos suportados na lista de diretórios fornecida.
     */
    internal fun findModelInDirectories(
        directories: List<File>,
        modelNames: List<String> = SUPPORTED_MODEL_NAMES
    ): String? {
        for (dir in directories) {
            if (!dir.exists() || !dir.isDirectory) continue
            for (name in modelNames) {
                val candidate = File(dir, name)
                if (candidate.exists() && candidate.isFile && candidate.length() > 0) {
                    return candidate.absolutePath
                }
            }
        }
        return null
    }

    /**
     * Copia de forma atômica e segura um arquivo de modelo a partir de uma [Uri] para o `context.filesDir`.
     *
     * @param context Contexto Android.
     * @param uri URI de origem (SAF, Downloads, ContentProvider).
     * @param targetFileName Nome final do arquivo salvo (padrão: [DEFAULT_MODEL_NAME]).
     * @return `true` se a cópia for concluída com sucesso e o arquivo não estiver vazio; `false` em caso de erro.
     */
    @JvmStatic
    fun copyFromUri(
        context: Context,
        uri: Uri,
        targetFileName: String = DEFAULT_MODEL_NAME
    ): Boolean {
        return try {
            val targetDir = context.filesDir ?: return false
            if (!targetDir.exists()) {
                targetDir.mkdirs()
            }

            val targetFile = File(targetDir, targetFileName)
            val tempFile = File(targetDir, "$targetFileName.transfer.tmp")

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return false

            if (tempFile.exists() && tempFile.length() > 0) {
                if (targetFile.exists()) {
                    targetFile.delete()
                }
                val renamed = tempFile.renameTo(targetFile)
                if (!renamed) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }
                targetFile.exists() && targetFile.length() > 0
            } else {
                tempFile.delete()
                false
            }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
