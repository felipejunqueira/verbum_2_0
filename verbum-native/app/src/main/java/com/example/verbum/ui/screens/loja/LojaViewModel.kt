package com.example.verbum.ui.screens.loja

import androidx.lifecycle.ViewModel
import com.example.verbum.VerbumApp
import com.example.verbum.data.UserProgressRepository
import com.example.verbum.model.ShopItem
import com.example.verbum.model.UserProgress
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class LojaViewModel(
    private val progressRepository: UserProgressRepository = VerbumApp.progressRepository
) : ViewModel() {

    val progress: StateFlow<UserProgress> = progressRepository.progress
    val shopItems: List<ShopItem> = progressRepository.getShopItems()

    private val _purchaseMessage = MutableStateFlow<String?>(null)
    val purchaseMessage: StateFlow<String?> = _purchaseMessage.asStateFlow()

    fun buyItem(item: ShopItem) {
        val success = progressRepository.buyShopItem(item)
        if (success) {
            _purchaseMessage.value = "Você adquiriu ${item.title}! 🎉"
        } else {
            _purchaseMessage.value = "Gemas insuficientes para adquirir ${item.title}. Complete mais lições! 💎"
        }
    }

    fun clearPurchaseMessage() {
        _purchaseMessage.value = null
    }
}
