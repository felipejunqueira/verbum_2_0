package com.example.verbum.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.verbum.model.EvaluationResult
import com.example.verbum.model.PropositionEvaluation
import com.example.verbum.model.PropositionVerdict
import com.example.verbum.ui.theme.DuoBlue
import com.example.verbum.ui.theme.DuoGreen
import com.example.verbum.ui.theme.DuoGreenDark
import com.example.verbum.ui.theme.DuoGreenLight
import com.example.verbum.ui.theme.DuoRed
import com.example.verbum.ui.theme.DuoRedDark
import com.example.verbum.ui.theme.DuoRedLight
import java.util.Locale

private data class SheetVisualStyle(
    val bgColor: Color,
    val primaryColor: Color,
    val badgeColor: Color,
    val headerTitle: String,
    val iconText: String,
    val buttonStyle: DuoButtonStyle
)

/** Painel inferior deslizante de feedback com leitura clara da avaliação discursiva (NLI + Grafo). */
@Composable
fun FeedbackBottomSheet(
    visible: Boolean,
    isCorrect: Boolean,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
    explanation: String? = null,
    correctAnswerText: String? = null,
    evaluationResult: EvaluationResult? = null,
    isXRayMode: Boolean = false,
    onRetrySameQuestion: (() -> Unit)? = null
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { it }),
        exit = slideOutVertically(targetOffsetY = { it }),
        modifier = modifier
    ) {
        val style = resolveVisualStyle(isCorrect, evaluationResult)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(style.bgColor, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .padding(20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier.size(34.dp).clip(CircleShape).background(style.badgeColor),
                        contentAlignment = Alignment.Center
                    ) { Text(style.iconText, color = Color.White, fontWeight = FontWeight.Black, fontSize = 17.sp) }
                    Text(style.headerTitle, color = style.primaryColor, fontWeight = FontWeight.Black, fontSize = 20.sp)
                }

                if (evaluationResult != null) {
                    Box(
                        modifier = Modifier
                            .background(style.primaryColor.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.1f / 10.0", evaluationResult.score),
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp,
                            color = style.primaryColor,
                            modifier = Modifier.testTag("feedback_score_text")
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (evaluationResult != null) {
                    DiscursiveEvaluationBody(
                        result = evaluationResult,
                        primaryColor = style.primaryColor,
                        isXRayMode = isXRayMode
                    )
                } else {
                    if (!isCorrect && correctAnswerText != null) {
                        Text("Resposta correta:", color = style.primaryColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(correctAnswerText, color = Color(0xFF3C3C3C), fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    }
                    if (explanation != null) {
                        Text(explanation, color = Color(0xFF4B4B4B), fontSize = 13.sp, lineHeight = 18.sp)
                    }
                }
            }

            if (onRetrySameQuestion != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onRetrySameQuestion,
                        modifier = Modifier
                            .weight(1.05f)
                            .height(50.dp)
                            .testTag("feedback_retry_button"),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.5.dp, style.primaryColor.copy(alpha = 0.55f)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Testar outro caso",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = style.primaryColor,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            lineHeight = 15.sp
                        )
                    }
                    DuoButton(
                        text = "Continuar",
                        style = style.buttonStyle,
                        onClick = onContinue,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("feedback_continue_button")
                            .semantics { onClick { onContinue(); true } }
                    )
                }
            } else {
                DuoButton(
                    text = "Continuar",
                    style = style.buttonStyle,
                    onClick = onContinue,
                    modifier = Modifier.testTag("feedback_continue_button").semantics { onClick { onContinue(); true } }
                )
            }
        }
    }
}

private fun resolveVisualStyle(isCorrect: Boolean, result: EvaluationResult?): SheetVisualStyle {
    if (result == null) {
        return if (isCorrect) SheetVisualStyle(DuoGreenLight, DuoGreenDark, DuoGreen, "Sensacional!", "✔", DuoButtonStyle.PRIMARY)
        else SheetVisualStyle(DuoRedLight, DuoRedDark, DuoRed, "Quase lá!", "✖", DuoButtonStyle.DANGER)
    }
    return when {
        result.score >= 7.5f && !result.hasContradictionsOrOrderErrors ->
            SheetVisualStyle(DuoGreenLight, DuoGreenDark, DuoGreen, "Excelente!", "✔", DuoButtonStyle.PRIMARY)
        result.score >= 5.0f ->
            SheetVisualStyle(Color(0xFFFFF8E1), Color(0xFFB57000), Color(0xFFE5A500), "Bom progresso!", "!", DuoButtonStyle.GOLD)
        else ->
            SheetVisualStyle(DuoRedLight, DuoRedDark, DuoRed, "Vamos ajustar!", "✖", DuoButtonStyle.DANGER)
    }
}

@Composable
private fun DiscursiveEvaluationBody(
    result: EvaluationResult,
    primaryColor: Color,
    isXRayMode: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.background(DuoBlue.copy(alpha = 0.14f), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 4.dp)) {
            Text(result.engineUsed, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = DuoBlue, maxLines = 1)
        }
        if (result.bestOfNVerified) {
            Box(modifier = Modifier.background(DuoGreen.copy(alpha = 0.16f), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 4.dp)) {
                Text("Best-of-N ✓", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = DuoGreenDark, maxLines = 1)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFFFFBF2), RoundedCornerShape(12.dp))
            .border(1.dp, primaryColor.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Text(
            text = result.formativeFeedback,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            maxLines = 5,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF2C2C2C),
            modifier = Modifier.testTag("feedback_micro_text")
        )
    }

    if (isXRayMode) {
        XRayNeuroSymbolicCard(result = result)
    }

    Column(
        modifier = Modifier.fillMaxWidth().background(Color.White.copy(alpha = 0.88f), RoundedCornerShape(14.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val hits = result.propositionEvaluations.filter { it.verdict == PropositionVerdict.ENTAILMENT }
        if (hits.isNotEmpty()) {
            Text("✅ Acertos", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = DuoGreenDark)
            hits.forEach { hit ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("• ${hit.proposition.label}", fontSize = 12.sp, color = Color(0xFF2E6300), fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                    hit.probabilities?.let { probs ->
                        Box(modifier = Modifier.background(DuoGreen.copy(alpha = 0.14f), RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 2.dp)) {
                            Text("NLI ${(probs.entailment * 100).toInt()}%", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = DuoGreenDark)
                        }
                    }
                }
            }
        } else if (result.matchedConcepts.isNotEmpty()) {
            Text("✅ Acertos", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = DuoGreenDark)
            result.matchedConcepts.forEach { Text("• ${it.label}", fontSize = 12.sp, color = Color(0xFF2E6300), fontWeight = FontWeight.Medium) }
        }

        val negations = if (result.orderViolations.isNotEmpty()) {
            result.detectedNegations.filterNot { it.contains("ordem cronológica invertida") }
        } else result.detectedNegations
        val issues = result.orderViolations + negations
        if (issues.isNotEmpty()) {
            Text("⚠️ Contradições / Ordem Cronológica", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = DuoRedDark)
            issues.forEach { Text("• $it", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = DuoRedDark) }
        }

        val contradictedIds = result.propositionEvaluations
            .filter { it.verdict == PropositionVerdict.CONTRADICTION }
            .map { it.proposition.id }
            .toSet()
        val pureMissing = result.missingConcepts.filterNot { concept ->
            concept.id in contradictedIds || concept.label in result.detectedNegations
        }
        if (pureMissing.isNotEmpty()) {
            Text("💡 Faltou abordar", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFFB57000))
            pureMissing.forEach { Text("• ${it.label}", fontSize = 12.sp, color = Color(0xFF7A4B00)) }
        }

        if (result.graphBridges.isNotEmpty()) {
            Text("🔗 Grafo: ${result.graphBridges.take(2).joinToString(" · ")}", fontSize = 11.sp, color = DuoBlue, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

@Composable
private fun XRayNeuroSymbolicCard(result: EvaluationResult) {
    var expanded by remember(result) { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0F172A))
            .border(1.dp, DuoBlue.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .padding(12.dp)
            .testTag("xray_telemetry_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .testTag("xray_card_header"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "🔬 Raio-X Neuro-Simbólico",
                fontWeight = FontWeight.Black,
                fontSize = 13.sp,
                color = Color(0xFF7DD3FC)
            )
            Text(
                text = if (expanded) "▲ Ocultar" else "▼ Expandir",
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = Color(0xFF94A3B8)
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                XRayPerformanceHeader(result)

                if (result.propositionEvaluations.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "📊 Matriz E / N / C por Proposição",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = Color(0xFFE2E8F0)
                        )
                        result.propositionEvaluations.forEachIndexed { idx, propEval ->
                            XRayPropositionRow(index = idx + 1, propEval = propEval)
                        }
                    }
                }

                val subgraphEdges = result.subgraphEdges.ifEmpty { result.graphBridges }
                if (subgraphEdges.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = "🕸️ Subgrafo Acionado",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = Color(0xFFE2E8F0)
                        )
                        subgraphEdges.forEach { edge ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF1E293B), RoundedCornerShape(8.dp))
                                    .border(1.dp, DuoBlue.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = edge,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    lineHeight = 14.sp,
                                    color = Color(0xFFBAE6FD)
                                )
                            }
                        }
                    }
                }

                if (!result.chronologicalDiagnostic.isNullOrBlank() || result.orderViolations.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF1E293B), RoundedCornerShape(8.dp))
                            .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "⏱️ Diagnóstico Cronológico",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = Color(0xFFFDE68A)
                        )
                        result.chronologicalDiagnostic?.takeIf { it.isNotBlank() }?.let { diag ->
                            Text(
                                text = diag,
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                color = Color(0xFFFEF3C7)
                            )
                        }
                        result.orderViolations.forEach { violation ->
                            Text(
                                text = "• $violation",
                                fontSize = 10.sp,
                                lineHeight = 14.sp,
                                color = Color(0xFFFCA5A5)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun XRayPerformanceHeader(result: EvaluationResult) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF1E293B), RoundedCornerShape(10.dp))
            .padding(9.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "Motor: ${result.engineUsed}",
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = Color(0xFF38BDF8)
        )
        val timings = result.timings
        if (timings != null) {
            Text(
                text = "⏱ ${timings.totalMs} ms  ·  ⚡ ${timings.onnxCallCount} chamadas ONNX",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = Color(0xFFE2E8F0)
            )
            Text(
                text = String.format(
                    Locale.US,
                    "🧠 RAM: PSS %.1f MB / Native %.1f MB",
                    timings.ramPssMb,
                    timings.nativeHeapMb
                ),
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = Color(0xFF94A3B8)
            )
            if (timings.stage1Ms > 0L || timings.stage2SurfaceMs > 0L) {
                Text(
                    text = "Etapas: NLI/Grafo ${timings.stage1Ms} ms · Superfície ${timings.stage2SurfaceMs} ms",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = Color(0xFF94A3B8)
                )
            }
        }
    }
}

@Composable
private fun XRayPropositionRow(index: Int, propEval: PropositionEvaluation) {
    val (pillLabel, pillBg, pillText) = when (propEval.verdict) {
        PropositionVerdict.ENTAILMENT -> Triple("ENTAIL", DuoGreen.copy(alpha = 0.24f), Color(0xFF86EFAC))
        PropositionVerdict.OMISSION -> Triple("NEUTRAL", Color(0xFF334155), Color(0xFFCBD5E1))
        PropositionVerdict.CONTRADICTION -> Triple("CONTRA", DuoRed.copy(alpha = 0.25f), Color(0xFFFCA5A5))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF1E293B), RoundedCornerShape(8.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "P$index: ${propEval.proposition.label}",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFF1F5F9),
                modifier = Modifier.weight(1f).padding(end = 6.dp)
            )
            Box(
                modifier = Modifier
                    .background(pillBg, RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = pillLabel,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = pillText,
                    maxLines = 1
                )
            }
        }

        val probs = propEval.probabilities
        if (probs != null) {
            Text(
                text = String.format(
                    Locale.US,
                    "E: %.2f | N: %.2f | C: %.2f",
                    probs.entailment,
                    probs.neutral,
                    probs.contradiction
                ),
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = Color(0xFFCBD5E1)
            )
            StackedEncBar(
                entail = probs.entailment,
                neutral = probs.neutral,
                contra = probs.contradiction
            )
        } else {
            Text(
                text = "Fallback simbólico (sem probabilidades NLI)",
                fontSize = 10.sp,
                color = Color(0xFF94A3B8)
            )
            val fallbackColor = when (propEval.verdict) {
                PropositionVerdict.ENTAILMENT -> DuoGreen
                PropositionVerdict.OMISSION -> Color(0xFF64748B)
                PropositionVerdict.CONTRADICTION -> DuoRed
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(fallbackColor)
            )
        }
    }
}

@Composable
private fun StackedEncBar(entail: Float, neutral: Float, contra: Float) {
    val e = entail.coerceAtLeast(0f)
    val n = neutral.coerceAtLeast(0f)
    val c = contra.coerceAtLeast(0f)
    val total = e + n + c

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF334155))
    ) {
        if (total <= 0.001f) {
            Box(modifier = Modifier.weight(1f).fillMaxHeight().background(Color(0xFF64748B)))
        } else {
            val ew = e / total
            val nw = n / total
            val cw = c / total
            if (ew > 0.005f) {
                Box(modifier = Modifier.weight(ew).fillMaxHeight().background(DuoGreen))
            }
            if (nw > 0.005f) {
                Box(modifier = Modifier.weight(nw).fillMaxHeight().background(Color(0xFF64748B)))
            }
            if (cw > 0.005f) {
                Box(modifier = Modifier.weight(cw).fillMaxHeight().background(DuoRed))
            }
        }
    }
}
