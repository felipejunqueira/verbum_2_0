package com.example.verbum.engine

import android.app.ActivityManager
import android.content.Context
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Motor neural residente em memória nativa em um dado instante.
 * Garante a invariante de Swap Sequencial de RAM (pico controlado < 600 MB em aparelhos de 4 GB).
 */
enum class ActiveEngine {
    NONE,
    EMBEDDING_ENCODER,
    NLI_ENCODER,
    MINI_LLM
}

/**
 * Classificação de hardware do dispositivo Android para Tiered On-Device Delivery.
 */
enum class HardwareTier(
    val label: String,
    val recommendedNliName: String,
    val recommendedLlmName: String
) {
    TIER_1_ENTRY(
        label = "Tier 1 (≤ 4 GB RAM)",
        recommendedNliName = "mDeBERTa-v3 NLI Selective INT8 (384 MB)",
        recommendedLlmName = "Templates Dinâmicos Estruturados (0 MB RAM)"
    ),
    TIER_2_MID(
        label = "Tier 2 (6 GB RAM)",
        recommendedNliName = "mDeBERTa-v3 NLI Selective INT8 (384 MB)",
        recommendedLlmName = "Qwen3.5-0.8B INT8 (920 MB)"
    ),
    TIER_3_HIGH(
        label = "Tier 3 (8+ GB RAM)",
        recommendedNliName = "mDeBERTa-v3 NLI Selective INT8 (384 MB)",
        recommendedLlmName = "LFM3-1.7B Mixed INT4 (1.37 GB)"
    )
}

/**
 * Telemetria leve de RAM disponível para decisões do gestor de modelos.
 */
data class DeviceMemoryProfile(
    val totalRamMb: Long,
    val availableRamMb: Long,
    val isLowMemory: Boolean,
    val tier: HardwareTier
)

/**
 * Guardião de RAM Neuro-Simbólico (Swap Sequencial com Mutex).
 * Nunca permite que o Cross-Encoder NLI (ONNX) e o Mini-LLM (MediaPipe/LiteRT)
 * permaneçam carregados simultaneamente em memória nativa.
 */
class NeuroSymbolicMemoryManager(
    private val onUnload: (ActiveEngine) -> Unit = {},
    private val onLoad: (ActiveEngine) -> Unit = {}
) {
    private val mutex = Mutex()

    @Volatile
    private var active: ActiveEngine = ActiveEngine.NONE

    val currentActiveEngine: ActiveEngine
        get() = active

    suspend fun <T> runWith(target: ActiveEngine, block: suspend () -> T): T =
        mutex.withLock {
            if (active != target) {
                if (active != ActiveEngine.NONE) {
                    runCatching { onUnload(active) }
                    active = ActiveEngine.NONE
                }
                if (target != ActiveEngine.NONE) {
                    onLoad(target)
                    active = target
                }
            }
            block()
        }

    suspend fun releaseAll() {
        mutex.withLock {
            if (active != ActiveEngine.NONE) {
                runCatching { onUnload(active) }
                active = ActiveEngine.NONE
            }
        }
    }

    companion object {
        fun detectMemoryProfile(context: Context?): DeviceMemoryProfile {
            if (context == null) {
                return DeviceMemoryProfile(
                    totalRamMb = 4096L,
                    availableRamMb = 1200L,
                    isLowMemory = false,
                    tier = HardwareTier.TIER_1_ENTRY
                )
            }
            return runCatching {
                val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                val info = ActivityManager.MemoryInfo()
                am?.getMemoryInfo(info)
                val totalMb = (info.totalMem / (1024L * 1024L)).coerceAtLeast(1024L)
                val availMb = (info.availMem / (1024L * 1024L)).coerceAtLeast(0L)
                val tier = when {
                    totalMb >= 7400L -> HardwareTier.TIER_3_HIGH
                    totalMb >= 5400L -> HardwareTier.TIER_2_MID
                    else -> HardwareTier.TIER_1_ENTRY
                }
                DeviceMemoryProfile(
                    totalRamMb = totalMb,
                    availableRamMb = availMb,
                    isLowMemory = info.lowMemory,
                    tier = tier
                )
            }.getOrElse {
                DeviceMemoryProfile(4096L, 1200L, false, HardwareTier.TIER_1_ENTRY)
            }
        }
    }
}
