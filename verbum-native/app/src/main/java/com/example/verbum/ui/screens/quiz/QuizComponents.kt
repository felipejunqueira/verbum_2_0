package com.example.verbum.ui.screens.quiz

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.verbum.ui.components.DuoButton
import com.example.verbum.ui.components.DuoButtonStyle
import com.example.verbum.ui.theme.DuoBlue
import com.example.verbum.ui.theme.DuoGold
import com.example.verbum.ui.theme.DuoGreen
import com.example.verbum.ui.theme.DuoGreenLight

@Composable
internal fun MultipleChoiceOptionCard(
    text: String,
    index: Int,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val borderColor = if (isSelected) DuoGreen else Color(0xFFE5E5E5)
    val bgColor = if (isSelected) DuoGreenLight.copy(alpha = 0.5f) else Color.White
    val bottomBorderColor = if (isSelected) DuoGreen else Color(0xFFD0D0D0)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(bottomBorderColor)
            .padding(bottom = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(2.dp, borderColor, shape = RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .border(2.dp, if (isSelected) DuoGreen else Color(0xFFAFAFAF), CircleShape)
                    .background(if (isSelected) DuoGreen else Color.Transparent),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Text(text = "✔", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Black)
                } else {
                    Text(
                        text = "${('A' + index)}",
                        color = Color(0xFF777777),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = text,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) Color(0xFF1E4000) else Color(0xFF3C3C3C)
            )
        }
    }
}

@Composable
internal fun LessonCompletedCelebrationView(
    xp: Int,
    gems: Int,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(text = "🎉", fontSize = 72.sp)
        Text(
            text = "Lição Concluída!",
            fontWeight = FontWeight.Black,
            fontSize = 26.sp,
            color = DuoGreen,
            modifier = Modifier.padding(top = 16.dp)
        )
        Text(
            text = "Você avançou na revelação da profecia bíblica!",
            fontSize = 15.sp,
            color = Color(0xFF555555),
            modifier = Modifier.padding(top = 8.dp, bottom = 28.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(8.dp)
                    .background(Color(0xFFFFF7D6), shape = RoundedCornerShape(16.dp))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "⭐", fontSize = 28.sp)
                Text(text = "TOTAL XP", fontWeight = FontWeight.Black, fontSize = 12.sp, color = Color(0xFF8A5A00))
                Text(text = "+$xp", fontWeight = FontWeight.Black, fontSize = 22.sp, color = DuoGold)
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(8.dp)
                    .background(Color(0xFFE1F5FE), shape = RoundedCornerShape(16.dp))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "💎", fontSize = 28.sp)
                Text(text = "GEMAS", fontWeight = FontWeight.Black, fontSize = 12.sp, color = Color(0xFF0277BD))
                Text(text = "+$gems", fontWeight = FontWeight.Black, fontSize = 22.sp, color = DuoBlue)
            }
        }

        Spacer(modifier = Modifier.height(36.dp))

        DuoButton(text = "Continuar", style = DuoButtonStyle.PRIMARY, onClick = onFinish)
    }
}
