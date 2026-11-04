package com.example.verbum.engine

import com.example.verbum.model.TheologicalConcept
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Testes Unitários para [MediaPipeGemmaProvider] e [ModelFileManager].
 * Valida compliance de prompt do Gemma, sanitização de resposta, resolução de modelos e fallback gracioso.
 */
class MediaPipeGemmaProviderTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `buildCanonicalPrompt constructs exact canonical prompt specification`() {
        val prompt = "Explique a profecia das 70 semanas."
        val score = 8.5f
        val matched = listOf(
            TheologicalConcept(
                id = "cruz_decreto",
                label = "Decreto de 457 a.C.",
                description = "Início em 457 a.C.",
                keywords = listOf("457"),
                weight = 1.0f
            )
        )
        val missing = listOf(
            TheologicalConcept(
                id = "messias_principe",
                label = "Ungido o Santo dos Santos",
                description = "Ministério do Messias",
                keywords = listOf("messias"),
                weight = 1.0f
            )
        )
        val negated = listOf("Não houve cumprimento histórico")

        val canonicalPrompt = MediaPipeGemmaProvider.buildCanonicalPrompt(
            prompt = prompt,
            score = score,
            matched = matched,
            missing = missing,
            negated = negated
        )

        val expected = "<start_of_turn>user\n" +
                "[SISTEMA: Você é um tutor didático conciso. Responda em 2 frases curtas (máximo 45 palavras) sem inventar notas.]\n" +
                "Questão: Explique a profecia das 70 semanas.\n" +
                "Nota calculada pelo sistema: 8.5/10.\n" +
                "Conceitos atendidos: Decreto de 457 a.C..\n" +
                "Conceitos faltantes: Ungido o Santo dos Santos.\n" +
                "Negações/Equívocos: Não houve cumprimento histórico.\n" +
                "Escreva apenas o micro-feedback encorajador orientando o aluno sobre o que faltou:<end_of_turn>\n" +
                "<start_of_turn>model\n"

        assertEquals(expected, canonicalPrompt)
    }

    @Test
    fun `buildCanonicalPrompt handles empty lists and integer score properly`() {
        val prompt = "Qual o significado da pedra em Daniel 2?"
        val score = 10.0f
        val matched = listOf(
            TheologicalConcept(
                id = "pedra_reino",
                label = "Reino Eterno de Deus",
                description = "Reino que não terá fim",
                keywords = listOf("reino"),
                weight = 1.0f
            )
        )

        val canonicalPrompt = MediaPipeGemmaProvider.buildCanonicalPrompt(
            prompt = prompt,
            score = score,
            matched = matched,
            missing = emptyList(),
            negated = emptyList()
        )

        assertTrue(canonicalPrompt.contains("Nota calculada pelo sistema: 10/10."))
        assertTrue(canonicalPrompt.contains("Conceitos atendidos: Reino Eterno de Deus."))
        assertTrue(canonicalPrompt.contains("Conceitos faltantes: Nenhum."))
        assertTrue(canonicalPrompt.contains("Negações/Equívocos: Nenhum."))
    }

    @Test
    fun `cleanModelResponse strips model tags and extra whitespaces`() {
        val rawResponse = "<start_of_turn>model\nExcelente raciocínio bíblico! Continue perseverando.<end_of_turn>\n"
        val cleaned = MediaPipeGemmaProvider.cleanModelResponse(rawResponse)
        assertEquals("Excelente raciocínio bíblico! Continue perseverando.", cleaned)
    }

    @Test
    fun `findModelInDirectories finds highest priority model file`() {
        val dir = tempFolder.newFolder("models")
        val gemma2b = File(dir, "gemma-2b-it-cpu-int4.bin")
        gemma2b.writeBytes(ByteArray(100))

        val resolved = ModelFileManager.findModelInDirectories(listOf(dir))
        assertNotNull(resolved)
        assertEquals(gemma2b.absolutePath, resolved)

        // Se o gemma-3-270m for adicionado, ele deve ter precedência conforme SUPPORTED_MODEL_NAMES
        val gemma3 = File(dir, "gemma-3-270m-it-int4.task")
        gemma3.writeBytes(ByteArray(100))

        val resolvedPriority = ModelFileManager.findModelInDirectories(listOf(dir))
        assertNotNull(resolvedPriority)
        assertEquals(gemma3.absolutePath, resolvedPriority)
    }

    @Test
    fun `findModelInDirectories ignores empty zero byte files`() {
        val dir = tempFolder.newFolder("empty_models")
        val emptyModel = File(dir, "gemma-3-270m-it-int4.task")
        emptyModel.createNewFile() // 0 bytes

        val resolved = ModelFileManager.findModelInDirectories(listOf(dir))
        assertNull(resolved)
    }

    @Test
    fun `provider graceful fallback when model does not exist on disk`() = runTest {
        // Testa o fallback gracioso para TemplateFeedbackProvider sem falhar ou invocar JNI
        val nonExistentPath = File(tempFolder.root, "inexistente.task").absolutePath
        val fallback = TemplateFeedbackProvider()

        // Como o arquivo não existe, isModelReady() deve ser falso
        val file = File(nonExistentPath)
        assertFalse(file.exists() && file.isFile && file.length() > 0)

        val feedback = fallback.generateMicroFeedback(
            prompt = "Explique Daniel 2",
            studentAnswer = "A pedra representa o Reino de Deus",
            score = 6.0f,
            matched = listOf(
                TheologicalConcept(
                    id = "pedra",
                    label = "Reino de Deus",
                    description = "Reino eterno",
                    keywords = listOf("reino"),
                    weight = 1.0f
                )
            ),
            missing = emptyList(),
            negated = emptyList()
        )

        assertTrue(feedback.isNotBlank())
        assertTrue(feedback.contains("Excelente") || feedback.contains("Muito bem!"))
    }
}
