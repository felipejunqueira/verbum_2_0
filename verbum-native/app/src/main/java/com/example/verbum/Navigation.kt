package com.example.verbum

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.example.verbum.ui.main.MainContainerScreen
import com.example.verbum.ui.screens.quiz.QuizScreen

@Composable
fun MainNavigation() {
    val backStack = rememberNavBackStack(MainScreenRoute)

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryProvider = entryProvider {
            entry<MainScreenRoute> {
                MainContainerScreen(
                    onNavigateToQuiz = { lessonId ->
                        backStack.add(QuizRoute(lessonId))
                    }
                )
            }
            entry<QuizRoute> { route ->
                QuizScreen(
                    lessonId = route.lessonId,
                    onBack = { backStack.removeLastOrNull() }
                )
            }
        }
    )
}
