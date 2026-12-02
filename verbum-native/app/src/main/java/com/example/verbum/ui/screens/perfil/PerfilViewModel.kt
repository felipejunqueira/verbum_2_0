package com.example.verbum.ui.screens.perfil

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.verbum.VerbumApp
import com.example.verbum.data.ChatMentorRepository
import com.example.verbum.data.UserProgressRepository
import com.example.verbum.domain.ActiveDomainPack
import com.example.verbum.engine.DeviceMemoryProfile
import com.example.verbum.engine.HybridAiEngine
import com.example.verbum.engine.LiteRtModelSpec
import com.example.verbum.engine.ModelDownloadState
import com.example.verbum.engine.ModelFileManager
import com.example.verbum.engine.NeuroSymbolicMemoryManager
import com.example.verbum.model.Badge
import com.example.verbum.model.UserProgress
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class PerfilViewModel(
    private val progressRepository: UserProgressRepository = VerbumApp.progressRepository,
    private val chatMentorRepository: ChatMentorRepository = VerbumApp.chatMentorRepository,
    private val aiEngine: HybridAiEngine = VerbumApp.aiEngine
) : ViewModel() {

    val progress: StateFlow<UserProgress> = progressRepository.progress
    val nliStatusText: StateFlow<String> = chatMentorRepository.nliStatusText
    val nliDownloadState: StateFlow<ModelDownloadState> = chatMentorRepository.nliDownloadState
    val gemmaStatusText: StateFlow<String> = chatMentorRepository.modelStatusText
    val gemmaDownloadState: StateFlow<ModelDownloadState> = chatMentorRepository.downloadState
    val selectedLiteRtModel: StateFlow<LiteRtModelSpec> = chatMentorRepository.selectedLiteRtModel
    val hfAccessToken: StateFlow<String> = chatMentorRepository.hfAccessToken

    val graphNodeCount: Int
        get() = aiEngine.pipeline.knowledgeGraph.nodeCount

    val graphEdgeCount: Int
        get() = aiEngine.pipeline.knowledgeGraph.edgeCount

    val activeDomainName: String
        get() = ActiveDomainPack.current.displayName

    fun getBadges(): List<Badge> = progressRepository.getBadges()

    fun getMemoryProfile(context: Context): DeviceMemoryProfile =
        NeuroSymbolicMemoryManager.detectMemoryProfile(context)

    fun isModelSpecInstalled(context: Context, spec: LiteRtModelSpec): Boolean =
        ModelFileManager.isSpecInstalled(context, spec)

    fun refreshModelStatus() {
        chatMentorRepository.refreshModelStatus()
    }

    fun selectLiteRtModel(spec: LiteRtModelSpec) {
        chatMentorRepository.selectLiteRtModel(spec)
    }

    fun updateHfAccessToken(token: String) {
        chatMentorRepository.updateHfAccessToken(token)
    }

    fun downloadNliCrossEncoder() {
        if (nliDownloadState.value is ModelDownloadState.Downloading) return
        viewModelScope.launch {
            chatMentorRepository.downloadNliCrossEncoder()
        }
    }

    fun downloadSelectedLiteRtModel() {
        if (gemmaDownloadState.value is ModelDownloadState.Downloading) return
        viewModelScope.launch {
            chatMentorRepository.downloadSelectedLiteRtModel()
        }
    }

    fun downloadGemma270mModel() = downloadSelectedLiteRtModel()

    fun importModelUri(uri: Uri) {
        viewModelScope.launch {
            chatMentorRepository.importModelFromUri(uri)
        }
    }
}
