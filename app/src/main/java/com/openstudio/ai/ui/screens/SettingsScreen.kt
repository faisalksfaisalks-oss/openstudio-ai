package com.openstudio.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.openstudio.ai.data.Catalog
import com.openstudio.ai.data.UiStrings
import com.openstudio.ai.model.AppLanguage
import com.openstudio.ai.ui.StudioUiState
import com.openstudio.ai.ui.StudioViewModel
import com.openstudio.ai.ui.theme.StudioColors

@Composable
fun SettingsScreen(
    state: StudioUiState,
    strings: UiStrings,
    vm: StudioViewModel,
    openUrl: (String) -> Unit
) {
    var cloudBaseUrl by remember(state.settings.cloudBaseUrl) { mutableStateOf(state.settings.cloudBaseUrl) }
    var cloudApiKey by remember(state.settings.cloudApiKey) { mutableStateOf(state.settings.cloudApiKey) }
    var cloudModelId by remember(state.settings.cloudModelId) { mutableStateOf(state.settings.cloudModelId) }
    var localServerUrl by remember(state.settings.localServerUrl) { mutableStateOf(state.settings.localServerUrl) }
    var localServerKey by remember(state.settings.localServerApiKey) { mutableStateOf(state.settings.localServerApiKey) }
    var localModelId by remember(state.settings.localServerModelId) { mutableStateOf(state.settings.localServerModelId) }
    var hfToken by remember(state.settings.hfToken) { mutableStateOf(state.settings.hfToken) }
    var comfyUrl by remember(state.settings.comfyUiUrl) { mutableStateOf(state.settings.comfyUiUrl) }
    var showSecrets by remember { mutableStateOf(false) }

    val selectedProvider = Catalog.providerPresets.firstOrNull { it.id == state.settings.cloudProviderId }
        ?: Catalog.providerPresets.first()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioColors.Bg)
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(strings.settingsTitle, fontSize = 19.sp, fontWeight = FontWeight.Bold)

        // Language selector
        SectionCard(title = strings.languageLabel) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = state.settings.language == lang,
                        onClick = { vm.updateSettings { it.copy(language = lang) } },
                        label = { Text(lang.label, fontSize = 13.sp) }
                    )
                }
            }
        }

        // Cloud Free API Provider
        SectionCard(title = strings.cloudApiSection) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Catalog.providerPresets.forEach { preset ->
                    FilterChip(
                        selected = state.settings.cloudProviderId == preset.id,
                        onClick = {
                            cloudBaseUrl = preset.baseUrl
                            if (preset.defaultModel.isNotBlank()) cloudModelId = preset.defaultModel
                            vm.updateSettings {
                                it.copy(
                                    cloudProviderId = preset.id,
                                    cloudBaseUrl = preset.baseUrl,
                                    cloudModelId = preset.defaultModel.ifBlank { it.cloudModelId }
                                )
                            }
                        },
                        label = { Text(preset.name, fontSize = 11.sp) }
                    )
                }
            }
            Text(
                if (state.settings.language == AppLanguage.ML) selectedProvider.noteMl else selectedProvider.noteEn,
                fontSize = 11.sp,
                color = StudioColors.TextSecondary
            )
            if (selectedProvider.keyUrl.isNotBlank()) {
                TextButton(onClick = { openUrl(selectedProvider.keyUrl) }) {
                    Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("${strings.getFreeKey} (${selectedProvider.name})", fontSize = 12.sp, color = StudioColors.Cyan)
                }
            }
            OutlinedTextField(
                value = cloudApiKey,
                onValueChange = { cloudApiKey = it },
                label = { Text(strings.apiKeyLabel, fontSize = 11.sp) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                visualTransformation = if (showSecrets) VisualTransformation.None else PasswordVisualTransformation()
            )
            OutlinedTextField(
                value = cloudBaseUrl,
                onValueChange = { cloudBaseUrl = it },
                label = { Text(strings.baseUrlLabel, fontSize = 11.sp) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = cloudModelId,
                onValueChange = { cloudModelId = it },
                label = { Text(strings.modelIdLabel, fontSize = 11.sp) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = hfToken,
                onValueChange = { hfToken = it },
                label = { Text(strings.hfTokenLabel, fontSize = 11.sp) },
                supportingText = { Text(strings.hfTokenHint, fontSize = 10.sp) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                visualTransformation = if (showSecrets) VisualTransformation.None else PasswordVisualTransformation()
            )
            TextButton(onClick = { showSecrets = !showSecrets }) {
                Text(if (showSecrets) "Hide keys" else "Show keys", fontSize = 11.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        vm.updateSettings {
                            it.copy(cloudApiKey = cloudApiKey.trim(), cloudBaseUrl = cloudBaseUrl.trim(), cloudModelId = cloudModelId.trim(), hfToken = hfToken.trim())
                        }
                        vm.testConnection(isLocal = false)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(strings.testConnection, fontSize = 12.sp)
                }
            }
        }

        // Local Server Presets
        SectionCard(title = strings.localServerSection) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Catalog.localServerPresets.forEach { p ->
                    FilterChip(
                        selected = localServerUrl == p.baseUrl,
                        onClick = {
                            localServerUrl = p.baseUrl
                            localModelId = p.defaultModel
                        },
                        label = { Text(p.name, fontSize = 11.sp) }
                    )
                }
            }
            OutlinedTextField(
                value = localServerUrl,
                onValueChange = { localServerUrl = it },
                label = { Text("Local Server URL (Ollama / llama-server)", fontSize = 11.sp) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = localModelId,
                onValueChange = { localModelId = it },
                label = { Text(strings.modelIdLabel, fontSize = 11.sp) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = localServerKey,
                onValueChange = { localServerKey = it },
                label = { Text("Optional Local API Key", fontSize = 11.sp) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = comfyUrl,
                onValueChange = { comfyUrl = it },
                label = { Text(strings.comfyUrlLabel, fontSize = 11.sp) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedButton(
                onClick = {
                    vm.updateSettings {
                        it.copy(
                            localServerUrl = localServerUrl.trim(),
                            localServerModelId = localModelId.trim(),
                            localServerApiKey = localServerKey.trim(),
                            comfyUiUrl = comfyUrl.trim()
                        )
                    }
                    vm.testConnection(isLocal = true)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(strings.testConnection, fontSize = 12.sp)
            }
        }

        if (state.connectionTestResult.isNotBlank()) {
            Text(
                state.connectionTestResult,
                fontSize = 12.sp,
                color = if (state.connectionTestResult.startsWith("OK")) StudioColors.Emerald else StudioColors.Amber,
                fontFamily = FontFamily.Monospace
            )
        }

        // Save button
        Button(
            onClick = {
                vm.updateSettings {
                    it.copy(
                        cloudBaseUrl = cloudBaseUrl.trim(),
                        cloudApiKey = cloudApiKey.trim(),
                        cloudModelId = cloudModelId.trim(),
                        localServerUrl = localServerUrl.trim(),
                        localServerApiKey = localServerKey.trim(),
                        localServerModelId = localModelId.trim(),
                        hfToken = hfToken.trim(),
                        comfyUiUrl = comfyUrl.trim()
                    )
                }
                vm.showToast(strings.settingsSaved)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = StudioColors.Cyan, contentColor = Color(0xFF04121A))
        ) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(strings.saveSettings, fontWeight = FontWeight.Bold)
        }

        // Device Diagnostics
        SectionCard(title = strings.deviceDiagnostics) {
            Text(
                vm.deviceDiagnosticsText(),
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                color = StudioColors.TextSecondary,
                lineHeight = 17.sp
            )
        }

        // Privacy Notice
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(StudioColors.EmeraldSoft)
                .border(1.dp, StudioColors.Emerald.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Rounded.Security, contentDescription = null, tint = StudioColors.Emerald, modifier = Modifier.size(20.dp))
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(strings.privacyNoticeTitle, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = StudioColors.Emerald)
                Text(strings.privacyNoticeBody, fontSize = 12.sp, color = StudioColors.TextPrimary, lineHeight = 18.sp)
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(StudioColors.Surface)
            .border(1.dp, StudioColors.Border, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = StudioColors.TextPrimary)
        content()
    }
}
