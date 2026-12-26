package com.openstudio.ai.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.FilterChipDefaults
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
import com.openstudio.ai.data.UiStrings
import com.openstudio.ai.model.AppLanguage
import com.openstudio.ai.model.ChatMessage
import com.openstudio.ai.model.ChatMode
import com.openstudio.ai.model.MessageRole
import com.openstudio.ai.model.StudioTab
import com.openstudio.ai.ui.StudioUiState
import com.openstudio.ai.ui.StudioViewModel
import com.openstudio.ai.ui.theme.StudioColors
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    state: StudioUiState,
    strings: UiStrings,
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
            if (attachedImageB64 != null) vm.showToast(strings.imageAttached)
        }
    }

    val messages = state.activeSession?.messages.orEmpty()
    LaunchedEffect(messages.size, messages.lastOrNull()?.content?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val activeModelLabel = when (state.settings.chatMode) {
        ChatMode.CLOUD_FREE -> state.settings.cloudModelId.substringAfterLast("/").ifBlank { "openrouter/free" }
        ChatMode.LOCAL_SERVER -> state.settings.localServerModelId.ifBlank { "Local Server" }
        ChatMode.ON_DEVICE -> File(state.loadedGgufPath).name.ifBlank { "No GGUF" }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioColors.Bg)
    ) {
        // Mode chips + toolbar row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(StudioColors.Surface)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    ChatMode.CLOUD_FREE to strings.modeCloudFree,
                    ChatMode.LOCAL_SERVER to strings.modeLocalServer,
                    ChatMode.ON_DEVICE to strings.modeOnDevice
                ).forEach { (mode, label) ->
                    val selected = state.settings.chatMode == mode
                    FilterChip(
                        selected = selected,
                        onClick = { vm.updateSettings { it.copy(chatMode = mode) } },
                        label = { Text(label, fontSize = 11.sp, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = StudioColors.CyanSoft,
                            selectedLabelColor = StudioColors.Cyan,
                            containerColor = StudioColors.SurfaceHigh,
                            labelColor = StudioColors.TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = StudioColors.Border,
                            selectedBorderColor = StudioColors.Cyan.copy(alpha = 0.6f)
                        )
                    )
                }
            }
            IconButton(onClick = { showHistorySheet = true }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Rounded.History, contentDescription = strings.chatHistory, tint = StudioColors.TextSecondary)
            }
            IconButton(onClick = { showParamsSheet = true }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Rounded.Tune, contentDescription = strings.parameters, tint = StudioColors.TextSecondary)
            }
            IconButton(onClick = { vm.createNewChat() }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Rounded.Add, contentDescription = strings.newChat, tint = StudioColors.Cyan)
            }
        }

        // Active model selector bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(StudioColors.NavBar)
                .border(0.5.dp, StudioColors.Border)
                .clickable {
                    if (state.settings.chatMode == ChatMode.ON_DEVICE) vm.setTab(StudioTab.MODELS)
                    else showModelSheet = true
                }
                .padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                state.settings.chatMode == ChatMode.ON_DEVICE && state.loadedGgufPath.isNotBlank() -> StudioColors.Emerald
                                state.settings.chatMode == ChatMode.CLOUD_FREE && state.settings.cloudApiKey.isNotBlank() -> StudioColors.Cyan
                                state.settings.chatMode == ChatMode.LOCAL_SERVER -> StudioColors.Violet
                                else -> StudioColors.Amber
                            }
                        )
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = activeModelLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = StudioColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = StudioColors.TextSecondary,
                modifier = Modifier.size(18.dp)
            )
        }

        // Messages list or empty onboarding card
        if (messages.isEmpty()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(StudioColors.Surface)
                        .border(1.dp, StudioColors.Border, RoundedCornerShape(18.dp))
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = strings.welcomeTitle,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = StudioColors.Cyan
                        )
                        Text(
                            text = strings.welcomeSubtitle,
                            fontSize = 13.sp,
                            color = StudioColors.TextSecondary,
                            lineHeight = 20.sp
                        )

                        if (state.settings.chatMode == ChatMode.CLOUD_FREE && state.settings.cloudApiKey.isBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(StudioColors.AmberSoft)
                                    .border(1.dp, StudioColors.Amber.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                    .padding(12.dp)
                            ) {
                                Text(strings.missingCloudKeyHint, fontSize = 12.sp, color = StudioColors.Amber, lineHeight = 18.sp)
                            }
                        } else if (state.settings.chatMode == ChatMode.ON_DEVICE && state.loadedGgufPath.isBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(StudioColors.VioletSoft)
                                    .border(1.dp, StudioColors.Violet.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                    .padding(12.dp)
                            ) {
                                Text(strings.missingLocalModelHint, fontSize = 12.sp, color = StudioColors.TextPrimary, lineHeight = 18.sp)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { vm.setTab(StudioTab.SETTINGS) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(strings.openSettingsTab, fontSize = 12.sp, maxLines = 1)
                            }
                            Button(
                                onClick = { vm.setTab(StudioTab.MODELS) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = StudioColors.Cyan, contentColor = Color(0xFF04121A))
                            ) {
                                Text(strings.openModelTab, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Quick starter prompts
                val starters = if (state.settings.language == AppLanguage.ML) {
                    listOf(
                        "കേരളത്തെക്കുറിച്ച് ഒരു സിനിമാറ്റിക് LTX-2.5 വീഡിയോ പ്രോംപ്റ്റ് എഴുതൂ",
                        "Python-ൽ ഒരു ലളിതമായ വെബ് സെർവർ എങ്ങനെ നിർമ്മിക്കാം?",
                        "GPT-6.3 Astra-യ്ക്ക് പകരമുള്ള മികച്ച ഓപ്പൺ-സോഴ്സ് മോഡലുകൾ ഏതൊക്കെ?"
                    )
                } else {
                    listOf(
                        "Write a cinematic LTX-2.5 video + audio prompt for a monsoon Kerala street",
                        "Explain how quantized GGUF models run locally on Android phones",
                        "Compare DeepSeek-V4.1-Flash, GLM 5.3, and Gemma 4 31B"
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    starters.forEach { q ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(StudioColors.SurfaceHigh)
                                .border(1.dp, StudioColors.Border, RoundedCornerShape(12.dp))
                                .clickable { inputText = q }
                                .padding(12.dp)
                        ) {
                            Text(q, fontSize = 12.sp, color = StudioColors.TextPrimary, lineHeight = 18.sp)
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    ChatBubble(
                        msg = msg,
                        strings = strings,
                        isStreaming = state.isGeneratingChat && msg.id == messages.lastOrNull()?.id && msg.role == MessageRole.ASSISTANT,
                        onCopy = {
                            clipboard.setText(AnnotatedString(msg.content))
                            vm.showToast(strings.copied)
                        },
                        onShare = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, msg.content)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, strings.share))
                        }
                    )
                }
            }
        }

        // Attached image pill
        if (attachedImageB64 != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioColors.Surface)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(StudioColors.CyanSoft)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("📷 ${strings.imageAttached}", fontSize = 11.sp, color = StudioColors.Cyan)
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = strings.clearImage,
                            tint = StudioColors.Cyan,
                            modifier = Modifier
                                .size(15.dp)
                                .clickable { attachedImageB64 = null }
                        )
                    }
                }
            }
        }

        // Input Composer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(StudioColors.Surface)
                .border(0.5.dp, StudioColors.Border)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            if (state.settings.chatMode != ChatMode.ON_DEVICE) {
                IconButton(
                    onClick = { imagePicker.launch("image/*") },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        Icons.Rounded.AddPhotoAlternate,
                        contentDescription = strings.attachImage,
                        tint = StudioColors.TextSecondary
                    )
                }
            }
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text(strings.chatPlaceholder, fontSize = 13.sp, color = StudioColors.TextMuted) },
                modifier = Modifier.weight(1f),
                maxLines = 5,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = StudioColors.SurfaceHigh,
                    unfocusedContainerColor = StudioColors.SurfaceHigh,
                    focusedBorderColor = StudioColors.Cyan.copy(alpha = 0.7f),
                    unfocusedBorderColor = StudioColors.Border,
                    focusedTextColor = StudioColors.TextPrimary,
                    unfocusedTextColor = StudioColors.TextPrimary
                )
            )
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (state.isGeneratingChat) StudioColors.Rose else StudioColors.Cyan)
                    .clickable {
                        if (state.isGeneratingChat) {
                            vm.stopChatGeneration()
                        } else {
                            val toSend = inputText
                            val img = attachedImageB64
                            inputText = ""
                            attachedImageB64 = null
                            vm.sendChatMessage(toSend, img)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (state.isGeneratingChat) Icons.Rounded.Stop else Icons.Rounded.ArrowUpward,
                    contentDescription = if (state.isGeneratingChat) strings.stop else strings.send,
                    tint = if (state.isGeneratingChat) Color.White else Color(0xFF04121A)
                )
            }
        }
    }

    // --- Model Picker Sheet ---
    if (showModelSheet) {
        val isLocal = state.settings.chatMode == ChatMode.LOCAL_SERVER
        val models = if (isLocal) state.localServerModels else state.cloudModels
        var customModelId by remember {
            mutableStateOf(if (isLocal) state.settings.localServerModelId else state.settings.cloudModelId)
        }
        ModalBottomSheet(
            onDismissRequest = { showModelSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = StudioColors.Surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.selectModel, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = StudioColors.TextPrimary)
                    TextButton(
                        onClick = { vm.refreshRemoteModels(isLocal) },
                        enabled = !state.isRefreshingModels
                    ) {
                        if (state.isRefreshingModels) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = StudioColors.Cyan)
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.width(4.dp))
                        Text(strings.refreshModels, fontSize = 11.sp)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = customModelId,
                        onValueChange = { customModelId = it },
                        label = { Text(strings.modelIdLabel, fontSize = 11.sp) },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    Button(onClick = {
                        vm.updateSettings {
                            if (isLocal) it.copy(localServerModelId = customModelId.trim())
                            else it.copy(cloudModelId = customModelId.trim())
                        }
                        showModelSheet = false
                    }) {
                        Text("OK")
                    }
                }
                models.forEach { m ->
                    val active = (if (isLocal) state.settings.localServerModelId else state.settings.cloudModelId) == m.id
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) StudioColors.CyanSoft else StudioColors.SurfaceHigh)
                            .border(1.dp, if (active) StudioColors.Cyan else StudioColors.Border, RoundedCornerShape(12.dp))
                            .clickable {
                                vm.updateSettings {
                                    if (isLocal) it.copy(localServerModelId = m.id)
                                    else it.copy(cloudModelId = m.id)
                                }
                                showModelSheet = false
                            }
                            .padding(12.dp)
                    ) {
                        Text(m.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = StudioColors.TextPrimary)
                        Text(m.id, fontSize = 11.sp, color = StudioColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (m.contextLabel.isNotBlank() || m.badges.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (m.contextLabel.isNotBlank()) BadgeChip(m.contextLabel, StudioColors.Violet)
                                m.badges.forEach { b -> BadgeChip(b, if (b == "FREE") StudioColors.Emerald else StudioColors.Cyan) }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    // --- Chat History Sheet ---
    if (showHistorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            containerColor = StudioColors.Surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.chatHistory, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    TextButton(onClick = {
                        vm.createNewChat()
                        showHistorySheet = false
                    }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(strings.newChat, fontSize = 12.sp)
                    }
                }
                if (state.sessions.isEmpty()) {
                    Text(strings.noChats, color = StudioColors.TextMuted, fontSize = 13.sp)
                } else {
                    state.sessions.forEach { sess ->
                        val active = sess.id == state.activeSessionId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) StudioColors.CyanSoft else StudioColors.SurfaceHigh)
                                .clickable {
                                    vm.selectChat(sess.id)
                                    showHistorySheet = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sess.title, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${sess.messages.size} messages", fontSize = 11.sp, color = StudioColors.TextMuted)
                            }
                            IconButton(onClick = { vm.deleteChat(sess.id) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete, tint = StudioColors.Rose, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    // --- Parameters Control Sheet ---
    if (showParamsSheet) {
        var sysPrompt by remember(state.settings.systemPrompt) { mutableStateOf(state.settings.systemPrompt) }
        var temp by remember(state.settings.temperature) { mutableStateOf(state.settings.temperature) }
        var topP by remember(state.settings.topP) { mutableStateOf(state.settings.topP) }
        var maxTok by remember(state.settings.maxTokens) { mutableStateOf(state.settings.maxTokens.toFloat()) }
        var threads by remember(state.settings.localThreads) { mutableStateOf(state.settings.localThreads.toFloat()) }
        var ctxSize by remember(state.settings.localContextSize) { mutableStateOf(state.settings.localContextSize.toFloat()) }

        ModalBottomSheet(
            onDismissRequest = { showParamsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = StudioColors.Surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(strings.parameters, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(strings.systemPrompt, fontSize = 12.sp, color = StudioColors.TextSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Catalog.systemPromptPresets.forEach { preset ->
                        FilterChip(
                            selected = sysPrompt == preset.prompt,
                            onClick = { sysPrompt = preset.prompt },
                            label = {
                                Text(
                                    if (state.settings.language == AppLanguage.ML) preset.labelMl else preset.labelEn,
                                    fontSize = 11.sp
                                )
                            }
                        )
                    }
                }
                OutlinedTextField(
                    value = sysPrompt,
                    onValueChange = { sysPrompt = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 5
                )
                ParamSlider("${strings.temperature}: ${"%.2f".format(temp)}", temp, 0f..2f) { temp = it }
                ParamSlider("${strings.topP}: ${"%.2f".format(topP)}", topP, 0.1f..1f) { topP = it }
                ParamSlider("${strings.maxTokens}: ${maxTok.toInt()}", maxTok, 128f..4096f) { maxTok = it }
                ParamSlider("${strings.threads} (GGUF): ${threads.toInt()}", threads, 1f..8f) { threads = it }
                ParamSlider("${strings.contextSize} (GGUF): ${ctxSize.toInt()}", ctxSize, 512f..8192f) { ctxSize = it }
                Button(
                    onClick = {
                        vm.updateSettings {
                            it.copy(
                                systemPrompt = sysPrompt,
                                temperature = temp,
                                topP = topP,
                                maxTokens = maxTok.toInt(),
                                localThreads = threads.toInt(),
                                localContextSize = ctxSize.toInt()
                            )
                        }
                        showParamsSheet = false
                        vm.showToast(strings.settingsSaved)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = StudioColors.Cyan, contentColor = Color(0xFF04121A))
                ) {
                    Text(strings.saveSettings, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun ChatBubble(
    msg: ChatMessage,
    strings: UiStrings,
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
                .widthIn(max = 330.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (isUser) Color(0xFF153447) else StudioColors.Surface)
                .border(
                    1.dp,
                    if (isUser) StudioColors.Cyan.copy(alpha = 0.4f) else StudioColors.Border,
                    RoundedCornerShape(16.dp)
                )
                .padding(12.dp)
        ) {
            if (!isUser && msg.modelTag.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = msg.modelTag.substringAfterLast("/"),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = StudioColors.Cyan
                    )
                    msg.tokensPerSec?.let { tps ->
                        Text(
                            text = "${"%.1f".format(tps)} tok/s",
                            fontSize = 10.sp,
                            color = StudioColors.Emerald
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
            }

            if (msg.thinking.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(StudioColors.VioletSoft)
                        .clickable { showThinking = !showThinking }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Psychology, contentDescription = null, tint = StudioColors.Violet, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.thinking, fontSize = 11.sp, color = StudioColors.Violet)
                    }
                    Icon(
                        if (showThinking) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = StudioColors.Violet,
                        modifier = Modifier.size(16.dp)
                    )
                }
                if (showThinking) {
                    SelectionContainer {
                        Text(
                            text = msg.thinking,
                            fontSize = 11.sp,
                            color = StudioColors.TextSecondary,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
            }

            if (msg.content.isEmpty() && isStreaming) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = StudioColors.Cyan)
                    Text("...", color = StudioColors.TextSecondary, fontSize = 13.sp)
                }
            } else {
                SelectionContainer {
                    Text(
                        text = msg.content + if (isStreaming) " ▍" else "",
                        fontSize = 14.sp,
                        lineHeight = 22.sp,
                        color = StudioColors.TextPrimary
                    )
                }
            }

            if (!isUser && msg.content.isNotBlank() && !isStreaming) {
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.clickable { onCopy() },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = strings.copy, tint = StudioColors.TextMuted, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(strings.copy, fontSize = 10.sp, color = StudioColors.TextMuted)
                    }
                    Row(
                        modifier = Modifier.clickable { onShare() },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = strings.share, tint = StudioColors.TextMuted, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(strings.share, fontSize = 10.sp, color = StudioColors.TextMuted)
                    }
                }
            }
        }
    }
}

@Composable
fun BadgeChip(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(text, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
private fun ParamSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column {
        Text(label, fontSize = 12.sp, color = StudioColors.TextPrimary)
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = StudioColors.Cyan,
                activeTrackColor = StudioColors.Cyan
            )
        )
    }
}
