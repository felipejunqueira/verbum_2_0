package com.example.verbum.ui.screens.perfil

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.verbum.model.Badge
import com.example.verbum.ui.theme.DuoBlue
import com.example.verbum.ui.theme.DuoGold
import com.example.verbum.ui.theme.DuoGreen

/**
 * Tela de Perfil do Estudante Bíblico com Estatísticas e Conquistas.
 */
@Composable
fun PerfilScreen(
    modifier: Modifier = Modifier,
    viewModel: PerfilViewModel = viewModel()
) {
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val badges = viewModel.getBadges()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 90.dp)
    ) {
        // Cabeçalho do Perfil
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(90.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE8F5E9))
                        .border(3.dp, DuoGreen, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "👑", fontSize = 48.sp)
                }

                Text(
                    text = "Pesquisador Bíblico",
                    fontWeight = FontWeight.Black,
                    fontSize = 22.sp,
                    color = Color(0xFF2C2C2C),
                    modifier = Modifier.padding(top = 12.dp)
                )

                Text(
                    text = "Membro desde Outubro de 2026",
                    fontSize = 13.sp,
                    color = Color(0xFF777777),
                    modifier = Modifier.padding(top = 2.dp)
                )

                Box(
                    modifier = Modifier
                        .padding(top = 10.dp)
                        .background(DuoGold.copy(alpha = 0.2f), shape = RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "🏆 ${progress.league}",
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp,
                        color = Color(0xFFB57000)
                    )
                }
            }
        }

        // Grade de Estatísticas
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = "ESTATÍSTICAS",
                    fontWeight = FontWeight.Black,
                    fontSize = 13.sp,
                    color = Color(0xFF777777),
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(start = 4.dp, bottom = 10.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatBox(
                        emoji = "🔥",
                        value = "${progress.streakDays}",
                        label = "Dias de Ofensiva",
                        color = Color(0xFFFF9600),
                        modifier = Modifier.weight(1f)
                    )
                    StatBox(
                        emoji = "⭐",
                        value = "${progress.totalXp}",
                        label = "Total de XP",
                        color = DuoGold,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatBox(
                        emoji = "📚",
                        value = "${progress.completedLessonIds.size}",
                        label = "Lições Concluídas",
                        color = DuoGreen,
                        modifier = Modifier.weight(1f)
                    )
                    StatBox(
                        emoji = "💎",
                        value = "${progress.gems}",
                        label = "Gemas Obtidas",
                        color = DuoBlue,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Conquistas Proféticas (Badges)
        item {
            Text(
                text = "CONQUISTAS PROFÉTICAS",
                fontWeight = FontWeight.Black,
                fontSize = 13.sp,
                color = Color(0xFF777777),
                letterSpacing = 1.sp,
                modifier = Modifier.padding(start = 20.dp, top = 24.dp, bottom = 10.dp)
            )
        }

        items(badges, key = { it.id }) { badge ->
            BadgeRow(badge = badge)
        }
    }
}

@Composable
private fun StatBox(
    emoji: String,
    value: String,
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(Color.White, shape = RoundedCornerShape(16.dp))
            .border(1.5.dp, Color(0xFFE5E5E5), shape = RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = emoji, fontSize = 26.sp)
            Column {
                Text(
                    text = value,
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp,
                    color = color
                )
                Text(
                    text = label,
                    fontSize = 11.sp,
                    color = Color(0xFF777777)
                )
            }
        }
    }
}

@Composable
private fun BadgeRow(badge: Badge) {
    val isUnlocked = badge.isUnlocked
    val bgColor = if (isUnlocked) Color.White else Color(0xFFF9F9F9)
    val borderColor = if (isUnlocked) DuoGold.copy(alpha = 0.5f) else Color(0xFFE5E5E5)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .background(bgColor, shape = RoundedCornerShape(16.dp))
            .border(1.5.dp, borderColor, shape = RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(if (isUnlocked) Color(0xFFFFF7D6) else Color(0xFFEEEEEE)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isUnlocked) badge.iconEmoji else "🔒",
                fontSize = 28.sp
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = badge.title,
                fontWeight = FontWeight.Black,
                fontSize = 15.sp,
                color = if (isUnlocked) Color(0xFF2C2C2C) else Color(0xFFAFAFAF)
            )
            Text(
                text = badge.description,
                fontSize = 12.sp,
                color = if (isUnlocked) Color(0xFF555555) else Color(0xFFAFAFAF),
                lineHeight = 16.sp,
                modifier = Modifier.padding(top = 2.dp)
            )
            if (isUnlocked && badge.unlockedAt != null) {
                Text(
                    text = "Desbloqueado: ${badge.unlockedAt}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = DuoGreen,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}
