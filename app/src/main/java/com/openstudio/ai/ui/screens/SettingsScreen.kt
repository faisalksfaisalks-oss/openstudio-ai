package com.openstudio.ai.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.openstudio.ai.data.Catalog
import com.openstudio.ai.ui.StudioUiState
import com.openstudio.ai.ui.StudioViewModel
import com.openstudio.ai.ui.components.GlassCard
import com.openstudio.ai.ui.components.GlowBadge
import com.openstudio.ai.ui.components.ShimmerGradientButton
import com.openstudio.ai.ui.theme.StudioColors

@Composable
fun SettingsScreen(
    state: StudioUiState,
    vm: StudioViewModel,
    openUrl: (String) -> Unit
) {
    var astraBaseUrl by remember(state.settings.astraBaseUrl) { mutableStateOf(state.settings.astraBaseUrl) }
    var astraApiKey by remember(state.settings.astraApiKey) { mutableStateOf(state.settings.astraApiKey) }
    var astraModelId by remember(state.settings.astraModelId) { mutableStateOf(state.settings.astraModelId) }
    var metaApiKey by remember(state.settings.metaApiKey) { mutableStateOf(state.settings.metaApiKey) }

    var cloudBaseUrl by remember(state.settings.cloudBaseUrl) { mutableStateOf(state.settings.cloudBaseUrl) }
    var cloudApiKey by remember(state.settings.cloudApiKey) { mutableStateOf(state.settings.cloudApiKey) }
    var cloudModelId by remember(state.settings.cloudModelId) { mutableStateOf(state.settings.cloudModelId) }
    var hfToken by remember(state.settings.hfToken) { mutableStateOf(state.settings.hfToken) }

    var localServerUrl by remember(state.settings.localServerUrl) { mutableStateOf(state.settings.localServerUrl) }
    var localModelId by remember(state.settings.localServerModelId) { mutableStateOf(state.settings.localServerModelId) }
    var localKey by remember(state.settings.localServerApiKey) { mutableStateOf(state.settings.localServerApiKey) }
    var comfyUrl by remember(state.settings.comfyUiUrl) { mutableStateOf(state.settings.comfyUiUrl) }

    var showSecrets by remember { mutableStateOf(false) }

    val saveAll: () -> Unit = {
        vm.updateSettings {
            it.copy(
                astraBaseUrl = astraBaseUrl.trim(),
                astraApiKey = astraApiKey.trim(),
                astraModelId = astraModelId.trim(),
                metaApiKey = metaApiKey.trim(),
                cloudBaseUrl = cloudBaseUrl.trim(),
                cloudApiKey = cloudApiKey.trim(),
                cloudModelId = cloudModelId.trim(),
                hfToken = hfToken.trim(),
                localServerUrl = localServerUrl.trim(),
                localServerModelId = localModelId.trim(),
                localServerApiKey = localKey.trim(),
                comfyUiUrl = comfyUrl.trim()
            )
        }
    }

    val pwTransform = if (showSecrets) VisualTransformation.None else PasswordVisualTransformation()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 106.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("Settings", fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, color = StudioColors.TextPrimary)
                Text("API keys stored strictly on your phone", fontSize = 12.sp, color = StudioColors.TextSecondary)
            }
            TextButton(onClick = { showSecrets = !showSecrets }) {
                Text(if (showSecrets) "Hide Keys" else "Show Keys", fontSize = 11.sp, color = StudioColors.Cyan)
            }
        }

        // Official Flagship 1: GPT-6.3 Astra
        GlassCard(borderBrush = Brush.linearGradient(listOf(StudioColors.Cyan.copy(alpha = 0.55f), Color(0x16FFFFFF)))) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("GPT-6.3 Astra (OpenAI)", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = StudioColors.TextPrimary)
                GlowBadge("BYOK", StudioColors.Cyan)
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                Catalog.astraProviderPresets.forEach { p ->
                    FilterChip(
                        selected = state.settings.astraProviderId == p.id,
                        onClick = {
                            astraBaseUrl = p.baseUrl
                            astraModelId = p.defaultModel
                            vm.updateSettings { it.copy(astraProviderId = p.id, astraBaseUrl = p.baseUrl, astraModelId = p.defaultModel) }
                        },
                        label = { Text(p.name, fontSize = 11.sp) }
                    )
                }
            }
            OutlinedTextField(value = astraApiKey, onValueChange = { astraApiKey = it }, label = { Text("OpenAI / OpenRouter API Key") }, modifier = Modifier.fillMaxWidth(), singleLine = true, visualTransformation = pwTransform)
            OutlinedTextField(value = astraModelId, onValueChange = { astraModelId = it }, label = { Text("Model ID (gpt-6.3-astra)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = astraBaseUrl, onValueChange = { astraBaseUrl = it }, label = { Text("Base URL") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { openUrl("https://platform.openai.com/api-keys") }) {
                    Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(14.dp), tint = StudioColors.Cyan)
                    Spacer(Modifier.width(4.dp))
                    Text("Get Key", fontSize = 11.sp, color = StudioColors.Cyan)
                }
                OutlinedButton(onClick = { saveAll(); vm.testConnection("astra") }) { Text("Test Astra", fontSize = 11.sp) }
            }
        }

        // Official Flagship 2: Meta Muse Video 2
        GlassCard(borderBrush = Brush.linearGradient(listOf(StudioColors.Magenta.copy(alpha = 0.55f), Color(0x16FFFFFF)))) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Meta Muse Video 2", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = StudioColors.TextPrimary)
                GlowBadge("BYOK", StudioColors.Magenta)
            }
            Spacer(Modifier.height(4.dp))
            Text("Official Meta Model API (https://api.meta.ai/v1/videos · \$0.08/s). 4–30s 720p video with native audio.", fontSize = 11.sp, color = StudioColors.TextSecondary)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(value = metaApiKey, onValueChange = { metaApiKey = it }, label = { Text("Meta Model API Key") }, modifier = Modifier.fillMaxWidth(), singleLine = true, visualTransformation = pwTransform)
            TextButton(onClick = { openUrl("https://dev.meta.ai/docs/muse-video") }) {
                Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(14.dp), tint = StudioColors.Magenta)
                Spacer(Modifier.width(4.dp))
                Text("Meta Developer Docs & Key", fontSize = 11.sp, color = StudioColors.Magenta)
            }
        }

        // Free Cloud Providers
        GlassCard(borderBrush = Brush.linearGradient(listOf(StudioColors.Emerald.copy(alpha = 0.45f), Color(0x16FFFFFF)))) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Free Cloud Open-Weights", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = StudioColors.TextPrimary)
                GlowBadge("\$0 FREE", StudioColors.Emerald)
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                Catalog.providerPresets.forEach { p ->
                    FilterChip(
                        selected = state.settings.cloudProviderId == p.id,
                        onClick = {
                            cloudBaseUrl = p.baseUrl
                            if (p.defaultModel.isNotBlank()) cloudModelId = p.defaultModel
                            vm.updateSettings { it.copy(cloudProviderId = p.id, cloudBaseUrl = p.baseUrl, cloudModelId = p.defaultModel.ifBlank { it.cloudModelId }) }
                        },
                        label = { Text(p.name, fontSize = 11.sp) }
                    )
                }
            }
            OutlinedTextField(value = cloudApiKey, onValueChange = { cloudApiKey = it }, label = { Text("OpenRouter / Free API Key") }, modifier = Modifier.fillMaxWidth(), singleLine = true, visualTransformation = pwTransform)
            OutlinedTextField(value = cloudModelId, onValueChange = { cloudModelId = it }, label = { Text("Model ID") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = hfToken, onValueChange = { hfToken = it }, label = { Text("Hugging Face Token (optional ZeroGPU boost)") }, modifier = Modifier.fillMaxWidth(), singleLine = true, visualTransformation = pwTransform)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { openUrl("https://openrouter.ai/keys") }) {
                    Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Free OpenRouter Key", fontSize = 11.sp, color = StudioColors.Emerald)
                }
                OutlinedButton(onClick = { saveAll(); vm.testConnection("cloud") }) { Text("Test", fontSize = 11.sp) }
            }
        }

        // Local Server & ComfyUI
        GlassCard {
            Text("Local Servers (Unlimited)", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = StudioColors.TextPrimary)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                Catalog.localServerPresets.forEach { p ->
                    FilterChip(
                        selected = localServerUrl == p.baseUrl,
                        onClick = { localServerUrl = p.baseUrl; localModelId = p.defaultModel },
                        label = { Text(p.name, fontSize = 11.sp) }
                    )
                }
            }
            OutlinedTextField(value = localServerUrl, onValueChange = { localServerUrl = it }, label = { Text("Ollama / llama-server URL") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = localModelId, onValueChange = { localModelId = it }, label = { Text("Local Model Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = localKey, onValueChange = { localKey = it }, label = { Text("Optional Local Key") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = comfyUrl, onValueChange = { comfyUrl = it }, label = { Text("ComfyUI URL") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Spacer(Modifier.height(6.dp))
            OutlinedButton(onClick = { saveAll(); vm.testConnection("local") }, modifier = Modifier.fillMaxWidth()) { Text("Test Local Server", fontSize = 12.sp) }
        }

        if (state.connectionTestResult.isNotBlank()) {
            Text(
                state.connectionTestResult,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                color = if (state.connectionTestResult.startsWith("OK")) StudioColors.Emerald else StudioColors.Amber
            )
        }

        ShimmerGradientButton(
            text = "Save All Settings",
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                saveAll()
                vm.showToast("Settings saved securely on device")
            }
        )

        GlassCard {
            Text("Device Diagnostics", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = StudioColors.Cyan)
            Spacer(Modifier.height(4.dp))
            Text(vm.deviceDiagnosticsText(), fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = StudioColors.TextSecondary, lineHeight = 16.sp)
        }

        GlassCard(containerColor = Color(0x2210B981), borderBrush = Brush.linearGradient(listOf(StudioColors.Emerald.copy(alpha = 0.5f), Color(0x14FFFFFF)))) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Rounded.Security, contentDescription = null, tint = StudioColors.Emerald, modifier = Modifier.size(18.dp))
                Column {
                    Text("Private & Open Source (MIT)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = StudioColors.Emerald)
                    Text("Zero ads, zero trackers, zero backend servers. All API keys, chats, and videos stay strictly on your Android device.", fontSize = 11.sp, color = StudioColors.TextPrimary, lineHeight = 16.sp)
                }
            }
        }
    }
}
