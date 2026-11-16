package com.example.verbum.ui.screens.trilha

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.verbum.VerbumApp
import com.example.verbum.data.CurriculumRepository
import com.example.verbum.data.UserProgressRepository
import com.example.verbum.model.Lesson
import com.example.verbum.model.PropheticUnit
import com.example.verbum.model.UserProgress
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class TrilhaUiState(
    val units: List<PropheticUnit> = emptyList(),
    val progress: UserProgress = UserProgress(),
    val selectedLessonForPreview: Lesson? = null
)

class TrilhaViewModel(
    private val curriculumRepository: CurriculumRepository = VerbumApp.curriculumRepository,
    private val progressRepository: UserProgressRepository = VerbumApp.progressRepository
) : ViewModel() {

    private val _selectedLesson = MutableStateFlow<Lesson?>(null)

    val uiState: StateFlow<TrilhaUiState> = combine(
        progressRepository.progress,
        _selectedLesson
    ) { progress, selectedLesson ->
        val units = curriculumRepository.getUnits(progress.completedLessonIds)
        TrilhaUiState(
            units = units,
            progress = progress,
            selectedLessonForPreview = selectedLesson
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TrilhaUiState()
    )

    fun onLessonClick(lesson: Lesson) {
        _selectedLesson.value = lesson
    }

    fun dismissLessonPreview() {
        _selectedLesson.value = null
    }
}
