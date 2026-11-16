package com.example.verbum.ui.screens.perfil

import androidx.lifecycle.ViewModel
import com.example.verbum.VerbumApp
import com.example.verbum.data.UserProgressRepository
import com.example.verbum.model.Badge
import com.example.verbum.model.UserProgress
import kotlinx.coroutines.flow.StateFlow

class PerfilViewModel(
    private val progressRepository: UserProgressRepository = VerbumApp.progressRepository
) : ViewModel() {

    val progress: StateFlow<UserProgress> = progressRepository.progress

    fun getBadges(): List<Badge> = progressRepository.getBadges()
}
