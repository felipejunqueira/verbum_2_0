package com.example.verbum.ui.screens.perfil

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.verbum.engine.*
import com.example.verbum.model.Badge
import com.example.verbum.ui.components.*
import com.example.verbum.ui.theme.*
import java.util.Locale

/** Tela de Perfil do Estudante Bíblico com Estatísticas, Gestão de IA Local e Conquistas. */
@Composable
fun PerfilScreen(modifier: Modifier = Modifier, viewModel: PerfilViewModel = viewModel()) {
    val context = LocalContext.current
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val nliStatus by viewModel.nliStatusText.collectAsStateWithLifecycle()
    val nliDownloadState by viewModel.nliDownloadState.collectAsStateWithLifecycle()
    val gemmaStatus by viewModel.gemmaStatusText.collectAsStateWithLifecycle()
    val gemmaDownloadState by viewModel.gemmaDownloadState.collectAsStateWithLifecycle()
    val selectedLiteRtModel by viewModel.selectedLiteRtModel.collectAsStateWithLifecycle()
    val hfAccessToken by viewModel.hfAccessToken.collectAsStateWithLifecycle()
    val badges = viewModel.getBadges()
    val memoryProfile = remember(context) { viewModel.getMemoryProfile(context) }
    var refreshTick by remember { mutableIntStateOf(0) }
    val installedSpecIds = remember(gemmaDownloadState, selectedLiteRtModel, refreshTick) {
        LiteRtModelSpec.entries.filter { viewModel.isModelSpecInstalled(context, it) }.map { it.id }.toSet()
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.importModelUri(it) }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshModelStatus()
        refreshTick++
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 90.dp)
    ) {
        item {
            Column(modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier.size(90.dp).clip(CircleShape).background(Color(0xFFE8F5E9)).border(3.dp, DuoGreen, CircleShape),
                    contentAlignment = Alignment.Center
                ) { Text("👑", fontSize = 48.sp) }
                Text("Pesquisador Bíblico", fontWeight = FontWeight.Black, fontSize = 22.sp, color = Color(0xFF2C2C2C), modifier = Modifier.padding(top = 12.dp))
                Text("Membro desde Outubro de 2026", fontSize = 13.sp, color = Color(0xFF777777), modifier = Modifier.padding(top = 2.dp))
                Box(modifier = Modifier.padding(top = 10.dp).background(DuoGold.copy(alpha = 0.2f), RoundedCornerShape(12.dp)).padding(horizontal = 14.dp, vertical = 6.dp)) {
                    Text("🏆 ${progress.league}", fontWeight = FontWeight.Black, fontSize = 13.sp, color = Color(0xFFB57000))
                }
            }
        }
        item {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                SectionLabel("ESTATÍSTICAS", Modifier.padding(start = 4.dp, bottom = 10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatBox("🔥", "${progress.streakDays}", "Dias de Ofensiva", Color(0xFFFF9600), Modifier.weight(1f))
                    StatBox("⭐", "${progress.totalXp}", "Total de XP", DuoGold, Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatBox("📚", "${progress.completedLessonIds.size}", "Lições Concluídas", DuoGreen, Modifier.weight(1f))
                    StatBox("💎", "${progress.gems}", "Gemas Obtidas", DuoBlue, Modifier.weight(1f))
                }
            }
        }
        item {
            LocalAiControlSection(
                memoryProfile, viewModel.activeDomainName, viewModel.graphNodeCount, viewModel.graphEdgeCount,
                nliStatus, nliDownloadState, gemmaStatus, gemmaDownloadState, selectedLiteRtModel, hfAccessToken, installedSpecIds,
                onSelectModel = viewModel::selectLiteRtModel,
                onHfTokenChange = viewModel::updateHfAccessToken,
                onDownloadNli = viewModel::downloadNliCrossEncoder,
                onDownloadLlm = viewModel::downloadSelectedLiteRtModel,
                onImportModel = { importLauncher.launch(arrayOf("*/*")) }
            )
        }
        item { SectionLabel("CONQUISTAS PROFÉTICAS", Modifier.padding(start = 20.dp, top = 24.dp, bottom = 10.dp)) }
        items(badges, key = { it.id }) { badge -> BadgeRow(badge = badge) }
    }
}

@Composable
private fun LocalAiControlSection(
    memoryProfile: DeviceMemoryProfile, activeDomainName: String, graphNodes: Int, graphEdges: Int,
    nliStatus: String, nliDownloadState: ModelDownloadState,
    gemmaStatus: String, gemmaDownloadState: ModelDownloadState,
    selectedModel: LiteRtModelSpec, hfAccessToken: String, installedSpecIds: Set<String>,
    onSelectModel: (LiteRtModelSpec) -> Unit, onHfTokenChange: (String) -> Unit,
    onDownloadNli: () -> Unit, onDownloadLlm: () -> Unit, onImportModel: () -> Unit
) {
    val recommendedSpec = LiteRtModelSpec.recommendedForTier(memoryProfile.tier)
    val isLlmDownloading = gemmaDownloadState is ModelDownloadState.Downloading
    Column(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 22.dp).testTag("perfil_ai_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SectionLabel("⚙️ IA LOCAL NEURO-SIMBÓLICA", Modifier.padding(start = 4.dp))
        Column(
            modifier = Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(16.dp)).border(1.5.dp, Color(0xFFE5E5E5), RoundedCornerShape(16.dp)).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(memoryProfile.tier.label, fontWeight = FontWeight.Black, fontSize = 14.sp, color = DuoBlue)
            Text("RAM: ${memoryProfile.availableRamMb} MB livre / ${memoryProfile.totalRamMb} MB total", fontSize = 12.sp, color = Color(0xFF555555))
            Text("Domínio Ativo: $activeDomainName", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2C2C2C))
            Text("Grafo de Conhecimento: $graphNodes nós • $graphEdges arestas • Swap Sequencial", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF3C3C3C))
            Text(
                "⭐ Recomendado: ${recommendedSpec.displayName} (${recommendedSpec.sizeLabel})",
                fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8A5400),
                modifier = Modifier.padding(top = 2.dp).background(DuoGold.copy(alpha = 0.2f), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
        ModelControlCard(
            title = "Cross-Encoder NLI FP16 (MiniLMv2)",
            status = nliStatus,
            downloadState = nliDownloadState,
            buttonText = "⬇️ Baixar Cross-Encoder NLI (204 MB)",
            buttonStyle = DuoButtonStyle.SECONDARY,
            buttonTag = "perfil_download_nli_button",
            onAction = onDownloadNli
        )
        val llmDetail = (gemmaDownloadState as? ModelDownloadState.Ready)?.let {
            "$gemmaStatus (${it.fileName} · ${String.format(Locale.US, "%.0f MB", it.sizeMb)})"
        } ?: gemmaStatus
        ModelControlCard(
            title = "Realizador LiteRT-LM (.litertlm · 2026)",
            status = llmDetail,
            downloadState = gemmaDownloadState,
            buttonText = "⬇️ Baixar ${selectedModel.displayName} (${selectedModel.sizeLabel})",
            buttonStyle = DuoButtonStyle.PRIMARY,
            buttonTag = "perfil_download_gemma_button",
            onAction = onDownloadLlm,
            selectorContent = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LiteRtModelSpec.entries.forEach { spec ->
                        LiteRtModelSelectorRow(spec, spec == selectedModel, spec == recommendedSpec, spec.id in installedSpecIds, !isLlmDownloading) {
                            onSelectModel(spec)
                        }
                    }
                    if (selectedModel.requiresHfToken) {
                        OutlinedTextField(
                            value = hfAccessToken, onValueChange = onHfTokenChange,
                            label = { Text("🔑 Hugging Face Token (hf_...)", fontSize = 11.sp) },
                            singleLine = true, enabled = !isLlmDownloading,
                            visualTransformation = PasswordVisualTransformation(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("perfil_hf_token_input")
                        )
                    }
                }
            }
        ) {
            DuoButton(
                text = "📂 Importar Modelo (.litertlm / .onnx)",
                style = DuoButtonStyle.OUTLINE,
                height = 44.dp,
                onClick = onImportModel,
                modifier = Modifier.testTag("perfil_import_model_button").semantics { onClick { onImportModel(); true } }
            )
        }
    }
}

@Composable
private fun LiteRtModelSelectorRow(
    spec: LiteRtModelSpec,
    isSelected: Boolean,
    isRecommended: Boolean,
    isInstalled: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val borderColor = if (isSelected) DuoBlue else Color(0xFFE5E5E5)
    val bgColor = if (isSelected) DuoBlue.copy(alpha = 0.08f) else Color(0xFFFAFAFA)
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(bgColor).border(1.5.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 10.dp, vertical = 8.dp).testTag("perfil_litert_spec_${spec.id}"),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (isSelected) "●" else "○", fontSize = 12.sp, color = if (isSelected) DuoBlue else Color(0xFF999999))
                Text(spec.displayName, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF2C2C2C))
            }
            Text(spec.sizeLabel, fontWeight = FontWeight.Black, fontSize = 11.sp, color = if (isSelected) DuoBlue else Color(0xFF666666))
        }
        if (isRecommended || spec.requiresHfToken || isInstalled) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (isRecommended) Text("⭐ Recomendado", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8A5400), modifier = Modifier.background(DuoGold.copy(alpha = 0.25f), RoundedCornerShape(6.dp)).padding(horizontal = 5.dp, vertical = 1.dp))
                if (spec.requiresHfToken) Text("🔑 Gated", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF5E4B8B), modifier = Modifier.background(Color(0xFFEDE7F6), RoundedCornerShape(6.dp)).padding(horizontal = 5.dp, vertical = 1.dp))
                if (isInstalled) Text("✓ Instalado", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = DuoGreenDark, modifier = Modifier.background(DuoGreen.copy(alpha = 0.16f), RoundedCornerShape(6.dp)).padding(horizontal = 5.dp, vertical = 1.dp))
            }
        }
        Text(spec.subtitle, fontSize = 11.sp, color = Color(0xFF666666))
    }
}

@Composable
private fun ModelControlCard(
    title: String,
    status: String,
    downloadState: ModelDownloadState,
    buttonText: String,
    buttonStyle: DuoButtonStyle,
    buttonTag: String,
    onAction: () -> Unit,
    selectorContent: (@Composable () -> Unit)? = null,
    extraContent: (@Composable () -> Unit)? = null
) {
    val isDownloading = downloadState is ModelDownloadState.Downloading
    val label = if (downloadState is ModelDownloadState.Downloading) "⏳ Baixando ${downloadState.progressPercent}%..." else buttonText
    Column(
        modifier = Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(16.dp)).border(1.5.dp, Color(0xFFE5E5E5), RoundedCornerShape(16.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(title, fontWeight = FontWeight.Black, fontSize = 14.sp, color = Color(0xFF2C2C2C))
        Text(status, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (downloadState is ModelDownloadState.Ready) DuoGreen else Color(0xFF666666))
        selectorContent?.invoke()
        if (downloadState is ModelDownloadState.Downloading) {
            LinearProgressIndicator(
                progress = { (downloadState.progressPercent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                color = DuoGreen, trackColor = Color(0xFFE5E5E5)
            )
        } else if (downloadState is ModelDownloadState.Error) {
            Text("⚠️ ${downloadState.message}", fontSize = 11.sp, color = DuoRedDark, fontWeight = FontWeight.SemiBold)
        }
        DuoButton(
            text = label, style = buttonStyle, height = 44.dp, enabled = !isDownloading, onClick = onAction,
            modifier = Modifier.testTag(buttonTag).semantics { if (!isDownloading) onClick { onAction(); true } else disabled() }
        )
        extraContent?.invoke()
    }
}

@Composable
private fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, fontWeight = FontWeight.Black, fontSize = 13.sp, color = Color(0xFF777777), letterSpacing = 1.sp, modifier = modifier)
}

@Composable
private fun StatBox(emoji: String, value: String, label: String, color: Color, modifier: Modifier = Modifier) {
    Box(modifier = modifier.background(Color.White, RoundedCornerShape(16.dp)).border(1.5.dp, Color(0xFFE5E5E5), RoundedCornerShape(16.dp)).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(emoji, fontSize = 26.sp)
            Column {
                Text(value, fontWeight = FontWeight.Black, fontSize = 18.sp, color = color)
                Text(label, fontSize = 11.sp, color = Color(0xFF777777))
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
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).background(bgColor, RoundedCornerShape(16.dp)).border(1.5.dp, borderColor, RoundedCornerShape(16.dp)).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier.size(52.dp).clip(CircleShape).background(if (isUnlocked) Color(0xFFFFF7D6) else Color(0xFFEEEEEE)),
            contentAlignment = Alignment.Center
        ) { Text(if (isUnlocked) badge.iconEmoji else "🔒", fontSize = 28.sp) }
        Column(modifier = Modifier.weight(1f)) {
            Text(badge.title, fontWeight = FontWeight.Black, fontSize = 15.sp, color = if (isUnlocked) Color(0xFF2C2C2C) else Color(0xFFAFAFAF))
            Text(badge.description, fontSize = 12.sp, color = if (isUnlocked) Color(0xFF555555) else Color(0xFFAFAFAF), lineHeight = 16.sp, modifier = Modifier.padding(top = 2.dp))
            if (isUnlocked && badge.unlockedAt != null) {
                Text("Desbloqueado: ${badge.unlockedAt}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = DuoGreen, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}
