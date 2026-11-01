package com.example.verbum.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.verbum.model.Lesson
import com.example.verbum.model.LessonStatus
import com.example.verbum.ui.theme.DuoGold
import com.example.verbum.ui.theme.DuoGoldDark
import com.example.verbum.ui.theme.DuoGreen
import com.example.verbum.ui.theme.DuoGreenDark

/**
 * Nó interativo de lição no mapa em serpentina no estilo Duolingo.
 */
@Composable
fun PathNode(
    lesson: Lesson,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }

    val infiniteTransition = rememberInfiniteTransition(label = "pulseTransition")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val nodeSize = 78.dp
    val shadowOffset = 6.dp

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Balão Tooltip flutuante no nó Atual
        if (lesson.status == LessonStatus.AVAILABLE) {
            Box(
                modifier = Modifier
                    .offset(y = (-6).dp)
                    .background(DuoGreen, shape = RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "COMEÇAR!",
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 12.sp,
                    letterSpacing = 0.5.sp
                )
            }
        }

        Box(
            modifier = Modifier.size(nodeSize + shadowOffset),
            contentAlignment = Alignment.Center
        ) {
            // Anel de pulsação suave em volta do nó ativo
            if (lesson.status == LessonStatus.AVAILABLE) {
                Box(
                    modifier = Modifier
                        .size(nodeSize + 16.dp)
                        .scale(pulseScale)
                        .background(DuoGreen.copy(alpha = 0.25f), shape = CircleShape)
                )
            }

            // Sombra 3D inferior
            val shadowColor = when (lesson.status) {
                LessonStatus.COMPLETED -> DuoGoldDark
                LessonStatus.AVAILABLE -> DuoGreenDark
                LessonStatus.LOCKED -> Color(0xFFAFAFAF)
            }

            Box(
                modifier = Modifier
                    .size(nodeSize)
                    .offset(y = shadowOffset)
                    .background(shadowColor, shape = CircleShape)
            )

            // Círculo principal superior
            val mainColor = when (lesson.status) {
                LessonStatus.COMPLETED -> DuoGold
                LessonStatus.AVAILABLE -> DuoGreen
                LessonStatus.LOCKED -> Color(0xFFE5E5E5)
            }

            Box(
                modifier = Modifier
                    .size(nodeSize)
                    .clip(CircleShape)
                    .background(mainColor)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        enabled = lesson.status != LessonStatus.LOCKED,
                        onClick = onClick
                    ),
                contentAlignment = Alignment.Center
            ) {
                when (lesson.status) {
                    LessonStatus.COMPLETED -> {
                        Text(
                            text = "⭐",
                            fontSize = 32.sp
                        )
                    }
                    LessonStatus.AVAILABLE -> {
                        Text(
                            text = lesson.iconEmoji,
                            fontSize = 34.sp
                        )
                    }
                    LessonStatus.LOCKED -> {
                        Text(
                            text = "🔒",
                            fontSize = 26.sp
                        )
                    }
                }
            }
        }

        // Título compacto da lição
        Text(
            text = lesson.title,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = if (lesson.status == LessonStatus.LOCKED) Color(0xFFAFAFAF) else Color(0xFF3C3C3C),
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}
