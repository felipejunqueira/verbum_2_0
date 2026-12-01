package com.example.verbum

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.verbum.engine.ModelFileManager
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Content
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.Message
import com.google.ai.edge.litertlm.SamplerConfig
import com.google.ai.edge.litertlm.ThinkingConfig
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Fase 4.2 — Teste empírico real da Opção B no Moto G30:
 * LFM2.5-350M_int4.litertlm com maxOutputToken = 48 + prompt ultracurto de 2 linhas.
 */
@RunWith(AndroidJUnit4::class)
class Stage2SurfaceBattleTest {

    companion object {
        private const val TAG = "VerbumStage2Battle"
    }

    @Test
    fun benchmarkLfm25Short48TokensOnMotoG30() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val modelPath = ModelFileManager.getModelPath(context)
        assertNotNull("LFM2.5 .litertlm deve estar instalado no aparelho", modelPath)

        val cacheDir = File(context.cacheDir, "litertlm_cache").apply { if (!exists()) mkdirs() }.absolutePath
        val prompts = listOf(
            "CASE_OK_10" to "Nota 10/10. Acertou tudo em Daniel 2 (ouro, prata, bronze, ferro, pedra). Elogie em 2 frases curtas em português:",
            "CASE_PARTIAL_75" to "Nota 7.5/10. Acertou Babilônia, impérios e pedra; faltou pés de ferro e barro. Dê feedback encorajador em 2 frases em português:",
            "CASE_ERR_0" to "Nota 0/10. Errou a ordem histórica (citou Grécia antes de Medo-Pérsia). Corrija com empatia em 2 frases em português:"
        )

        for ((id, userPrompt) in prompts) {
            val initStart = System.nanoTime()
            val engine = Engine(
                EngineConfig(
                    modelPath = modelPath!!,
                    backend = Backend.CPU(threadCount = 4),
                    maxNumTokens = 512,
                    cacheDir = cacheDir
                )
            )
            var initialized = false
            try {
                engine.initialize()
                initialized = true
                val initMs = (System.nanoTime() - initStart) / 1_000_000L

                val genStart = System.nanoTime()
                val noThink = mapOf<String, Any>("enable_thinking" to false)
                val config = ConversationConfig(
                    systemInstruction = Contents.of("Tutor bíblico amigável. Responda em 2 frases curtas em português."),
                    samplerConfig = SamplerConfig(topK = 20, topP = 0.9, temperature = 0.25),
                    extraContext = noThink,
                    maxOutputToken = 48,
                    thinkingConfig = ThinkingConfig(enableThinking = false)
                )
                val text = engine.createConversation(config).use { conv ->
                    val msg = conv.sendMessage(
                        message = Message.user(userPrompt),
                        extraContext = noThink,
                        maxOutputToken = 48,
                        thinkingConfig = ThinkingConfig(enableThinking = false)
                    )
                    msg.contents.contents.filterIsInstance<Content.Text>().joinToString("") { it.text }.trim()
                }
                val genMs = (System.nanoTime() - genStart) / 1_000_000L
                Log.i(TAG, "OPT_B $id | initMs=$initMs genMs=$genMs totalMs=${initMs + genMs} | text=$text")
            } finally {
                if (initialized) runCatching { engine.close() }
            }
        }
    }
}
