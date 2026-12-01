package com.example.verbum.ui.screens.mentor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.verbum.engine.ModelDownloadState
import com.example.verbum.ui.theme.DuoBlue
import com.example.verbum.ui.theme.DuoBlueLight
import com.example.verbum.ui.theme.DuoGreen

/**
 * Tela de Chat com o Mentor Bíblico Elias Orbis-4 (Grafo + RAG + NLI + Gemma On-Device).
 */
@Composable
fun ChatMentorScreen(
    modifier: Modifier = Modifier,
    viewModel: ChatMentorViewModel = viewModel()
) {
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val isTyping by viewModel.isTyping.collectAsStateWithLifecycle()
    val activeChallenge by viewModel.activeChallenge.collectAsStateWithLifecycle()
    val modelStatusText by viewModel.modelStatusText.collectAsStateWithLifecycle()
    val downloadState by viewModel.downloadState.collectAsStateWithLifecycle()
    val nliDownloadState by viewModel.nliDownloadState.collectAsStateWithLifecycle()

    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(Unit) {
        viewModel.refreshModelStatus()
    }

    LaunchedEffect(messages.size, isTyping) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    val llmReady = downloadState is ModelDownloadState.Ready ||
        modelStatusText.contains("Neural", ignoreCase = true) ||
        modelStatusText.contains("On-Device", ignoreCase = true)
    val nliReady = nliDownloadState is ModelDownloadState.Ready
    val hasAnyNeuralModel = llmReady || nliReady

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(DuoBlue.copy(alpha = 0.08f))
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(DuoBlueLight),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "🤖", fontSize = 24.sp)
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Elias, Mentor Bíblico Orbis-4",
                    fontWeight = FontWeight.Black,
                    fontSize = 16.sp,
                    color = Color(0xFF2C2C2C)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (llmReady) DuoGreen else DuoBlue)
                    )
                    Text(
                        text = modelStatusText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (llmReady) DuoGreen else DuoBlue,
                        modifier = Modifier.testTag("mentor_status_text")
                    )
                }
            }
        }

        MentorModelControlBar(
            hasActiveChallenge = activeChallenge != null,
            hasAnyNeuralModel = hasAnyNeuralModel,
            onStartChallenge = { viewModel.startDiscursiveChallenge() }
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(viewModel.suggestedQuestions) { question ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFF2F2F2))
                        .border(1.dp, Color(0xFFE0E0E0), RoundedCornerShape(16.dp))
                        .clickable(enabled = !isTyping) { viewModel.sendMessage(question) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = question,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF4B4B4B)
                    )
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                ChatMessageBubble(message = msg)
            }
            if (isTyping) {
                item(key = "typing_indicator") {
                    MentorTypingBubble()
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                modifier = Modifier
                    .weight(1f)
                    .testTag("mentor_chat_input"),
                placeholder = {
                    val hint = if (activeChallenge != null) {
                        "Responda ao Desafio Discursivo para correção Orbis-4..."
                    } else {
                        "Pergunte sobre qualquer tema bíblico..."
                    }
                    Text(hint, fontSize = 13.sp)
                },
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DuoBlue,
                    unfocusedBorderColor = Color(0xFFE5E5E5)
                ),
                maxLines = 3
            )

            val canSend = inputText.isNotBlank() && !isTyping
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (canSend) DuoBlue else Color(0xFFE0E0E0))
                    .clickable(
                        enabled = canSend,
                        onClick = {
                            viewModel.sendMessage(inputText)
                            inputText = ""
                        }
                    )
                    .testTag("mentor_send_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "➤", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}
