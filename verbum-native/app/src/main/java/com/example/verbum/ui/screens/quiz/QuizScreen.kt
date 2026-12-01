package com.example.verbum.ui.screens.quiz

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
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
 * Tela de Exercício (Quiz) no estilo Duolingo com Pipeline Neuro-Simbólico (NLI + Grafo + Realizer).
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
        LessonCompletedCelebrationView(uiState.xpEarned, uiState.gemsEarned, onBack, modifier)
        return
    }

    val currentQuestion = uiState.currentQuestion
    val progressAnimated by animateFloatAsState(targetValue = uiState.progressFraction, label = "quizProgress")

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) { Text(text = "✕", fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color(0xFFAFAFAF)) }
                LinearProgressIndicator(
                    progress = { progressAnimated },
                    modifier = Modifier.weight(1f).height(14.dp).clip(RoundedCornerShape(8.dp)),
                    color = DuoGreen,
                    trackColor = Color(0xFFE5E5E5)
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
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
                            .background(DuoBlue.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("📖 ${currentQuestion.biblicalReference}", color = DuoBlue, fontWeight = FontWeight.Bold, fontSize = 13.sp)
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
                                        .background(Color(0xFFF7F7F7), RoundedCornerShape(12.dp))
                                        .border(1.dp, Color(0xFFE5E5E5), RoundedCornerShape(12.dp))
                                        .padding(12.dp)
                                ) {
                                    Text("\"$snippet\"", fontSize = 14.sp, fontStyle = FontStyle.Italic, color = Color(0xFF555555))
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
                        is DiscursiveQuestion -> DiscursivePromptBody(
                            question = currentQuestion,
                            answerText = uiState.discursiveAnswerText,
                            onAnswerChange = { viewModel.updateDiscursiveText(it) }
                        )
                    }
                }
            }

            if (!uiState.isAnswerSubmitted) {
                Box(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                    val canVerify = when (currentQuestion) {
                        is MultipleChoiceQuestion -> uiState.selectedMultipleChoiceOption != null
                        is DiscursiveQuestion -> uiState.discursiveAnswerText.trim().isNotEmpty()
                        else -> false
                    }
                    if (uiState.isEvaluating) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(DuoBlue.copy(alpha = 0.1f))
                                .padding(horizontal = 16.dp)
                                .testTag("quiz_evaluating_indicator"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp, color = DuoGreen)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Avaliando proposições (NLI + Grafo)...", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = DuoBlue)
                        }
                    } else {
                        DuoButton(
                            text = if (currentQuestion is DiscursiveQuestion) "Avaliar com IA Local" else "Verificar",
                            style = DuoButtonStyle.PRIMARY,
                            enabled = canVerify,
                            onClick = { viewModel.verifyAnswer() },
                            modifier = Modifier
                                .testTag("quiz_verify_button")
                                .semantics { if (canVerify) onClick { viewModel.verifyAnswer(); true } else disabled() }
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

@Composable
private fun DiscursivePromptBody(
    question: DiscursiveQuestion,
    answerText: String,
    onAnswerChange: (String) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFFFF9E6), RoundedCornerShape(12.dp))
            .border(1.dp, DuoGold.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("💡 Dica do Mentor:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF8A5A00))
            Text(
                text = "Reflita nos símbolos proféticos de ${question.biblicalReference} e articule os conceitos-chave abaixo com suas próprias palavras.",
                fontSize = 13.sp,
                color = Color(0xFF4A3400),
                lineHeight = 18.sp
            )
        }
    }

    OutlinedTextField(
        value = answerText,
        onValueChange = onAnswerChange,
        modifier = Modifier.fillMaxWidth().height(150.dp).testTag("quiz_discursive_input"),
        placeholder = { Text("Escreva sua resposta bíblica detalhada aqui...", fontSize = 14.sp) },
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = DuoGreen, unfocusedBorderColor = Color(0xFFE5E5E5))
    )

    Text("Tópicos da Rubrica a Considerar:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF777777))
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        question.rubricConcepts.forEach { concept ->
            Box(modifier = Modifier.background(Color(0xFFEEEEEE), RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 5.dp)) {
                Text("• ${concept.label}", fontSize = 11.sp, maxLines = 1, color = Color(0xFF555555))
            }
        }
    }
}
