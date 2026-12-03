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
import com.example.verbum.data.CurriculumRepository
import com.example.verbum.domain.ActiveDomainPack
import com.example.verbum.domain.QuickTestChip
import com.example.verbum.engine.NliWarmupState
import com.example.verbum.model.DiscursiveQuestion
import com.example.verbum.model.MultipleChoiceQuestion
import com.example.verbum.ui.components.DuoButton
import com.example.verbum.ui.components.DuoButtonStyle
import com.example.verbum.ui.components.FeedbackBottomSheet
import com.example.verbum.ui.theme.DuoBlue
import com.example.verbum.ui.theme.DuoBlueDark
import com.example.verbum.ui.theme.DuoGold
import com.example.verbum.ui.theme.DuoGreen
import com.example.verbum.ui.theme.DuoGreenDark
import com.example.verbum.ui.theme.DuoGreenLight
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
    val showXRayToggle = currentQuestion is DiscursiveQuestion || lessonId == CurriculumRepository.DISCURSIVE_LAB_LESSON_ID
    val progressAnimated by animateFloatAsState(targetValue = uiState.progressFraction, label = "quizProgress")

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                if (showXRayToggle) {
                    XRayToggleChip(
                        isEnabled = uiState.isXRayMode,
                        onToggle = { viewModel.toggleXRayMode() }
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(text = "❤️", fontSize = 18.sp)
                    Text(text = "${uiState.hearts}", fontWeight = FontWeight.Black, fontSize = 16.sp, color = DuoRed)
                }
            }

            val questions = uiState.lesson?.questions.orEmpty()
            if (questions.size > 1 && (lessonId == CurriculumRepository.DISCURSIVE_LAB_LESSON_ID || currentQuestion is DiscursiveQuestion)) {
                QuestionNavigationBar(
                    totalCount = questions.size,
                    currentIndex = uiState.currentQuestionIndex,
                    onSelectQuestion = { viewModel.selectQuestion(it) }
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (currentQuestion != null) {
                    if (currentQuestion is DiscursiveQuestion) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NliWarmupStatusPill(warmupState = uiState.nliWarmupState)
                            if (uiState.isXRayMode) {
                                BestOfNToggleChip(
                                    isEnabled = uiState.isBestOfNEnabled,
                                    isLlmAvailable = uiState.isLlmAvailable,
                                    onToggle = { viewModel.toggleBestOfN() }
                                )
                            }
                        }
                    }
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
                        color = MaterialTheme.colorScheme.onBackground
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
                            isXRayMode = uiState.isXRayMode,
                            isAnswerSubmitted = uiState.isAnswerSubmitted,
                            onAnswerChange = { viewModel.updateDiscursiveText(it) },
                            onClearAnswer = { viewModel.clearDiscursiveText() }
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
            evaluationResult = uiState.evaluationResult,
            isXRayMode = uiState.isXRayMode,
            onRetrySameQuestion = if (currentQuestion is DiscursiveQuestion) {
                { viewModel.retryCurrentQuestion(clearText = false) }
            } else null
        )
    }
}

private data class WarmupPillStyle(
    val label: String,
    val bgColor: Color,
    val borderColor: Color,
    val textColor: Color
)

@Composable
private fun QuestionNavigationBar(
    totalCount: Int,
    currentIndex: Int,
    onSelectQuestion: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (idx in 0 until totalCount) {
            val selected = idx == currentIndex
            val bgColor = if (selected) DuoBlue else Color(0xFFF3F4F6)
            val borderColor = if (selected) DuoBlueDark else Color(0xFFD5D7DB)
            val textColor = if (selected) Color.White else Color(0xFF4B5563)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(bgColor)
                    .border(1.5.dp, borderColor, RoundedCornerShape(10.dp))
                    .clickable { onSelectQuestion(idx) }
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .testTag("quiz_question_tab_$idx")
            ) {
                Text(
                    text = "Q${idx + 1}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = textColor,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun BestOfNToggleChip(
    isEnabled: Boolean,
    isLlmAvailable: Boolean,
    onToggle: () -> Unit
) {
    val bgColor = when {
        isEnabled && isLlmAvailable -> DuoGreen.copy(alpha = 0.16f)
        isEnabled -> DuoGold.copy(alpha = 0.22f)
        else -> Color(0xFFF3F3F3)
    }
    val borderColor = when {
        isEnabled && isLlmAvailable -> DuoGreen
        isEnabled -> DuoGold
        else -> Color(0xFFD6D6D6)
    }
    val textColor = when {
        isEnabled && isLlmAvailable -> DuoGreenDark
        isEnabled -> Color(0xFF8A5A00)
        else -> Color(0xFF666666)
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(if (isEnabled) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .testTag("quiz_best_of_n_toggle")
    ) {
        Text(
            text = if (isEnabled) "✨ Best-of-N: ON" else "✨ Best-of-N (SLM + NLI)",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
private fun XRayToggleChip(
    isEnabled: Boolean,
    onToggle: () -> Unit
) {
    val bgColor = if (isEnabled) DuoBlue.copy(alpha = 0.16f) else Color(0xFFF3F3F3)
    val borderColor = if (isEnabled) DuoBlue else Color(0xFFD6D6D6)
    val textColor = if (isEnabled) DuoBlueDark else Color(0xFF666666)
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(if (isEnabled) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .testTag("quiz_xray_toggle")
    ) {
        Text(
            text = "🔬 Raio-X",
            fontSize = 12.sp,
            fontWeight = if (isEnabled) FontWeight.ExtraBold else FontWeight.Bold,
            color = textColor,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun NliWarmupStatusPill(warmupState: NliWarmupState) {
    val style = when (warmupState) {
        NliWarmupState.IDLE, NliWarmupState.LOADING -> WarmupPillStyle(
            label = "⏳ Preparando NLI...",
            bgColor = Color(0xFFFFF8E1),
            borderColor = DuoGold.copy(alpha = 0.45f),
            textColor = Color(0xFF8A5A00)
        )
        NliWarmupState.READY -> WarmupPillStyle(
            label = "🟢 NLI Pronto (Offline)",
            bgColor = Color(0xFFDCFCE7),
            borderColor = DuoGreen,
            textColor = Color(0xFF14532D)
        )
        NliWarmupState.UNAVAILABLE -> WarmupPillStyle(
            label = "⚪ Modo Simbólico (Offline)",
            bgColor = Color(0xFFF2F2F2),
            borderColor = Color(0xFFD6D6D6),
            textColor = Color(0xFF616161)
        )
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(style.bgColor)
            .border(1.dp, style.borderColor, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .testTag("quiz_nli_warmup_pill")
    ) {
        Text(
            text = style.label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = style.textColor,
            maxLines = 1
        )
    }
}

@Composable
private fun DiscursivePromptBody(
    question: DiscursiveQuestion,
    answerText: String,
    isXRayMode: Boolean,
    isAnswerSubmitted: Boolean,
    onAnswerChange: (String) -> Unit,
    onClearAnswer: () -> Unit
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
                text = "Reflita no texto de ${question.biblicalReference} e articule os conceitos-chave abaixo com suas próprias palavras.",
                fontSize = 13.sp,
                color = Color(0xFF4A3400),
                lineHeight = 18.sp
            )
        }
    }

    val quickCases: List<QuickTestChip> =
        ActiveDomainPack.current.getQuickTestChips(question.id, question.referenceRubricId)
    if (isXRayMode && !isAnswerSubmitted && quickCases.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "🧪 Casos de Teste Raio-X (toque para preencher):",
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = DuoBlueDark
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickCases.forEachIndexed { idx, testCase ->
                    val isSelected = answerText == testCase.text
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) DuoBlue.copy(alpha = 0.16f) else Color(0xFFF0F8FF))
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) DuoBlue else DuoBlue.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onAnswerChange(testCase.text) }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                            .testTag("xray_quick_chip_$idx")
                    ) {
                        Text(
                            text = testCase.label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = DuoBlueDark,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Sua resposta:",
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = Color(0xFF555555)
        )
        if (answerText.isNotEmpty() && !isAnswerSubmitted) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFF3F4F6))
                    .border(1.dp, Color(0xFFD5D7DB), RoundedCornerShape(8.dp))
                    .clickable(onClick = onClearAnswer)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .testTag("quiz_clear_input_button")
            ) {
                Text(
                    text = "Limpar",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF4B5563)
                )
            }
        }
    }

    OutlinedTextField(
        value = answerText,
        onValueChange = onAnswerChange,
        modifier = Modifier.fillMaxWidth().height(150.dp).testTag("quiz_discursive_input"),
        placeholder = { Text("Escreva sua resposta detalhada aqui...", fontSize = 14.sp) },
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
