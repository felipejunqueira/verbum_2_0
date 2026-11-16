package com.example.verbum.ui.screens.quiz

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.verbum.model.DiscursiveQuestion
import com.example.verbum.model.MultipleChoiceQuestion
import com.example.verbum.ui.components.DuoButton
import com.example.verbum.ui.components.DuoButtonStyle
import com.example.verbum.ui.components.FeedbackBottomSheet
import com.example.verbum.ui.theme.DuoBlue
import com.example.verbum.ui.theme.DuoGold
import com.example.verbum.ui.theme.DuoGreen
import com.example.verbum.ui.theme.DuoRed

/**
 * Tela de Exercício (Quiz) no estilo Duolingo com a Matriz Orbis-4 (ASAG + Gemma On-Device).
 */
@Composable
fun QuizScreen(
    lessonId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: QuizViewModel = viewModel { QuizViewModel(lessonId) }
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    if (uiState.isLessonCompleted) {
        LessonCompletedCelebrationView(
            xp = uiState.xpEarned,
            gems = uiState.gemsEarned,
            onFinish = onBack,
            modifier = modifier
        )
        return
    }

    val currentQuestion = uiState.currentQuestion
    val progressAnimated by animateFloatAsState(
        targetValue = uiState.progressFraction,
        label = "quizProgress"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "✕", fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color(0xFFAFAFAF))
                }

                LinearProgressIndicator(
                    progress = { progressAnimated },
                    modifier = Modifier
                        .weight(1f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    color = DuoGreen,
                    trackColor = Color(0xFFE5E5E5)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(text = "❤️", fontSize = 18.sp)
                    Text(text = "${uiState.hearts}", fontWeight = FontWeight.Black, fontSize = 16.sp, color = DuoRed)
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (currentQuestion != null) {
                    Box(
                        modifier = Modifier
                            .background(DuoBlue.copy(alpha = 0.15f), shape = RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "📖 ${currentQuestion.biblicalReference}",
                            color = DuoBlue,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }

                    Text(
                        text = currentQuestion.prompt,
                        fontWeight = FontWeight.Black,
                        fontSize = 20.sp,
                        lineHeight = 26.sp,
                        color = Color(0xFF2C2C2C)
                    )

                    when (currentQuestion) {
                        is MultipleChoiceQuestion -> {
                            currentQuestion.scriptureSnippet?.let { snippet ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFFF7F7F7), shape = RoundedCornerShape(12.dp))
                                        .border(1.dp, Color(0xFFE5E5E5), shape = RoundedCornerShape(12.dp))
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = "\"$snippet\"",
                                        fontSize = 14.sp,
                                        fontStyle = FontStyle.Italic,
                                        color = Color(0xFF555555)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            currentQuestion.options.forEachIndexed { index, optionText ->
                                MultipleChoiceOptionCard(
                                    text = optionText,
                                    index = index,
                                    isSelected = uiState.selectedMultipleChoiceOption == index,
                                    onClick = { viewModel.selectOption(index) }
                                )
                            }
                        }

                        is DiscursiveQuestion -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFFFF9E6), shape = RoundedCornerShape(12.dp))
                                    .border(1.dp, DuoGold.copy(alpha = 0.5f), shape = RoundedCornerShape(12.dp))
                                    .padding(12.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "💡 Dica do Mentor:",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = Color(0xFF8A5A00)
                                    )
                                    Text(
                                        text = "Reflita nos símbolos proféticos de ${currentQuestion.biblicalReference} " +
                                            "e articule os conceitos-chave abaixo com suas próprias palavras.",
                                        fontSize = 13.sp,
                                        color = Color(0xFF4A3400),
                                        lineHeight = 18.sp
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = uiState.discursiveAnswerText,
                                onValueChange = { viewModel.updateDiscursiveText(it) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp),
                                placeholder = {
                                    Text("Escreva sua resposta bíblica detalhada aqui...", fontSize = 14.sp)
                                },
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = DuoGreen,
                                    unfocusedBorderColor = Color(0xFFE5E5E5)
                                )
                            )

                            Text(
                                text = "Tópicos da Rubrica a Considerar:",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = Color(0xFF777777)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                currentQuestion.rubricConcepts.take(3).forEach { concept ->
                                    Box(
                                        modifier = Modifier
                                            .background(Color(0xFFEEEEEE), shape = RoundedCornerShape(8.dp))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "• ${concept.label.take(22)}...",
                                            fontSize = 11.sp,
                                            color = Color(0xFF555555)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (!uiState.isAnswerSubmitted) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    val canVerify = when (currentQuestion) {
                        is MultipleChoiceQuestion -> uiState.selectedMultipleChoiceOption != null
                        is DiscursiveQuestion -> uiState.discursiveAnswerText.trim().isNotEmpty()
                        else -> false
                    }

                    if (uiState.isEvaluating) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = DuoGreen)
                        }
                    } else {
                        DuoButton(
                            text = if (currentQuestion is DiscursiveQuestion) "Avaliar com IA Local" else "Verificar",
                            style = DuoButtonStyle.PRIMARY,
                            enabled = canVerify,
                            onClick = { viewModel.verifyAnswer() }
                        )
                    }
                }
            }
        }

        val mcQuestion = currentQuestion as? MultipleChoiceQuestion
        FeedbackBottomSheet(
            visible = uiState.isAnswerSubmitted,
            isCorrect = uiState.isCurrentAnswerCorrect,
            onContinue = { viewModel.proceedToNextQuestion() },
            modifier = Modifier.align(Alignment.BottomCenter),
            explanation = mcQuestion?.explanation,
            correctAnswerText = mcQuestion?.let { mc -> mc.options.getOrNull(mc.correctOptionIndex) },
            evaluationResult = uiState.evaluationResult
        )
    }
}
