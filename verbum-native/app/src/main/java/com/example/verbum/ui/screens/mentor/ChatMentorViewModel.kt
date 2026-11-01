package com.example.verbum.ui.screens.mentor

import androidx.lifecycle.ViewModel
import com.example.verbum.data.ChatMentorRepository
import com.example.verbum.model.ChatMessage
import kotlinx.coroutines.flow.StateFlow

class ChatMentorViewModel(
    private val repository: ChatMentorRepository = ChatMentorRepository()
) : ViewModel() {

    val messages: StateFlow<List<ChatMessage>> = repository.messages
    val suggestedQuestions: List<String> = repository.suggestedQuestions

    fun sendMessage(text: String) {
        repository.sendUserMessage(text)
    }
}
