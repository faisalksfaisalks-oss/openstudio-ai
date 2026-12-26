package com.openstudio.ai.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.openstudio.ai.data.Catalog
import com.openstudio.ai.ui.StudioUiState
import com.openstudio.ai.ui.StudioViewModel
import com.openstudio.ai.ui.components.GlassCard
import com.openstudio.ai.ui.components.GlowBadge
import com.openstudio.ai.ui.theme.StudioColors

@Composable
fun ModelsScreen(
    state: StudioUiState,
    vm: StudioViewModel,
    openUrl: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var filter by remember { mutableStateOf("All") }
    val ggufPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importGgufFromUri(uri)
    }

    val filters = listOf("All", "Offline GGUF", "Flagship API", "Video AI", "Setup")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 106.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("Models Hub", fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
                Text("Offline GGUFs, Astra, Muse Video 2 & open weights", fontSize = 12.sp, color = StudioColors.TextSecondary)
            }
            OutlinedButton(
                onClick = { ggufPicker.launch(arrayOf("*/*")) },
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Import", fontSize = 11.sp)
            }
        }

        // Segmented Filter Pills
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            filters.forEach { f ->
                val selected = filter == f
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (selected) StudioColors.CyanSoft else StudioColors.Glass)
                        .border(1.dp, if (selected) StudioColors.Cyan else StudioColors.GlassBorderSubtle, RoundedCornerShape(50))
                        .clickable { filter = f }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(f, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (selected) StudioColors.Cyan else StudioColors.TextSecondary)
                }
            }
        }

        // Offline GGUF Section
        if (filter == "All" || filter == "Offline GGUF") {
            Text("ON-DEVICE OFFLINE (LLAMA.CPP)", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp, color = StudioColors.Cyan)

            val knownNames = Catalog.onDeviceGgufModels.map { it.fileName }.toSet()
            state.downloadedFiles.filterNot { it.name in knownNames }.forEach { file ->
                val isLoaded = state.loadedGgufPath == file.absolutePath
                GlassCard(cornerRadius = 16.dp, borderBrush = if (isLoaded) StudioColors.EmeraldGradient else StudioColors.CardStroke) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(file.name, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(formatBytes(file.length()), fontSize = 11.sp, color = StudioColors.TextMuted)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Button(
                                onClick = { if (isLoaded) vm.unloadGguf() else vm.loadGguf(file) },
                                enabled = !state.isLoadingGguf,
                                colors = ButtonDefaults.buttonColors(containerColor = if (isLoaded) StudioColors.Emerald else StudioColors.Cyan, contentColor = Color(0xFF04121A))
                            ) { Text(if (isLoaded) "Unload" else "Load", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                            IconButton(onClick = { vm.deleteGguf(file) }) { Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = StudioColors.Rose) }
                        }
                    }
                }
            }

            Catalog.onDeviceGgufModels.forEach { spec ->
                val localFile = state.downloadedFiles.firstOrNull { it.name == spec.fileName }
                val dl = state.downloads[spec.id]
                val isLoaded = localFile != null && state.loadedGgufPath == localFile.absolutePath

                GlassCard(
                    cornerRadius = 18.dp,
                    borderBrush = if (isLoaded) StudioColors.EmeraldGradient else Brush.linearGradient(listOf(Color(0x28FFFFFF), Color(0x10FFFFFF)))
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(spec.name, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("${formatBytes(spec.sizeBytes)} · ${spec.minRamGb}GB+ RAM · ${spec.license}", fontSize = 11.sp, color = StudioColors.Cyan)
                        }
                        if (isLoaded) GlowBadge("LOADED", StudioColors.Emerald)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(spec.desc, fontSize = 12.sp, color = StudioColors.TextSecondary, lineHeight = 17.sp)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        spec.tags.forEach { GlowBadge(it, StudioColors.Violet) }
                    }
                    Spacer(Modifier.height(10.dp))

                    if (dl != null && dl.isRunning) {
                        val progress = if (dl.totalBytes > 0) (dl.bytesDownloaded.toFloat() / dl.totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                            color = StudioColors.Cyan,
                            trackColor = StudioColors.GlassHigh
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${formatBytes(dl.bytesDownloaded)} / ${formatBytes(dl.totalBytes)} (${formatBytes(dl.speedBps)}/s)", fontSize = 11.sp, color = StudioColors.TextSecondary)
                            OutlinedButton(onClick = { vm.cancelGgufDownload(spec.id) }) { Text("Cancel", fontSize = 11.sp) }
                        }
                    } else if (localFile != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Button(
                                onClick = { if (isLoaded) vm.unloadGguf() else vm.loadGguf(localFile) },
                                enabled = !state.isLoadingGguf,
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = if (isLoaded) StudioColors.Emerald else StudioColors.Cyan, contentColor = Color(0xFF04121A))
                            ) {
                                if (state.isLoadingGguf) CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Color(0xFF04121A))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isLoaded) "Unload Model" else "Load into RAM", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            IconButton(onClick = { vm.deleteGguf(localFile) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = StudioColors.Rose)
                            }
                        }
                    } else {
                        if (dl?.error != null) Text("Error: ${dl.error}", fontSize = 11.sp, color = StudioColors.Rose)
                        Button(
                            onClick = { vm.startGgufDownload(spec) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = StudioColors.GlassHigh, contentColor = StudioColors.Cyan)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Download · ${formatBytes(spec.sizeBytes)}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Flagship API & Video AI Catalog
        val filteredCatalog = when (filter) {
            "All" -> Catalog.flagshipCatalog
            "Flagship API" -> Catalog.flagshipCatalog.filter { it.category == "Flagship API" }
            "Video AI" -> Catalog.flagshipCatalog.filter { it.category == "Video AI" }
            else -> emptyList()
        }
        if (filteredCatalog.isNotEmpty()) {
            Text("FLAGSHIP MODELS & ECOSYSTEM", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp, color = StudioColors.Magenta)
            filteredCatalog.forEach { entry ->
                val accent = if (entry.isFlagshipOfficial) StudioColors.Magenta else StudioColors.Cyan
                GlassCard(
                    cornerRadius = 18.dp,
                    borderBrush = Brush.linearGradient(listOf(accent.copy(alpha = if (entry.isFlagshipOfficial) 0.55f else 0.25f), Color(0x10FFFFFF)))
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.name, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("${entry.category} · ${entry.sizeOrParams}", fontSize = 11.sp, color = accent)
                        }
                        if (entry.highlight.isNotBlank()) GlowBadge(entry.highlight, if (entry.isFlagshipOfficial) StudioColors.Magenta else StudioColors.Emerald)
                    }
                    Spacer(Modifier.height(5.dp))
                    Text(entry.desc, fontSize = 12.sp, color = StudioColors.TextSecondary, lineHeight = 17.sp)
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        GlowBadge(entry.license, StudioColors.Amber)
                        OutlinedButton(onClick = { openUrl(entry.url) }, shape = RoundedCornerShape(10.dp)) {
                            Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Open", fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        // Self-Hosted Setup Commands
        if (filter == "All" || filter == "Setup") {
            Text("SELF-HOSTED SETUP COMMANDS", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp, color = StudioColors.Emerald)
            Catalog.setupScripts.forEach { script ->
                GlassCard(cornerRadius = 18.dp) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(script.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = StudioColors.Cyan)
                        IconButton(onClick = { clipboard.setText(AnnotatedString(script.command)); vm.showToast("Command copied!") }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = StudioColors.Cyan, modifier = Modifier.size(16.dp))
                        }
                    }
                    Text(script.desc, fontSize = 11.sp, color = StudioColors.TextSecondary)
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xCC04060A))
                            .border(1.dp, StudioColors.GlassBorderSubtle, RoundedCornerShape(12.dp))
                            .padding(10.dp)
                    ) {
                        Text(script.command, fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color(0xFF9AE6B4), lineHeight = 15.sp)
                    }
                }
            }
        }
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1_000_000_000L -> "${"%.2f".format(bytes / 1_073_741_824.0)} GB"
    bytes >= 1_000_000L -> "${"%.1f".format(bytes / 1_048_576.0)} MB"
    bytes >= 1024L -> "${bytes / 1024L} KB"
    else -> "$bytes B"
}
