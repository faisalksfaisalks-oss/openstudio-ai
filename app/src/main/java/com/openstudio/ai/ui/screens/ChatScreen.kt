package com.openstudio.ai.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.openstudio.ai.data.Catalog
import com.openstudio.ai.model.ChatMessage
import com.openstudio.ai.model.ChatMode
import com.openstudio.ai.model.MessageRole
import com.openstudio.ai.model.StudioTab
import com.openstudio.ai.ui.StudioUiState
import com.openstudio.ai.ui.StudioViewModel
import com.openstudio.ai.ui.components.GlassCard
import com.openstudio.ai.ui.components.GlowBadge
import com.openstudio.ai.ui.components.NeuralWaveBars
import com.openstudio.ai.ui.components.OrbitalBrandLogo
import com.openstudio.ai.ui.theme.StudioColors
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    state: StudioUiState,
    vm: StudioViewModel
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()

    var inputText by remember { mutableStateOf("") }
    var attachedImageB64 by remember { mutableStateOf<String?>(null) }
    var showModelSheet by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var showParamsSheet by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            attachedImageB64 = vm.encodeChatImage(uri)
            if (attachedImageB64 != null) vm.showToast("Image attached for vision analysis")
        }
    }

    val messages = state.activeSession?.messages.orEmpty()
    LaunchedEffect(messages.size, messages.lastOrNull()?.content?.length) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    val activeModelLabel = when (state.settings.chatMode) {
        ChatMode.ASTRA_BYOK -> state.settings.astraModelId.ifBlank { "gpt-6.3-astra" }
        ChatMode.CLOUD_FREE -> state.settings.cloudModelId.substringAfterLast("/").ifBlank { "openrouter/free" }
        ChatMode.LOCAL_SERVER -> state.settings.localServerModelId.ifBlank { "Local Server" }
        ChatMode.ON_DEVICE -> File(state.loadedGgufPath).name.ifBlank { "No GGUF Loaded" }
    }

    val activeAccent = when (state.settings.chatMode) {
        ChatMode.ASTRA_BYOK -> StudioColors.Cyan
        ChatMode.CLOUD_FREE -> StudioColors.Emerald
        ChatMode.LOCAL_SERVER -> StudioColors.Violet
        ChatMode.ON_DEVICE -> StudioColors.Amber
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 86.dp)
    ) {
        // Glass Mode Selector Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ChatMode.entries.forEach { mode ->
                    val selected = state.settings.chatMode == mode
                    val c = when (mode) {
                        ChatMode.ASTRA_BYOK -> StudioColors.Cyan
                        ChatMode.CLOUD_FREE -> StudioColors.Emerald
                        ChatMode.LOCAL_SERVER -> StudioColors.Violet
                        ChatMode.ON_DEVICE -> StudioColors.Amber
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) c.copy(alpha = 0.22f) else StudioColors.Glass)
                            .border(1.dp, if (selected) c else StudioColors.GlassBorderSubtle, RoundedCornerShape(50))
                            .clickable { vm.updateSettings { it.copy(chatMode = mode) } }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = mode.label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) c else StudioColors.TextSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
            IconButton(onClick = { showHistorySheet = true }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Rounded.History, contentDescription = "History", tint = StudioColors.TextSecondary, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = { showParamsSheet = true }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Rounded.Tune, contentDescription = "Controls", tint = StudioColors.TextSecondary, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = { vm.createNewChat() }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Rounded.Add, contentDescription = "New Chat", tint = StudioColors.Cyan, modifier = Modifier.size(22.dp))
            }
        }

        // Active Model Pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 3.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(StudioColors.Glass)
                .border(1.dp, activeAccent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                .clickable {
                    if (state.settings.chatMode == ChatMode.ON_DEVICE) vm.setTab(StudioTab.MODELS)
                    else showModelSheet = true
                }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(activeAccent))
                Text(
                    text = activeModelLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = StudioColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                GlowBadge(state.settings.chatMode.badge, activeAccent)
            }
            if (state.isGeneratingChat) {
                NeuralWaveBars(color = activeAccent, barCount = 4, height = 14.dp)
            } else {
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = StudioColors.TextSecondary, modifier = Modifier.size(18.dp))
            }
        }

        // Messages or sleek empty hero state
        if (messages.isEmpty()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                OrbitalBrandLogo(size = 76.dp, strokeWidth = 2.5.dp)
                Spacer(Modifier.height(14.dp))
                Text(
                    text = when (state.settings.chatMode) {
                        ChatMode.ASTRA_BYOK -> "GPT-6.3 Astra"
                        ChatMode.CLOUD_FREE -> "Free Open Flagships"
                        ChatMode.LOCAL_SERVER -> "Self-Hosted Server"
                        ChatMode.ON_DEVICE -> "Offline On-Device AI"
                    },
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = StudioColors.TextPrimary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = when (state.settings.chatMode) {
                        ChatMode.ASTRA_BYOK -> "Reasoning, coding & vision via your OpenAI or OpenRouter API key"
                        ChatMode.CLOUD_FREE -> "\$0 open-weights: GLM 5.3 · Nemotron 550B · Gemma 4"
                        ChatMode.LOCAL_SERVER -> "Ollama, llama-server, LM Studio or Termux — unlimited"
                        ChatMode.ON_DEVICE -> "100% private offline inference via llama.cpp"
                    },
                    fontSize = 12.sp,
                    color = StudioColors.TextSecondary
                )
                Spacer(Modifier.height(16.dp))

                val needsAstraKey = state.settings.chatMode == ChatMode.ASTRA_BYOK &&
                    state.settings.astraApiKey.isBlank() &&
                    !(state.settings.astraBaseUrl.contains("openrouter.ai") && state.settings.cloudApiKey.isNotBlank())
                val needsCloudKey = state.settings.chatMode == ChatMode.CLOUD_FREE && state.settings.cloudApiKey.isBlank()
                val needsGguf = state.settings.chatMode == ChatMode.ON_DEVICE && state.loadedGgufPath.isBlank()

                if (needsAstraKey || needsCloudKey || needsGguf) {
                    GlassCard(
                        borderBrush = Brush.linearGradient(listOf(StudioColors.Amber.copy(alpha = 0.6f), Color(0x14FFFFFF))),
                        containerColor = Color(0x28F59E0B),
                        onClick = { vm.setTab(if (needsGguf) StudioTab.MODELS else StudioTab.SETTINGS) }
                    ) {
                        Text(
                            text = when {
                                needsAstraKey -> "Add your OpenAI or OpenRouter key in Settings to start GPT-6.3 Astra — or tap Free Cloud above for \$0 models."
                                needsCloudKey -> "Tap to add a free OpenRouter API key (\$0, no card needed) in Settings."
                                else -> "Tap to download or import an offline GGUF model in the Models tab."
                            },
                            fontSize = 12.sp,
                            color = StudioColors.Amber,
                            lineHeight = 18.sp
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                }

                val starters = listOf(
                    "Write a 10-second Meta Muse Video 2 cinematic prompt with dialogue & SFX",
                    "Architect a clean REST API with auth and rate limiting in Python",
                    "Explain how quantized GGUF models achieve fast CPU inference on ARM64"
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    starters.forEach { q ->
                        GlassCard(cornerRadius = 14.dp, onClick = { inputText = q }) {
                            Text(q, fontSize = 12.sp, color = StudioColors.TextPrimary, lineHeight = 17.sp)
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    AnimatedVisibility(visible = true, enter = fadeIn() + slideInVertically { 18 }) {
                        ChatBubbleV2(
                            msg = msg,
                            accent = activeAccent,
                            isStreaming = state.isGeneratingChat && msg.id == messages.lastOrNull()?.id && msg.role == MessageRole.ASSISTANT,
                            onCopy = {
                                clipboard.setText(AnnotatedString(msg.content))
                                vm.showToast("Copied!")
                            },
                            onShare = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, msg.content)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share"))
                            }
                        )
                    }
                }
            }
        }

        // Image attachment badge
        if (attachedImageB64 != null) {
            Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(StudioColors.CyanSoft)
                        .border(1.dp, StudioColors.Cyan.copy(alpha = 0.5f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Vision image attached", fontSize = 11.sp, color = StudioColors.Cyan)
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Remove",
                        tint = StudioColors.Cyan,
                        modifier = Modifier.size(14.dp).clickable { attachedImageB64 = null }
                    )
                }
            }
        }

        // Floating Glass Composer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(StudioColors.GlassHigh)
                .border(1.dp, StudioColors.GlassBorder, RoundedCornerShape(24.dp))
                .padding(start = 6.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            if (state.settings.chatMode != ChatMode.ON_DEVICE) {
                IconButton(onClick = { imagePicker.launch("image/*") }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "Attach", tint = StudioColors.TextSecondary)
                }
            }
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("Message ${activeModelLabel.take(18)}...", fontSize = 13.sp, color = StudioColors.TextMuted) },
                modifier = Modifier.weight(1f),
                maxLines = 5,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedTextColor = StudioColors.TextPrimary,
                    unfocusedTextColor = StudioColors.TextPrimary
                )
            )
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(if (state.isGeneratingChat) Brush.linearGradient(listOf(StudioColors.Rose, StudioColors.Magenta)) else StudioColors.BrandGradient)
                    .clickable {
                        if (state.isGeneratingChat) vm.stopChatGeneration()
                        else {
                            val sendText = inputText
                            val img = attachedImageB64
                            inputText = ""
                            attachedImageB64 = null
                            vm.sendChatMessage(sendText, img)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (state.isGeneratingChat) Icons.Rounded.Stop else Icons.Rounded.ArrowUpward,
                    contentDescription = "Send",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }

    // Model Picker Bottom Sheet
    if (showModelSheet) {
        val mode = state.settings.chatMode
        val models = when (mode) {
            ChatMode.ASTRA_BYOK -> Catalog.astraModels
            ChatMode.CLOUD_FREE -> state.cloudModels
            ChatMode.LOCAL_SERVER -> state.localServerModels
            ChatMode.ON_DEVICE -> emptyList()
        }
        var customId by remember(mode) {
            mutableStateOf(
                when (mode) {
                    ChatMode.ASTRA_BYOK -> state.settings.astraModelId
                    ChatMode.CLOUD_FREE -> state.settings.cloudModelId
                    else -> state.settings.localServerModelId
                }
            )
        }
        ModalBottomSheet(
            onDismissRequest = { showModelSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = StudioColors.Deep
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Select Model", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    if (mode != ChatMode.ASTRA_BYOK) {
                        TextButton(onClick = { vm.refreshRemoteModels(mode == ChatMode.LOCAL_SERVER) }, enabled = !state.isRefreshingModels) {
                            if (state.isRefreshingModels) CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            else Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Refresh", fontSize = 12.sp)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = customId, onValueChange = { customId = it }, label = { Text("Custom Model ID") }, modifier = Modifier.weight(1f), singleLine = true)
                    Button(onClick = {
                        vm.updateSettings {
                            when (mode) {
                                ChatMode.ASTRA_BYOK -> it.copy(astraModelId = customId.trim())
                                ChatMode.CLOUD_FREE -> it.copy(cloudModelId = customId.trim())
                                else -> it.copy(localServerModelId = customId.trim())
                            }
                        }
                        showModelSheet = false
                    }) { Text("Set") }
                }
                models.forEach { m ->
                    val current = when (mode) {
                        ChatMode.ASTRA_BYOK -> state.settings.astraModelId
                        ChatMode.CLOUD_FREE -> state.settings.cloudModelId
                        else -> state.settings.localServerModelId
                    }
                    val active = current == m.id
                    GlassCard(
                        cornerRadius = 14.dp,
                        borderBrush = if (active) StudioColors.CardStroke else Brush.linearGradient(listOf(Color(0x20FFFFFF), Color(0x10FFFFFF))),
                        containerColor = if (active) StudioColors.CyanSoft else StudioColors.Glass,
                        onClick = {
                            vm.updateSettings {
                                when (mode) {
                                    ChatMode.ASTRA_BYOK -> it.copy(
                                        astraModelId = m.id,
                                        astraBaseUrl = if (m.id.startsWith("openai/") || m.id.startsWith("~openai/")) "https://openrouter.ai/api/v1" else "https://api.openai.com/v1"
                                    )
                                    ChatMode.CLOUD_FREE -> it.copy(cloudModelId = m.id)
                                    else -> it.copy(localServerModelId = m.id)
                                }
                            }
                            showModelSheet = false
                        }
                    ) {
                        Text(m.label, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(m.id, fontSize = 11.sp, color = StudioColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (m.contextLabel.isNotBlank()) GlowBadge(m.contextLabel, StudioColors.Violet)
                            m.badges.forEach { b -> GlowBadge(b, if (b == "FREE") StudioColors.Emerald else StudioColors.Cyan) }
                        }
                    }
                }
                Spacer(Modifier.height(26.dp))
            }
        }
    }

    // History Sheet
    if (showHistorySheet) {
        ModalBottomSheet(onDismissRequest = { showHistorySheet = false }, containerColor = StudioColors.Deep) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Conversations", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { vm.createNewChat(); showHistorySheet = false }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("New")
                    }
                }
                state.sessions.forEach { sess ->
                    GlassCard(
                        cornerRadius = 14.dp,
                        containerColor = if (sess.id == state.activeSessionId) StudioColors.CyanSoft else StudioColors.Glass,
                        onClick = { vm.selectChat(sess.id); showHistorySheet = false }
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sess.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${sess.messages.size} messages", fontSize = 11.sp, color = StudioColors.TextMuted)
                            }
                            IconButton(onClick = { vm.deleteChat(sess.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = StudioColors.Rose, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    // Parameters Sheet
    if (showParamsSheet) {
        var sysPrompt by remember(state.settings.systemPrompt) { mutableStateOf(state.settings.systemPrompt) }
        var temp by remember(state.settings.temperature) { mutableStateOf(state.settings.temperature) }
        var topP by remember(state.settings.topP) { mutableStateOf(state.settings.topP) }
        var maxTok by remember(state.settings.maxTokens) { mutableStateOf(state.settings.maxTokens.toFloat()) }
        var threads by remember(state.settings.localThreads) { mutableStateOf(state.settings.localThreads.toFloat()) }
        var ctxSize by remember(state.settings.localContextSize) { mutableStateOf(state.settings.localContextSize.toFloat()) }

        ModalBottomSheet(onDismissRequest = { showParamsSheet = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = StudioColors.Deep) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Inference Controls", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Catalog.systemPromptPresets.forEach { p ->
                        FilterChip(selected = sysPrompt == p.prompt, onClick = { sysPrompt = p.prompt }, label = { Text(p.label, fontSize = 11.sp) })
                    }
                }
                OutlinedTextField(value = sysPrompt, onValueChange = { sysPrompt = it }, label = { Text("System Prompt") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                StudioSlider("Temperature: ${"%.2f".format(temp)}", temp, 0f..2f) { temp = it }
                StudioSlider("Top-P: ${"%.2f".format(topP)}", topP, 0.1f..1f) { topP = it }
                StudioSlider("Max Tokens: ${maxTok.toInt()}", maxTok, 128f..4096f) { maxTok = it }
                StudioSlider("CPU Threads (Offline): ${threads.toInt()}", threads, 1f..8f) { threads = it }
                StudioSlider("Context Window (Offline): ${ctxSize.toInt()}", ctxSize, 512f..8192f) { ctxSize = it }
                Button(
                    onClick = {
                        vm.updateSettings { it.copy(systemPrompt = sysPrompt, temperature = temp, topP = topP, maxTokens = maxTok.toInt(), localThreads = threads.toInt(), localContextSize = ctxSize.toInt()) }
                        showParamsSheet = false
                        vm.showToast("Controls saved")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = StudioColors.Cyan, contentColor = Color(0xFF04121A))
                ) { Text("Save Controls", fontWeight = FontWeight.Bold) }
                Spacer(Modifier.height(22.dp))
            }
        }
    }
}

@Composable
private fun ChatBubbleV2(
    msg: ChatMessage,
    accent: Color,
    isStreaming: Boolean,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    val isUser = msg.role == MessageRole.USER
    var showThinking by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 336.dp)
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = if (isUser) 20.dp else 6.dp, bottomEnd = if (isUser) 6.dp else 20.dp))
                .background(if (isUser) Color(0xFF142D44) else StudioColors.Glass)
                .border(1.dp, if (isUser) StudioColors.Cyan.copy(alpha = 0.45f) else StudioColors.GlassBorderSubtle, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = if (isUser) 20.dp else 6.dp, bottomEnd = if (isUser) 6.dp else 20.dp))
                .padding(13.dp)
        ) {
            if (!isUser && msg.modelTag.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(msg.modelTag.substringAfterLast("/"), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = accent)
                    msg.tokensPerSec?.let { tps -> GlowBadge("${"%.1f".format(tps)} tok/s", StudioColors.Emerald) }
                }
                Spacer(Modifier.height(6.dp))
            }

            if (msg.thinking.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(StudioColors.VioletSoft)
                        .clickable { showThinking = !showThinking }
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Psychology, contentDescription = null, tint = StudioColors.Violet, modifier = Modifier.size(14.dp))
                        Text("Reasoning Trace", fontSize = 11.sp, color = StudioColors.Violet, fontWeight = FontWeight.SemiBold)
                    }
                    Icon(if (showThinking) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = null, tint = StudioColors.Violet, modifier = Modifier.size(16.dp))
                }
                if (showThinking) {
                    SelectionContainer {
                        Text(msg.thinking, fontSize = 11.sp, color = StudioColors.TextSecondary, fontFamily = FontFamily.Monospace, modifier = Modifier.padding(top = 6.dp))
                    }
                }
                Spacer(Modifier.height(6.dp))
            }

            if (msg.content.isEmpty() && isStreaming) {
                NeuralWaveBars(color = accent, barCount = 5, height = 16.dp)
            } else {
                SelectionContainer {
                    Text(msg.content + if (isStreaming) " ▍" else "", fontSize = 14.sp, lineHeight = 21.sp, color = StudioColors.TextPrimary)
                }
            }

            if (!isUser && msg.content.isNotBlank() && !isStreaming) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(modifier = Modifier.clickable(onClick = onCopy), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = StudioColors.TextMuted, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy", fontSize = 10.sp, color = StudioColors.TextMuted)
                    }
                    Row(modifier = Modifier.clickable(onClick = onShare), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share", tint = StudioColors.TextMuted, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Share", fontSize = 10.sp, color = StudioColors.TextMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column {
        Text(label, fontSize = 12.sp, color = StudioColors.TextPrimary)
        Slider(value = value, onValueChange = onChange, valueRange = range, colors = SliderDefaults.colors(thumbColor = StudioColors.Cyan, activeTrackColor = StudioColors.Cyan))
    }
}
