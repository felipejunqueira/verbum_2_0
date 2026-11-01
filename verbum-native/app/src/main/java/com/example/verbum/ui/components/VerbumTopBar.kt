package com.example.verbum.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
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
import com.example.verbum.model.UserProgress
import com.example.verbum.ui.theme.DuoBlue
import com.example.verbum.ui.theme.DuoGold
import com.example.verbum.ui.theme.DuoRed

/**
 * TopBar superior lúdica com status de Vidas, Streak, Gemas e XP.
 */
@Composable
fun VerbumTopBar(
    progress: UserProgress,
    modifier: Modifier = Modifier,
    onHeartsClick: (() -> Unit)? = null,
    onGemsClick: (() -> Unit)? = null
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Ofensiva / Streak (🔥)
            StatPill(
                emoji = "🔥",
                value = "${progress.streakDays}",
                color = Color(0xFFFF9600),
                modifier = Modifier
            )

            // Gemas / Diamantes (💎)
            StatPill(
                emoji = "💎",
                value = "${progress.gems}",
                color = DuoBlue,
                modifier = Modifier
            )

            // Total de XP (⭐)
            StatPill(
                emoji = "⭐",
                value = "${progress.totalXp}",
                color = DuoGold,
                modifier = Modifier
            )

            // Vidas / Corações (❤️)
            StatPill(
                emoji = "❤️",
                value = if (progress.hasInfiniteHearts) "∞" else "${progress.hearts}",
                color = DuoRed,
                modifier = Modifier
            )
        }
    }
}

@Composable
private fun StatPill(
    emoji: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = emoji,
            fontSize = 18.sp
        )
        Text(
            text = value,
            fontWeight = FontWeight.Black,
            fontSize = 15.sp,
            color = color
        )
    }
}
