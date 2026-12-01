package com.example.verbum.engine

import com.example.verbum.model.TheologicalConcept
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Testes unitários do provedor moderno Google LiteRT-LM (`.litertlm`: LFM2.5, Qwen3.5, LFM3)
 * e do catálogo Tiered em [ModelFileManager].
 */
class LiteRtLmProviderTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `buildSurfaceUserMessage formats decimal score and rubric sections without hardcoded chat tags`() {
        val matched = listOf(
            TheologicalConcept(
                id = "ouro_babilonia",
                label = "Cabeça de Ouro = Império Babilônico",
                description = "Ouro representa Babilônia",
                keywords = listOf("ouro", "babilonia")
            )
        )
        val missing = listOf(
            TheologicalConcept(
                id = "pedra_reino_deus",
                label = "Pedra Sem Mãos = Reino Eterno de Deus",
                description = "Pedra simboliza Cristo",
                keywords = listOf("pedra", "reino")
            )
        )

        val msg = LiteRtLmProvider.buildSurfaceUserMessage(
            prompt = "Explique a estátua de Daniel 2.",
            score = 8.5f,
            matched = matched,
            missing = missing,
            negated = listOf("Sucessão dos Impérios")
        )

        assertTrue(msg.contains("Nota calculada: 8.5/10."))
        assertTrue(msg.contains("Cabeça de Ouro = Império Babilônico"))
        assertTrue(msg.contains("Pedra Sem Mãos = Reino Eterno de Deus"))
        assertTrue(msg.contains("Sucessão dos Impérios"))
        assertFalse("Não deve conter tags Gemma hardcoded", msg.contains("<start_of_turn>"))
        assertFalse("Não deve conter tags ChatML hardcoded", msg.contains("<|im_start|>"))
    }

    @Test
    fun `buildSurfaceUserMessage formats integer score and empty lists cleanly`() {
        val msg = LiteRtLmProvider.buildSurfaceUserMessage(
            prompt = "Qual é o significado da pedra?",
            score = 10.0f,
            matched = listOf(
                TheologicalConcept(
                    id = "pedra",
                    label = "Reino Eterno",
                    description = "Reino de Deus",
                    keywords = listOf("pedra")
                )
            ),
            missing = emptyList(),
            negated = emptyList()
        )

        assertTrue(msg.contains("Nota calculada: 10/10."))
        assertTrue(msg.contains("Faltou abordar: Nenhum."))
        assertTrue(msg.contains("Contradições/Equívocos: Nenhum."))
    }

    @Test
    fun `cleanModelResponse strips thinking blocks and residual control tokens`() {
        val raw = "<think>Analisando a nota 7.5...</think>\n<|im_start|>assistant\nVocê acertou a cabeça de ouro!<|im_end|>\n"
        val cleaned = LiteRtLmProvider.cleanModelResponse(raw)
        assertEquals("Você acertou a cabeça de ouro!", cleaned)
    }

    @Test
    fun `shouldAttemptGpu enforces CPU-only default on Tier 1 and allows GPU on Tier 2 and 3`() {
        assertFalse(LiteRtLmProvider.shouldAttemptGpu(HardwareTier.TIER_1_ENTRY))
        assertTrue(LiteRtLmProvider.shouldAttemptGpu(HardwareTier.TIER_2_MID))
        assertTrue(LiteRtLmProvider.shouldAttemptGpu(HardwareTier.TIER_3_HIGH))
    }

    @Test
    fun `shouldReuseEngine returns true only for Gemma family and false for hybrid models`() {
        assertTrue(LiteRtLmProvider.shouldReuseEngine("/models/gemma3-270m-it-q8.litertlm"))
        assertTrue(LiteRtLmProvider.shouldReuseEngine("/models/Gemma3-1B-IT_multi-prefill-seq_q4_ekv4096.litertlm"))
        assertFalse(LiteRtLmProvider.shouldReuseEngine("/models/LFM2.5-350M_int4.litertlm"))
        assertFalse(LiteRtLmProvider.shouldReuseEngine("/models/Qwen3.5-0.8B_int8.litertlm"))
        assertFalse(LiteRtLmProvider.shouldReuseEngine("/models/LFM3-1.7B_mixed_int4_ekv2048.litertlm"))
    }

    @Test
    fun `LiteRtModelSpec includes first-class Gemma 3 gated options and recommends 2026 models per tier`() {
        assertEquals(LiteRtModelSpec.LFM25_350M_INT4, LiteRtModelSpec.recommendedForTier(HardwareTier.TIER_1_ENTRY))
        assertEquals(LiteRtModelSpec.QWEN35_08B_INT8, LiteRtModelSpec.recommendedForTier(HardwareTier.TIER_2_MID))
        assertEquals(LiteRtModelSpec.LFM3_17B_MIXED_INT4, LiteRtModelSpec.recommendedForTier(HardwareTier.TIER_3_HIGH))

        assertTrue(LiteRtModelSpec.GEMMA3_270M_Q8.requiresHfToken)
        assertEquals(HardwareTier.TIER_1_ENTRY, LiteRtModelSpec.GEMMA3_270M_Q8.recommendedTier)
        assertEquals("gemma3-270m-it-q8.litertlm", LiteRtModelSpec.GEMMA3_270M_Q8.fileName)

        assertTrue(LiteRtModelSpec.GEMMA3_1B_INT4.requiresHfToken)
        assertEquals(HardwareTier.TIER_2_MID, LiteRtModelSpec.GEMMA3_1B_INT4.recommendedTier)
        assertEquals("Gemma3-1B-IT_multi-prefill-seq_q4_ekv4096.litertlm", LiteRtModelSpec.GEMMA3_1B_INT4.fileName)
        assertFalse(LiteRtModelSpec.LFM25_350M_INT4.requiresHfToken)
    }

    @Test
    fun `findModelInDirectories prioritizes LFM25 int4 litertlm and ignores zero-byte files`() {
        val dir = tempFolder.newFolder("litert_models")

        val emptyFile = File(dir, "LFM2.5-350M_int4.litertlm").apply { createNewFile() }
        assertEquals(0L, emptyFile.length())
        assertNull(ModelFileManager.findModelInDirectories(listOf(dir)))

        val qwenFile = File(dir, "Qwen3.5-0.8B_int8.litertlm").apply { writeBytes(ByteArray(128)) }
        assertEquals(qwenFile.absolutePath, ModelFileManager.findModelInDirectories(listOf(dir)))

        emptyFile.writeBytes(ByteArray(128))
        assertEquals(emptyFile.absolutePath, ModelFileManager.findModelInDirectories(listOf(dir)))
    }

    @Test
    fun `graceful fallback works cleanly when no litertlm model exists on disk`() = runTest {
        val nonExistent = File(tempFolder.root, "inexistente.litertlm")
        assertFalse(nonExistent.exists() && nonExistent.length() > 0)

        val fallback = TemplateFeedbackProvider().generateMicroFeedback(
            prompt = "Explique a estátua.",
            studentAnswer = "A cabeça de ouro representa Babilônia.",
            score = 10.0f,
            matched = listOf(
                TheologicalConcept(
                    id = "ouro",
                    label = "Cabeça de Ouro",
                    description = "Babilônia",
                    keywords = listOf("ouro")
                )
            ),
            missing = emptyList(),
            negated = emptyList()
        )
        assertTrue(fallback.isNotBlank())
        assertTrue(fallback.contains("Excelente") || fallback.contains("Muito bem"))
    }
}
