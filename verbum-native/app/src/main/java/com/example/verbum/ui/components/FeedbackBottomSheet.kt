package com.example.verbum.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.verbum.model.EvaluationResult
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
    evaluationResult: EvaluationResult? = null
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
                modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (evaluationResult != null) {
                    DiscursiveEvaluationBody(result = evaluationResult, primaryColor = style.primaryColor)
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

            DuoButton(
                text = "Continuar",
                style = style.buttonStyle,
                onClick = onContinue,
                modifier = Modifier.testTag("feedback_continue_button").semantics { onClick { onContinue(); true } }
            )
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
private fun DiscursiveEvaluationBody(result: EvaluationResult, primaryColor: Color) {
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

        if (result.missingConcepts.isNotEmpty()) {
            Text("💡 Faltou abordar", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFFB57000))
            result.missingConcepts.forEach { Text("• ${it.label}", fontSize = 12.sp, color = Color(0xFF7A4B00)) }
        }

        if (result.graphBridges.isNotEmpty()) {
            Text("🔗 Grafo: ${result.graphBridges.take(2).joinToString(" · ")}", fontSize = 11.sp, color = DuoBlue, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 2.dp))
        }
    }
}
