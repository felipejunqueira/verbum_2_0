package com.example.verbum.ui.screens.trilha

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.verbum.data.CurriculumRepository
import com.example.verbum.domain.ActiveDomainPack
import com.example.verbum.model.Lesson
import com.example.verbum.model.LessonStatus
import com.example.verbum.model.PropheticUnit
import com.example.verbum.ui.components.DuoButton
import com.example.verbum.ui.components.DuoButtonStyle
import com.example.verbum.ui.components.PathNode
import com.example.verbum.ui.theme.DuoBlue
import com.example.verbum.ui.theme.DuoBlueDark
import com.example.verbum.ui.theme.DuoBlueLight
import com.example.verbum.ui.theme.DuoGreenDark

/**
 * Trilha Interativa do Verbum com destaque para o Laboratório Discursivo e caminho em serpentina.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrilhaScreen(
    onStartLesson: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TrilhaViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 90.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "discursive_lab_card") {
                DiscursiveLabCard(
                    onStartLab = { onStartLesson(CurriculumRepository.DISCURSIVE_LAB_LESSON_ID) }
                )
            }

            uiState.units.forEach { unit ->
                // Banner Cabeçalho da Unidade Profética
                item(key = "unit_header_${unit.id}") {
                    UnitHeaderBanner(unit = unit)
                }

                // Nós da Lição no caminho em serpentina (S-Curve)
                itemsIndexed(unit.lessons, key = { _, lesson -> lesson.id }) { index, lesson ->
                    val xOffset = when (index % 4) {
                        0 -> 0.dp
                        1 -> 48.dp
                        2 -> 0.dp
                        3 -> (-48).dp
                        else -> 0.dp
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        PathNode(
                            lesson = lesson,
                            onClick = { viewModel.onLessonClick(lesson) },
                            modifier = Modifier.offset(x = xOffset)
                        )
                    }
                }
            }
        }

        // Modal de Prévia e Início da Lição
        uiState.selectedLessonForPreview?.let { lesson ->
            ModalBottomSheet(
                onDismissRequest = { viewModel.dismissLessonPreview() },
                sheetState = sheetState,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                LessonPreviewSheetContent(
                    lesson = lesson,
                    onStart = {
                        viewModel.dismissLessonPreview()
                        onStartLesson(lesson.id)
                    }
                )
            }
        }
    }
}

@Composable
private fun DiscursiveLabCard(onStartLab: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp)
            .testTag("trilha_discursive_lab_card")
            .background(DuoBlueLight.copy(alpha = 0.7f), shape = RoundedCornerShape(20.dp))
            .border(1.5.dp, DuoBlue.copy(alpha = 0.55f), shape = RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "🧠 Laboratório Discursivo",
                fontWeight = FontWeight.Black,
                fontSize = 18.sp,
                color = DuoBlueDark
            )
            Box(
                modifier = Modifier
                    .background(DuoBlue, shape = RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "NLI + GRAFO",
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 10.sp
                )
            }
        }

        Text(
            text = "Pacote ativo: ${ActiveDomainPack.current.displayName}",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = DuoBlueDark
        )

        Text(
            text = "Pratique respostas abertas avaliadas por Cross-Encoder NLI + Grafo de Conhecimento, com nota 0–10 e micro-feedback em 2–3 linhas.",
            fontSize = 13.sp,
            lineHeight = 18.sp,
            color = Color(0xFF23455B)
        )

        DuoButton(
            text = "Praticar Discursivas",
            style = DuoButtonStyle.SECONDARY,
            height = 46.dp,
            onClick = onStartLab,
            modifier = Modifier
                .testTag("trilha_discursive_lab_button")
                .semantics { onClick { onStartLab(); true } }
        )
    }
}

@Composable
private fun UnitHeaderBanner(unit: PropheticUnit) {
    val bannerColor = Color(unit.colorHex)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .background(bannerColor, shape = RoundedCornerShape(20.dp))
            .padding(18.dp)
    ) {
        Text(
            text = unit.title.uppercase(),
            color = Color.White.copy(alpha = 0.85f),
            fontWeight = FontWeight.Black,
            fontSize = 12.sp,
            letterSpacing = 1.sp
        )
        Text(
            text = unit.themeSubtitle,
            color = Color.White,
            fontWeight = FontWeight.Black,
            fontSize = 18.sp,
            modifier = Modifier.padding(top = 2.dp)
        )
        Text(
            text = unit.description,
            color = Color.White.copy(alpha = 0.95f),
            fontSize = 13.sp,
            lineHeight = 18.sp,
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}

@Composable
private fun LessonPreviewSheetContent(
    lesson: Lesson,
    onStart: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(text = lesson.iconEmoji, fontSize = 48.sp)
        Text(
            text = lesson.title,
            fontWeight = FontWeight.Black,
            fontSize = 22.sp,
            color = Color(0xFF2C2C2C)
        )
        Text(
            text = lesson.subtitle,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = DuoGreenDark
        )
        Text(
            text = "Referência Bíblica: ${lesson.biblicalReference}",
            fontSize = 13.sp,
            color = Color(0xFF6B6B6B)
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = "⭐", fontSize = 16.sp)
                Text(
                    text = " +${lesson.xpReward} XP",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color(0xFF4B4B4B)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = "💎", fontSize = 16.sp)
                Text(
                    text = " +${lesson.gemsReward} Gemas",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color(0xFF4B4B4B)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        DuoButton(
            text = if (lesson.status == LessonStatus.COMPLETED) "Revisar Lição" else "Começar",
            style = DuoButtonStyle.PRIMARY,
            onClick = onStart
        )
    }
}
