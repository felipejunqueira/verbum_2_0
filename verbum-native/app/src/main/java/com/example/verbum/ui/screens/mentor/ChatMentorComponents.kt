package com.example.verbum.ui.screens.mentor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.verbum.engine.ModelDownloadState
import com.example.verbum.model.ChatMessage
import com.example.verbum.ui.theme.DuoBlue
import com.example.verbum.ui.theme.DuoGold
import com.example.verbum.ui.theme.DuoGreen
import com.example.verbum.ui.theme.DuoRedDark

@Composable
internal fun MentorModelControlBar(
    downloadState: ModelDownloadState,
    hasActiveChallenge: Boolean,
    onStartChallenge: () -> Unit,
    onImportModelClick: () -> Unit,
    onDownloadDefaultClick: () -> Unit
) {
    val isDownloading = downloadState is ModelDownloadState.Downloading
    val downloadLabel = if (downloadState is ModelDownloadState.Downloading) {
        "⏳ Baixando ${downloadState.progressPercent}%"
    } else {
        "⬇️ Baixar Gemma 270M"
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                ActionPillChip(
                    label = if (hasActiveChallenge) "🎯 Novo Desafio" else "🎯 Desafio Discursivo",
                    bgColor = DuoGold.copy(alpha = 0.22f),
                    borderColor = DuoGold,
                    textColor = Color(0xFF7A4B00),
                    enabled = true,
                    onClick = onStartChallenge
                )
            }
            item {
                ActionPillChip(
                    label = "📂 Importar .task",
                    bgColor = DuoBlue.copy(alpha = 0.14f),
                    borderColor = DuoBlue,
                    textColor = DuoBlue,
                    enabled = !isDownloading,
                    onClick = onImportModelClick
                )
            }
            item {
                ActionPillChip(
                    label = downloadLabel,
                    bgColor = DuoGreen.copy(alpha = 0.14f),
                    borderColor = DuoGreen,
                    textColor = DuoGreen,
                    enabled = !isDownloading,
                    onClick = onDownloadDefaultClick
                )
            }
        }

        if (downloadState is ModelDownloadState.Downloading) {
            LinearProgressIndicator(
                progress = { (downloadState.progressPercent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = DuoGreen,
                trackColor = Color(0xFFE5E5E5)
            )
        } else if (downloadState is ModelDownloadState.Error) {
            Text(
                text = "⚠️ ${downloadState.message}",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = DuoRedDark,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
            )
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
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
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
                .clip(shape)
                .background(bgColor)
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .fillMaxWidth(if (isUser) 0.82f else 0.90f)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(text = message.text, color = textColor, fontSize = 14.sp, lineHeight = 20.sp)

                if (message.biblicalReferences.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        message.biblicalReferences.forEach { ref ->
                            Box(
                                modifier = Modifier
                                    .background(
                                        color = if (isUser) Color.White.copy(alpha = 0.2f) else DuoBlue.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "📖 $ref",
                                    color = if (isUser) Color.White else DuoBlue,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
