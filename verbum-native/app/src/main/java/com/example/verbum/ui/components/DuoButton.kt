package com.example.verbum.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.verbum.ui.theme.DuoBlue
import com.example.verbum.ui.theme.DuoBlueDark
import com.example.verbum.ui.theme.DuoGold
import com.example.verbum.ui.theme.DuoGoldDark
import com.example.verbum.ui.theme.DuoGreen
import com.example.verbum.ui.theme.DuoGreenDark
import com.example.verbum.ui.theme.DuoRed
import com.example.verbum.ui.theme.DuoRedDark

enum class DuoButtonStyle {
    PRIMARY, // Verde
    SECONDARY, // Azul
    GOLD, // Dourado
    DANGER, // Vermelho
    OUTLINE // Cinza
}

/**
 * Botão com relevo 3D tátil característico do estilo Duolingo.
 * Afunda suavemente quando pressionado para uma sensação nativa e lúdica.
 */
@Composable
fun DuoButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: DuoButtonStyle = DuoButtonStyle.PRIMARY,
    enabled: Boolean = true,
    height: Dp = 50.dp,
    icon: @Composable (() -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val (topColor, bottomColor, textColor) = when (style) {
        DuoButtonStyle.PRIMARY -> Triple(DuoGreen, DuoGreenDark, Color.White)
        DuoButtonStyle.SECONDARY -> Triple(DuoBlue, DuoBlueDark, Color.White)
        DuoButtonStyle.GOLD -> Triple(DuoGold, DuoGoldDark, Color(0xFF4A3400))
        DuoButtonStyle.DANGER -> Triple(DuoRed, DuoRedDark, Color.White)
        DuoButtonStyle.OUTLINE -> Triple(Color(0xFFE5E5E5), Color(0xFFAFAFAF), Color(0xFF4B4B4B))
    }

    val actualTop = if (enabled) topColor else Color(0xFFE5E5E5)
    val actualBottom = if (enabled) bottomColor else Color(0xFFAFAFAF)
    val actualText = if (enabled) textColor else Color(0xFFAFAFAF)

    val shadowHeight = 4.dp
    val pressOffset by animateDpAsState(
        targetValue = if (isPressed && enabled) shadowHeight else 0.dp,
        label = "btnPressOffset"
    )

    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height + shadowHeight)
    ) {
        // Camada de Sombra 3D (Base inferior)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .offset(y = shadowHeight)
                .background(color = actualBottom, shape = shape)
        )

        // Camada de Face Frontal (Pressionável)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .offset(y = pressOffset)
                .clip(shape)
                .background(color = actualTop)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    onClick = onClick
                )
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (icon != null) {
                    Box(modifier = Modifier.padding(end = 8.dp)) {
                        icon()
                    }
                }
                Text(
                    text = text.uppercase(),
                    color = actualText,
                    fontWeight = FontWeight.Black,
                    fontSize = 15.sp,
                    letterSpacing = 0.8.sp
                )
            }
        }
    }
}
