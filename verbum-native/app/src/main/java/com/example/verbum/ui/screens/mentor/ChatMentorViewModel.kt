package com.example.verbum.ui.screens.mentor

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.verbum.VerbumApp
import com.example.verbum.data.ChatMentorRepository
import com.example.verbum.data.DiscursiveChallengeItem
import com.example.verbum.engine.LiteRtModelSpec
import com.example.verbum.engine.ModelDownloadState
import com.example.verbum.model.ChatMessage
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel do Mentor Bíblico Orbis-4 Offline com Desafio Discursivo e estado dos modelos locais.
 */
class ChatMentorViewModel(
    private val repository: ChatMentorRepository = VerbumApp.chatMentorRepository
) : ViewModel() {

    val messages: StateFlow<List<ChatMessage>> = repository.messages
    val isTyping: StateFlow<Boolean> = repository.isTyping
    val activeChallenge: StateFlow<DiscursiveChallengeItem?> = repository.activeChallenge
    val modelStatusText: StateFlow<String> = repository.modelStatusText
    val downloadState: StateFlow<ModelDownloadState> = repository.downloadState
    val nliDownloadState: StateFlow<ModelDownloadState> = repository.nliDownloadState
    val selectedLiteRtModel: StateFlow<LiteRtModelSpec> = repository.selectedLiteRtModel
    val hfAccessToken: StateFlow<String> = repository.hfAccessToken
    val suggestedQuestions: List<String> = repository.suggestedQuestions

    fun refreshModelStatus() {
        repository.refreshModelStatus()
    }

    fun sendMessage(text: String) {
        if (text.isBlank() || isTyping.value) return
        viewModelScope.launch {
            repository.sendUserMessageAsync(text)
        }
    }

    fun startDiscursiveChallenge() {
        repository.startDiscursiveChallenge()
    }

    fun importModelUri(uri: Uri) {
        viewModelScope.launch {
            repository.importModelFromUri(uri)
        }
    }

    fun selectLiteRtModel(spec: LiteRtModelSpec) {
        repository.selectLiteRtModel(spec)
    }

    fun updateHfAccessToken(token: String) {
        repository.updateHfAccessToken(token)
    }

    fun downloadSelectedLiteRtModel() {
        if (downloadState.value is ModelDownloadState.Downloading) return
        viewModelScope.launch {
            repository.downloadSelectedLiteRtModel()
        }
    }

    fun downloadDefaultModel() = downloadSelectedLiteRtModel()
}
