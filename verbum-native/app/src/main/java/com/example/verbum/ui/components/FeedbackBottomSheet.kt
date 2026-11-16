package com.example.verbum.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.verbum.model.EvaluationResult
import com.example.verbum.ui.theme.DuoBlue
import com.example.verbum.ui.theme.DuoGreen
import com.example.verbum.ui.theme.DuoGreenDark
import com.example.verbum.ui.theme.DuoGreenLight
import com.example.verbum.ui.theme.DuoRed
import com.example.verbum.ui.theme.DuoRedDark
import com.example.verbum.ui.theme.DuoRedLight

/**
 * Painel inferior deslizante de feedback com visual característico do Duolingo.
 */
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
        val bgColor = if (isCorrect) DuoGreenLight else DuoRedLight
        val primaryColor = if (isCorrect) DuoGreenDark else DuoRedDark
        val headerTitle = if (isCorrect) "Sensacional!" else "Quase lá!"

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    color = bgColor,
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                )
                .padding(20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (isCorrect) DuoGreen else DuoRed),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isCorrect) "✔" else "✖",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp
                    )
                }

                Text(
                    text = headerTitle,
                    color = primaryColor,
                    fontWeight = FontWeight.Black,
                    fontSize = 20.sp
                )
            }

            if (evaluationResult != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White.copy(alpha = 0.85f), shape = RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Nota da Matriz Orbis-4:",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color(0xFF3C3C3C)
                        )
                        Text(
                            text = "${evaluationResult.score} / 10.0 ⭐",
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp,
                            color = primaryColor
                        )
                    }

                    Box(
                        modifier = Modifier
                            .background(DuoBlue.copy(alpha = 0.12f), shape = RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "Motor: ${evaluationResult.engineUsed}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = DuoBlue
                        )
                    }

                    if (evaluationResult.matchedConcepts.isNotEmpty()) {
                        Text(
                            text = "Conceitos Teológicos Atendidos:",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = DuoGreenDark
                        )
                        evaluationResult.matchedConcepts.forEach { concept ->
                            Text(
                                text = " ✔ ${concept.label}",
                                fontSize = 12.sp,
                                color = Color(0xFF2E6300),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    if (evaluationResult.missingConcepts.isNotEmpty()) {
                        Text(
                            text = "Para aprofundar na próxima:",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Color(0xFFB57000)
                        )
                        evaluationResult.missingConcepts.forEach { concept ->
                            Text(
                                text = " 💡 ${concept.label}",
                                fontSize = 12.sp,
                                color = Color(0xFF7A4B00)
                            )
                        }
                    }

                    if (evaluationResult.detectedNegations.isNotEmpty()) {
                        Text(
                            text = "⚠️ Equívocos / Negações Detectadas:",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = DuoRedDark
                        )
                        evaluationResult.detectedNegations.forEach { negated ->
                            Text(
                                text = " ✖ $negated",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = DuoRedDark
                            )
                        }
                    }

                    Text(
                        text = evaluationResult.formativeFeedback,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF2C2C2C),
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            } else {
                if (!isCorrect && correctAnswerText != null) {
                    Text(text = "Resposta correta:", color = primaryColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(text = correctAnswerText, color = Color(0xFF3C3C3C), fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                }

                if (explanation != null) {
                    Text(text = explanation, color = Color(0xFF4B4B4B), fontSize = 13.sp, lineHeight = 18.sp)
                }
            }

            DuoButton(
                text = "Continuar",
                style = if (isCorrect) DuoButtonStyle.PRIMARY else DuoButtonStyle.DANGER,
                onClick = onContinue
            )
        }
    }
}
