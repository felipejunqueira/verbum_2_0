package com.example.verbum.ui.screens.mentor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.verbum.model.ChatMessage
import com.example.verbum.ui.theme.DuoBlue
import com.example.verbum.ui.theme.DuoGold

@Composable
internal fun MentorModelControlBar(
    hasActiveChallenge: Boolean,
    hasAnyNeuralModel: Boolean,
    onStartChallenge: () -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item {
            ActionPillChip(
                label = if (hasActiveChallenge) "🎯 Novo Desafio" else "🎯 Desafio Discursivo",
                bgColor = DuoGold.copy(alpha = 0.22f),
                borderColor = DuoGold,
                textColor = Color(0xFF7A4B00),
                enabled = true,
                modifier = Modifier.testTag("mentor_challenge_button"),
                onClick = onStartChallenge
            )
        }
        if (!hasAnyNeuralModel) {
            item {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(DuoBlue.copy(alpha = 0.09f))
                        .border(1.dp, DuoBlue.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 11.dp, vertical = 6.dp)
                        .testTag("mentor_ai_profile_pill")
                ) {
                    Text(
                        text = "⚙️ IA no Perfil",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DuoBlue
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionPillChip(
    label: String,
    bgColor: Color,
    borderColor: Color,
    textColor: Color,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .border(1.dp, borderColor.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(text = label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = textColor)
    }
}

@Composable
internal fun MentorTypingBubble() {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFFF4F6F8))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = DuoBlue)
        Text(
            text = "Elias está analisando...",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF555555)
        )
    }
}

@Composable
internal fun ChatMessageBubble(message: ChatMessage) {
    val isUser = message.isFromUser
    val alignment = if (isUser) Alignment.End else Alignment.Start
    val bgColor = if (isUser) DuoBlue else Color(0xFFF4F6F8)
    val textColor = if (isUser) Color.White else Color(0xFF2C2C2C)
    val shape = if (isUser) {
        RoundedCornerShape(topStart = 18.dp, topEnd = 4.dp, bottomStart = 18.dp, bottomEnd = 18.dp)
    } else {
        RoundedCornerShape(topStart = 4.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 18.dp)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(if (isUser) 0.82f else 0.90f)
                .clip(shape)
                .background(bgColor)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(text = message.text, color = textColor, fontSize = 14.sp, lineHeight = 20.sp)

                if (message.biblicalReferences.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        message.biblicalReferences.forEach { ref ->
                            Box(
                                modifier = Modifier
                                    .background(
                                        color = if (isUser) Color.White.copy(alpha = 0.2f) else DuoBlue.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "📖 $ref",
                                    color = if (isUser) Color.White else DuoBlue,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
