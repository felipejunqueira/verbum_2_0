package com.example.verbum.ui.screens.loja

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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.verbum.model.ShopItem
import com.example.verbum.ui.components.DuoButton
import com.example.verbum.ui.components.DuoButtonStyle
import com.example.verbum.ui.theme.DuoBlue
import com.example.verbum.ui.theme.DuoGold
import com.example.verbum.ui.theme.DuoGreen

/**
 * Loja oficial do Verbum 2.0 (Duolingo infanto-juvenil bíblico).
 */
@Composable
fun LojaScreen(
    modifier: Modifier = Modifier,
    viewModel: LojaViewModel = viewModel()
) {
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val purchaseMessage by viewModel.purchaseMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(purchaseMessage) {
        purchaseMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearPurchaseMessage()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 90.dp)
        ) {
            // Header da Loja com Saldo de Gemas
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFE1F5FE))
                        .statusBarsPadding()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "💎",
                        fontSize = 44.sp
                    )
                    Text(
                        text = "${progress.gems} Gemas",
                        fontWeight = FontWeight.Black,
                        fontSize = 26.sp,
                        color = DuoBlue
                    )
                    Text(
                        text = "Troque suas gemas por recursos sagrados e vidas!",
                        fontSize = 13.sp,
                        color = Color(0xFF0277BD),
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            // Título da Seção
            item {
                Text(
                    text = "RECURSOS E ITENS",
                    fontWeight = FontWeight.Black,
                    fontSize = 13.sp,
                    color = Color(0xFF777777),
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 8.dp)
                )
            }

            // Lista de Itens da Loja
            items(viewModel.shopItems, key = { it.id }) { item ->
                ShopItemRow(
                    item = item,
                    userGems = progress.gems,
                    onBuy = { viewModel.buyItem(item) }
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun ShopItemRow(
    item: ShopItem,
    userGems: Int,
    onBuy: () -> Unit
) {
    val canAfford = userGems >= item.priceInGems

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .background(Color.White, shape = RoundedCornerShape(16.dp))
            .border(1.5.dp, Color(0xFFE5E5E5), shape = RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Color(0xFFF7F7F7)),
            contentAlignment = Alignment.Center
        ) {
            Text(text = item.iconEmoji, fontSize = 26.sp)
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                fontWeight = FontWeight.Black,
                fontSize = 15.sp,
                color = Color(0xFF2C2C2C)
            )
            Text(
                text = item.description,
                fontSize = 12.sp,
                color = Color(0xFF6B6B6B),
                lineHeight = 16.sp,
                modifier = Modifier.padding(top = 2.dp)
            )
        }

        Box(modifier = Modifier.size(width = 90.dp, height = 44.dp)) {
            DuoButton(
                text = "${item.priceInGems} 💎",
                style = if (canAfford) DuoButtonStyle.GOLD else DuoButtonStyle.OUTLINE,
                enabled = canAfford,
                height = 38.dp,
                onClick = onBuy
            )
        }
    }
}
