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
import com.example.verbum.ui.theme.DuoGreenLight
import com.example.verbum.ui.theme.DuoRed

/**
 * Tela de Exercício (Quiz) no estilo Duolingo com a Matriz Híbrida do BioBlocks.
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
            // TopBar do Quiz: Botão Fechar, Barra de Progresso e Vidas
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Botão Fechar (✕)
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "✕",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFAFAFAF)
                    )
                }

                // Barra de Progresso Duolingo
                LinearProgressIndicator(
                    progress = { progressAnimated },
                    modifier = Modifier
                        .weight(1f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    color = DuoGreen,
                    trackColor = Color(0xFFE5E5E5)
                )

                // Contador de Vidas (❤️)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(text = "❤️", fontSize = 18.sp)
                    Text(
                        text = "${uiState.hearts}",
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp,
                        color = DuoRed
                    )
                }
            }

            // Corpo da Questão
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (currentQuestion != null) {
                    // Tag da Referência Bíblica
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

                    // Enunciado da Pergunta
                    Text(
                        text = currentQuestion.prompt,
                        fontWeight = FontWeight.Black,
                        fontSize = 20.sp,
                        lineHeight = 26.sp,
                        color = Color(0xFF2C2C2C)
                    )

                    when (currentQuestion) {
                        is MultipleChoiceQuestion -> {
                            // Snippet bíblico opcional em card destacado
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
                                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                        color = Color(0xFF555555)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            // Opções de Múltipla Escolha 3D
                            currentQuestion.options.forEachIndexed { index, optionText ->
                                val isSelected = uiState.selectedMultipleChoiceOption == index
                                MultipleChoiceOptionCard(
                                    text = optionText,
                                    index = index,
                                    isSelected = isSelected,
                                    onClick = { viewModel.selectOption(index) }
                                )
                            }
                        }

                        is DiscursiveQuestion -> {
                            // Contexto teológico pedagógico
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFFFF9E6), shape = RoundedCornerShape(12.dp))
                                    .border(1.dp, DuoGold.copy(alpha = 0.5f), shape = RoundedCornerShape(12.dp))
                                    .padding(12.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "💡 Contexto do Mentor:",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = Color(0xFF8A5A00)
                                    )
                                    Text(
                                        text = currentQuestion.theologicalContext,
                                        fontSize = 13.sp,
                                        color = Color(0xFF4A3400),
                                        lineHeight = 18.sp
                                    )
                                }
                            }

                            // Campo de resposta discursiva
                            OutlinedTextField(
                                value = uiState.discursiveAnswerText,
                                onValueChange = { viewModel.updateDiscursiveText(it) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp),
                                placeholder = {
                                    Text(
                                        "Escreva sua resposta bíblica detalhada aqui...",
                                        fontSize = 14.sp
                                    )
                                },
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = DuoGreen,
                                    unfocusedBorderColor = Color(0xFFE5E5E5)
                                )
                            )

                            // Rubrica de conceitos a considerar
                            Text(
                                text = "Matriz de Conceitos Esperados:",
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

            // Barra inferior fixa com botão Verificar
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

        // Painel Deslizante de Feedback Duolingo
        val mcQuestion = currentQuestion as? MultipleChoiceQuestion
        FeedbackBottomSheet(
            visible = uiState.isAnswerSubmitted,
            isCorrect = uiState.isCurrentAnswerCorrect,
            onContinue = { viewModel.proceedToNextQuestion() },
            modifier = Modifier.align(Alignment.BottomCenter),
            explanation = mcQuestion?.explanation,
            correctAnswerText = mcQuestion?.let { mc ->
                mc.options.getOrNull(mc.correctOptionIndex)
            },
            evaluationResult = uiState.evaluationResult
        )
    }
}

@Composable
private fun MultipleChoiceOptionCard(
    text: String,
    index: Int,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val borderColor = if (isSelected) DuoGreen else Color(0xFFE5E5E5)
    val bgColor = if (isSelected) DuoGreenLight.copy(alpha = 0.5f) else Color.White
    val bottomBorderColor = if (isSelected) DuoGreen else Color(0xFFD0D0D0)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(bottomBorderColor)
            .padding(bottom = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(2.dp, borderColor, shape = RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .border(2.dp, if (isSelected) DuoGreen else Color(0xFFAFAFAF), CircleShape)
                    .background(if (isSelected) DuoGreen else Color.Transparent),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Text(
                        text = "✔",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black
                    )
                } else {
                    Text(
                        text = "${('A' + index)}",
                        color = Color(0xFF777777),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = text,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) Color(0xFF1E4000) else Color(0xFF3C3C3C)
            )
        }
    }
}

@Composable
private fun LessonCompletedCelebrationView(
    xp: Int,
    gems: Int,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "🎉",
            fontSize = 72.sp
        )
        Text(
            text = "Lição Concluída!",
            fontWeight = FontWeight.Black,
            fontSize = 26.sp,
            color = DuoGreen,
            modifier = Modifier.padding(top = 16.dp)
        )
        Text(
            text = "Você avançou na revelação da profecia bíblica!",
            fontSize = 15.sp,
            color = Color(0xFF555555),
            modifier = Modifier.padding(top = 8.dp, bottom = 28.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            // Card XP
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(8.dp)
                    .background(Color(0xFFFFF7D6), shape = RoundedCornerShape(16.dp))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "⭐", fontSize = 28.sp)
                Text(
                    text = "TOTAL XP",
                    fontWeight = FontWeight.Black,
                    fontSize = 12.sp,
                    color = Color(0xFF8A5A00)
                )
                Text(
                    text = "+$xp",
                    fontWeight = FontWeight.Black,
                    fontSize = 22.sp,
                    color = DuoGold
                )
            }

            // Card Gemas
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(8.dp)
                    .background(Color(0xFFE1F5FE), shape = RoundedCornerShape(16.dp))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "💎", fontSize = 28.sp)
                Text(
                    text = "GEMAS",
                    fontWeight = FontWeight.Black,
                    fontSize = 12.sp,
                    color = Color(0xFF0277BD)
                )
                Text(
                    text = "+$gems",
                    fontWeight = FontWeight.Black,
                    fontSize = 22.sp,
                    color = DuoBlue
                )
            }
        }

        Spacer(modifier = Modifier.height(36.dp))

        DuoButton(
            text = "Continuar",
            style = DuoButtonStyle.PRIMARY,
            onClick = onFinish
        )
    }
}
