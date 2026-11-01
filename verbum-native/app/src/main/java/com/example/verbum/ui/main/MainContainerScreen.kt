package com.example.verbum.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.verbum.data.UserProgressRepository
import com.example.verbum.ui.components.VerbumBottomBar
import com.example.verbum.ui.components.VerbumTab
import com.example.verbum.ui.components.VerbumTopBar
import com.example.verbum.ui.screens.loja.LojaScreen
import com.example.verbum.ui.screens.mentor.ChatMentorScreen
import com.example.verbum.ui.screens.perfil.PerfilScreen
import com.example.verbum.ui.screens.trilha.TrilhaScreen

/**
 * Container principal do Verbum contendo a TopBar com vidas/streak/gemas/xp,
 * o BottomNavigation com as 4 abas, e o conteúdo de cada tela.
 */
@Composable
fun MainContainerScreen(
    onNavigateToQuiz: (String) -> Unit,
    modifier: Modifier = Modifier,
    progressRepository: UserProgressRepository = remember { UserProgressRepository() }
) {
    var selectedTab by remember { mutableStateOf(VerbumTab.TRILHA) }
    val progress by progressRepository.progress.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            VerbumTopBar(
                progress = progress,
                onHeartsClick = { selectedTab = VerbumTab.LOJA },
                onGemsClick = { selectedTab = VerbumTab.LOJA }
            )
        },
        bottomBar = {
            VerbumBottomBar(
                currentTab = selectedTab,
                onTabSelected = { selectedTab = it }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            when (selectedTab) {
                VerbumTab.TRILHA -> TrilhaScreen(
                    onStartLesson = onNavigateToQuiz
                )
                VerbumTab.MENTOR -> ChatMentorScreen()
                VerbumTab.PERFIL -> PerfilScreen()
                VerbumTab.LOJA -> LojaScreen()
            }
        }
    }
}
