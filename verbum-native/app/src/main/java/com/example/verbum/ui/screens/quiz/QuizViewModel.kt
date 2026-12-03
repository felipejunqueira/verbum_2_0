package com.example.verbum.ui.screens.quiz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.verbum.VerbumApp
import com.example.verbum.data.CurriculumRepository
import com.example.verbum.data.UserProgressRepository
import com.example.verbum.engine.HybridAiEngine
import com.example.verbum.engine.NliWarmupState
import com.example.verbum.model.DiscursiveQuestion
import com.example.verbum.model.EvaluationResult
import com.example.verbum.model.Lesson
import com.example.verbum.model.MultipleChoiceQuestion
import com.example.verbum.model.Question
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class QuizUiState(
    val lesson: Lesson? = null,
    val currentQuestionIndex: Int = 0,
    val hearts: Int = 5,
    val selectedMultipleChoiceOption: Int? = null,
    val discursiveAnswerText: String = "",
    val isEvaluating: Boolean = false,
    val evaluationResult: EvaluationResult? = null,
    val isAnswerSubmitted: Boolean = false,
    val isCurrentAnswerCorrect: Boolean = false,
    val isLessonCompleted: Boolean = false,
    val xpEarned: Int = 0,
    val gemsEarned: Int = 0,
    val isXRayMode: Boolean = false,
    val isBestOfNEnabled: Boolean = false,
    val isLlmAvailable: Boolean = false,
    val nliWarmupState: NliWarmupState = NliWarmupState.IDLE
) {
    val currentQuestion: Question?
        get() = lesson?.questions?.getOrNull(currentQuestionIndex)

    val progressFraction: Float
        get() {
            val total = lesson?.questions?.size ?: 1
            return if (total > 0) currentQuestionIndex.toFloat() / total else 0f
        }
}

class QuizViewModel(
    private val lessonId: String,
    private val curriculumRepository: CurriculumRepository = VerbumApp.curriculumRepository,
    private val progressRepository: UserProgressRepository = VerbumApp.progressRepository,
    private val aiEngine: HybridAiEngine = VerbumApp.aiEngine
) : ViewModel() {

    private val _uiState = MutableStateFlow(QuizUiState())
    val uiState: StateFlow<QuizUiState> = _uiState.asStateFlow()

    init {
        observeNliWarmup()
        loadLesson()
    }

    private fun observeNliWarmup() {
        viewModelScope.launch {
            aiEngine.nliWarmupState.collect { warmupState ->
                _uiState.update { it.copy(nliWarmupState = warmupState) }
            }
        }
    }

    private fun loadLesson() {
        val currentProgress = progressRepository.progress.value
        val lesson = curriculumRepository.getLessonById(lessonId, currentProgress.completedLessonIds)
        _uiState.update {
            it.copy(
                lesson = lesson,
                hearts = currentProgress.hearts,
                isLlmAvailable = aiEngine.pipeline.isModelReady
            )
        }
        if (lesson?.questions?.any { it is DiscursiveQuestion } == true) {
            aiEngine.triggerNliWarmUp(viewModelScope)
        }
    }

    fun toggleXRayMode() {
        _uiState.update { it.copy(isXRayMode = !it.isXRayMode) }
    }

    fun toggleBestOfN() {
        _uiState.update { it.copy(isBestOfNEnabled = !it.isBestOfNEnabled) }
    }

    fun selectQuestion(index: Int) {
        val lesson = _uiState.value.lesson ?: return
        if (index !in lesson.questions.indices) return
        if (index == _uiState.value.currentQuestionIndex) return
        _uiState.update {
            it.copy(
                currentQuestionIndex = index,
                selectedMultipleChoiceOption = null,
                discursiveAnswerText = "",
                isEvaluating = false,
                evaluationResult = null,
                isAnswerSubmitted = false,
                isCurrentAnswerCorrect = false
            )
        }
    }

    fun retryCurrentQuestion(clearText: Boolean = false) {
        _uiState.update { state ->
            state.copy(
                selectedMultipleChoiceOption = null,
                discursiveAnswerText = if (clearText) "" else state.discursiveAnswerText,
                isEvaluating = false,
                evaluationResult = null,
                isAnswerSubmitted = false,
                isCurrentAnswerCorrect = false
            )
        }
    }

    fun clearDiscursiveText() {
        if (_uiState.value.isAnswerSubmitted) return
        _uiState.update { it.copy(discursiveAnswerText = "") }
    }

    fun selectOption(optionIndex: Int) {
        if (_uiState.value.isAnswerSubmitted) return
        _uiState.update { it.copy(selectedMultipleChoiceOption = optionIndex) }
    }

    fun updateDiscursiveText(text: String) {
        if (_uiState.value.isAnswerSubmitted) return
        _uiState.update { it.copy(discursiveAnswerText = text) }
    }

    fun verifyAnswer() {
        val state = _uiState.value
        val question = state.currentQuestion ?: return

        when (question) {
            is MultipleChoiceQuestion -> {
                val selected = state.selectedMultipleChoiceOption ?: return
                val isCorrect = selected == question.correctOptionIndex

                if (!isCorrect) {
                    progressRepository.deductHeart()
                    _uiState.update { it.copy(hearts = progressRepository.progress.value.hearts) }
                }

                _uiState.update {
                    it.copy(
                        isAnswerSubmitted = true,
                        isCurrentAnswerCorrect = isCorrect
                    )
                }
            }

            is DiscursiveQuestion -> {
                val studentText = state.discursiveAnswerText.trim()
                if (studentText.isBlank()) return

                viewModelScope.launch {
                    _uiState.update { it.copy(isEvaluating = true) }

                    // Avaliação pela Matriz Híbrida Neuro-Simbólica (Busca Híbrida + PPR/Grafo + NLI + Best-of-N opcional)
                    val result = aiEngine.evaluateAnswer(
                        prompt = question.prompt,
                        studentAnswer = studentText,
                        concepts = question.rubricConcepts,
                        biblicalReference = question.biblicalReference,
                        enableBestOfNSurface = state.isBestOfNEnabled
                    )

                    if (!result.isPassed) {
                        progressRepository.deductHeart()
                    }

                    _uiState.update {
                        it.copy(
                            isEvaluating = false,
                            evaluationResult = result,
                            isAnswerSubmitted = true,
                            isCurrentAnswerCorrect = result.isPassed,
                            hearts = progressRepository.progress.value.hearts
                        )
                    }
                }
            }
        }
    }

    fun proceedToNextQuestion() {
        val state = _uiState.value
        val lesson = state.lesson ?: return
        val nextIndex = state.currentQuestionIndex + 1

        if (nextIndex < lesson.questions.size) {
            _uiState.update {
                it.copy(
                    currentQuestionIndex = nextIndex,
                    selectedMultipleChoiceOption = null,
                    discursiveAnswerText = "",
                    evaluationResult = null,
                    isAnswerSubmitted = false,
                    isCurrentAnswerCorrect = false
                )
            }
        } else {
            // Lição concluída com sucesso!
            progressRepository.completeLesson(lesson.id, lesson.xpReward, lesson.gemsReward)
            _uiState.update {
                it.copy(
                    isLessonCompleted = true,
                    xpEarned = lesson.xpReward,
                    gemsEarned = lesson.gemsReward
                )
            }
        }
    }
}
