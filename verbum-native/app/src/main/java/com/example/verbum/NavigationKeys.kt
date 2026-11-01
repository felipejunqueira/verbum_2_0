package com.example.verbum

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * Rota principal com barra de navegação inferior (Trilha, Mentor, Perfil, Loja).
 */
@Serializable
data object MainScreenRoute : NavKey

/**
 * Rota de exercício/quiz em tela cheia para uma lição específica.
 */
@Serializable
data class QuizRoute(val lessonId: String) : NavKey
