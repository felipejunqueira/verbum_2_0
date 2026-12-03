package com.example.verbum.ui.main

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.example.verbum.ui.theme.VerbumTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Testes instrumentados de UI para [MainContainerScreen]. */
class MainScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setup() {
        composeTestRule.setContent {
            VerbumTheme {
                MainContainerScreen(onNavigateToQuiz = {})
            }
        }
    }

    @Test
    fun mainContainer_rendersBomSamaritanoLabDanielUnitAndBottomTabs() {
        composeTestRule.onNodeWithText("🧠 Laboratório Discursivo").assertExists()
        composeTestRule.onNodeWithText("Pacote ativo: Parábola do Bom Samaritano (Lucas 10:25-37)").assertExists()
        composeTestRule.onNodeWithText("Unidade 1: Daniel", ignoreCase = true).assertExists()
        composeTestRule.onNodeWithText("Trilha").assertExists()
        composeTestRule.onNodeWithText("Mentor IA").assertExists()
    }
}
