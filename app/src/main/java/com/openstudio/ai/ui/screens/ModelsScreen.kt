package com.openstudio.ai.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.openstudio.ai.data.Catalog
import com.openstudio.ai.data.UiStrings
import com.openstudio.ai.model.AppLanguage
import com.openstudio.ai.ui.StudioUiState
import com.openstudio.ai.ui.StudioViewModel
import com.openstudio.ai.ui.theme.StudioColors

@Composable
fun ModelsScreen(
    state: StudioUiState,
    strings: UiStrings,
    vm: StudioViewModel,
    openUrl: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val ggufPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importGgufFromUri(uri)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioColors.Bg)
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(strings.modelsTitle, fontSize = 19.sp, fontWeight = FontWeight.Bold)

        // Honest Transparency Note about GPT-6.3 Astra & Muse Video 2
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(StudioColors.CyanSoft)
                .border(1.dp, StudioColors.Cyan.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Rounded.Info, contentDescription = null, tint = StudioColors.Cyan, modifier = Modifier.size(20.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(strings.honestyBannerTitle, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = StudioColors.Cyan)
                Text(strings.honestyBannerBody, fontSize = 12.sp, color = StudioColors.TextPrimary, lineHeight = 18.sp)
            }
        }

        // Section 1: On-Device GGUF Models
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(strings.sectionGguf, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            OutlinedButton(
                onClick = { ggufPicker.launch(arrayOf("*/*")) },
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.importGguf, fontSize = 10.sp)
            }
        }

        // Imported/Custom GGUF files not in preset catalog
        val catalogFileNames = Catalog.onDeviceGgufModels.map { it.fileName }.toSet()
        val extraFiles = state.downloadedFiles.filterNot { it.name in catalogFileNames }
        extraFiles.forEach { file ->
            val isLoaded = state.loadedGgufPath == file.absolutePath
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(StudioColors.Surface)
                    .border(1.dp, if (isLoaded) StudioColors.Emerald else StudioColors.Border, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(file.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text(formatBytes(file.length()), fontSize = 11.sp, color = StudioColors.TextMuted)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = { if (isLoaded) vm.unloadGguf() else vm.loadGguf(file) },
                        enabled = !state.isLoadingGguf,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isLoaded) StudioColors.Emerald else StudioColors.Cyan,
                            contentColor = Color(0xFF04121A)
                        )
                    ) {
                        Text(if (isLoaded) strings.unload else strings.load, fontSize = 11.sp)
                    }
                    IconButton(onClick = { vm.deleteGguf(file) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete, tint = StudioColors.Rose)
                    }
                }
            }
        }

        Catalog.onDeviceGgufModels.forEach { spec ->
            val localFile = state.downloadedFiles.firstOrNull { it.name == spec.fileName }
            val dl = state.downloads[spec.id]
            val isLoaded = localFile != null && state.loadedGgufPath == localFile.absolutePath

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(StudioColors.Surface)
                    .border(
                        1.dp,
                        if (isLoaded) StudioColors.Emerald else StudioColors.Border,
                        RoundedCornerShape(14.dp)
                    )
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(spec.name, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "${formatBytes(spec.sizeBytes)} · ${spec.minRamGb}GB+ RAM · ${spec.license}",
                            fontSize = 11.sp,
                            color = StudioColors.Cyan
                        )
                    }
                    if (isLoaded) BadgeChip(strings.loaded, StudioColors.Emerald)
                }
                Text(
                    if (state.settings.language == AppLanguage.ML) spec.descMl else spec.descEn,
                    fontSize = 12.sp,
                    color = StudioColors.TextSecondary,
                    lineHeight = 18.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    spec.tags.forEach { t -> BadgeChip(t, StudioColors.Violet) }
                }

                if (dl != null && dl.isRunning) {
                    val progress = if (dl.totalBytes > 0) (dl.bytesDownloaded.toFloat() / dl.totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                        color = StudioColors.Cyan,
                        trackColor = StudioColors.SurfaceHigh
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${formatBytes(dl.bytesDownloaded)} / ${formatBytes(dl.totalBytes)} (${formatBytes(dl.speedBps)}/s)",
                            fontSize = 11.sp,
                            color = StudioColors.TextMuted
                        )
                        OutlinedButton(onClick = { vm.cancelGgufDownload(spec.id) }) {
                            Text(strings.cancel, fontSize = 11.sp)
                        }
                    }
                } else if (localFile != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = { if (isLoaded) vm.unloadGguf() else vm.loadGguf(localFile) },
                            enabled = !state.isLoadingGguf,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isLoaded) StudioColors.Emerald else StudioColors.Cyan,
                                contentColor = Color(0xFF04121A)
                            )
                        ) {
                            if (state.isLoadingGguf) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Color(0xFF04121A))
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(if (isLoaded) strings.unload else strings.load, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = { vm.deleteGguf(localFile) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete, tint = StudioColors.Rose)
                        }
                    }
                } else {
                    if (dl?.error != null) {
                        Text("Error: ${dl.error}", fontSize = 11.sp, color = StudioColors.Rose)
                    }
                    Button(
                        onClick = { vm.startGgufDownload(spec) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = StudioColors.SurfaceHigh, contentColor = StudioColors.Cyan)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("${strings.download} (${formatBytes(spec.sizeBytes)})", fontSize = 12.sp)
                    }
                }
            }
        }

        // Section 2: Flagship Open-Weights & Companion APKs
        Spacer(Modifier.height(6.dp))
        Text(strings.sectionFlagship, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Catalog.flagshipCatalog.forEach { entry ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(StudioColors.Surface)
                    .border(1.dp, StudioColors.Border, RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.name, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text("${entry.category} · ${entry.sizeOrParams}", fontSize = 11.sp, color = StudioColors.Violet)
                    }
                    if (entry.highlight.isNotBlank()) BadgeChip(entry.highlight, StudioColors.Emerald)
                }
                Text(
                    if (state.settings.language == AppLanguage.ML) entry.descMl else entry.descEn,
                    fontSize = 12.sp,
                    color = StudioColors.TextSecondary,
                    lineHeight = 18.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BadgeChip(entry.license, StudioColors.Amber)
                    OutlinedButton(
                        onClick = { openUrl(entry.url) },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.openRepo, fontSize = 11.sp)
                    }
                }
            }
        }

        // Section 3: Free Self-Hosted Setup Commands
        Spacer(Modifier.height(6.dp))
        Text(strings.sectionSetupScripts, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Catalog.setupScripts.forEach { script ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(StudioColors.Surface)
                    .border(1.dp, StudioColors.Border, RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(script.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = StudioColors.Cyan)
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(script.command))
                            vm.showToast(strings.copied)
                        },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = strings.copy, tint = StudioColors.Cyan, modifier = Modifier.size(16.dp))
                    }
                }
                Text(
                    if (state.settings.language == AppLanguage.ML) script.descMl else script.descEn,
                    fontSize = 11.sp,
                    color = StudioColors.TextSecondary
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF06080D))
                        .padding(10.dp)
                ) {
                    Text(
                        script.command,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        color = Color(0xFF9AE6B4),
                        lineHeight = 15.sp
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1_000_000_000L -> "${"%.2f".format(bytes / 1_073_741_824.0)} GB"
    bytes >= 1_000_000L -> "${"%.1f".format(bytes / 1_048_576.0)} MB"
    bytes >= 1024L -> "${bytes / 1024L} KB"
    else -> "$bytes B"
}
