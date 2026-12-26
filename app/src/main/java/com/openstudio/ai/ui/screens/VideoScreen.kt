package com.openstudio.ai.ui.screens

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import com.openstudio.ai.data.Catalog
import com.openstudio.ai.model.StudioTab
import com.openstudio.ai.model.VideoBackend
import com.openstudio.ai.ui.StudioUiState
import com.openstudio.ai.ui.StudioViewModel
import com.openstudio.ai.ui.components.GlassCard
import com.openstudio.ai.ui.components.GlowBadge
import com.openstudio.ai.ui.components.ShimmerGradientButton
import com.openstudio.ai.ui.components.VideoRenderOrb
import com.openstudio.ai.ui.theme.StudioColors
import java.io.File

@Composable
fun VideoScreen(
    state: StudioUiState,
    vm: StudioViewModel,
    openUrl: (String) -> Unit
) {
    val context = LocalContext.current
    val backend = VideoBackend.entries.firstOrNull { it.id == state.settings.selectedVideoBackendId }
        ?: VideoBackend.MUSE_VIDEO_2

    var prompt by remember { mutableStateOf("") }
    var negativePrompt by remember { mutableStateOf("blurry, distorted, low quality, watermark, static") }
    var startImageUri by remember { mutableStateOf<Uri?>(null) }
    var endImageUri by remember { mutableStateOf<Uri?>(null) }
    var aspectIndex by remember { mutableStateOf(0) }
    var durationSec by remember(backend) { mutableStateOf(if (backend == VideoBackend.MUSE_VIDEO_2) 8f else 3f) }
    var steps by remember { mutableStateOf(4f) }
    var seedText by remember { mutableStateOf("42") }
    var randomizeSeed by remember { mutableStateOf(true) }
    var autoLength by remember { mutableStateOf(false) }
    var enhanceOnServer by remember { mutableStateOf(true) }
    var decoder by remember { mutableStateOf("conv") }
    var cameraLora by remember { mutableStateOf("No LoRA") }
    var comfyJson by remember(state.settings.comfyWorkflowJson) { mutableStateOf(state.settings.comfyWorkflowJson) }
    var customSpaceUrl by remember(state.settings.customSpaceUrl) { mutableStateOf(state.settings.customSpaceUrl) }

    val startPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { startImageUri = it }
    val endPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { endImageUri = it }

    val aspect = Catalog.aspectPresets[aspectIndex]
    val maxDuration = if (backend == VideoBackend.MUSE_VIDEO_2) 30f else 5f
    val minDuration = if (backend == VideoBackend.MUSE_VIDEO_2) 4f else 1f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 106.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column {
            Text("Muse Video Studio", fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, color = StudioColors.TextPrimary)
            Text("Meta Muse Video 2 (official API) + free LTX-2.5 & Wan 2.2", fontSize = 12.sp, color = StudioColors.TextSecondary)
        }

        // Backend Strip
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VideoBackend.entries.forEach { b ->
                val selected = backend == b
                val accent = when {
                    b == VideoBackend.MUSE_VIDEO_2 -> StudioColors.Magenta
                    b.isLocal -> StudioColors.Amber
                    else -> StudioColors.Cyan
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (selected) accent.copy(alpha = 0.22f) else StudioColors.Glass)
                        .border(1.dp, if (selected) accent else StudioColors.GlassBorderSubtle, RoundedCornerShape(50))
                        .clickable { vm.updateSettings { s -> s.copy(selectedVideoBackendId = b.id) } }
                        .padding(horizontal = 13.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (b.supportsAudio) "${b.shortTitle} ♪" else b.shortTitle,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) accent else StudioColors.TextSecondary
                    )
                    GlowBadge(b.badge, if (b.badge == "FREE") StudioColors.Emerald else accent)
                }
            }
        }

        // Active Engine Card
        GlassCard(
            borderBrush = Brush.linearGradient(
                listOf(
                    (if (backend == VideoBackend.MUSE_VIDEO_2) StudioColors.Magenta else StudioColors.Cyan).copy(alpha = 0.55f),
                    Color(0x18FFFFFF)
                )
            )
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(backend.title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = StudioColors.TextPrimary)
                    Text(backend.subtitle, fontSize = 11.sp, color = StudioColors.TextSecondary)
                }
                if (backend.spaceUrl.isNotBlank()) {
                    TextButton(onClick = { openUrl(backend.spaceUrl) }) {
                        Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(15.dp), tint = StudioColors.Cyan)
                        Spacer(Modifier.width(3.dp))
                        Text("Docs", fontSize = 11.sp, color = StudioColors.Cyan)
                    }
                }
            }
            if (backend == VideoBackend.MUSE_VIDEO_2 && state.settings.metaApiKey.isBlank()) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(StudioColors.MagentaSoft)
                        .border(1.dp, StudioColors.Magenta.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .clickable { vm.setTab(StudioTab.SETTINGS) }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Tap to add your Meta Model API key in Settings (dev.meta.ai) — or pick LTX-2.5 above for free generation.",
                        fontSize = 11.sp,
                        color = StudioColors.TextPrimary,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        // Animated Render Orb OR Video Player Preview
        if (state.videoProgress.isGenerating) {
            VideoRenderOrb(
                statusText = state.videoProgress.statusText,
                detailText = state.videoProgress.detailText,
                elapsedSec = state.videoProgress.elapsedSec
            )
        } else if (state.selectedVideoPath.isNotBlank() && File(state.selectedVideoPath).exists()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.Black)
                    .border(1.dp, StudioColors.CardStroke, RoundedCornerShape(20.dp))
            ) {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            val mc = MediaController(ctx)
                            mc.setAnchorView(this)
                            setMediaController(mc)
                            setOnPreparedListener { mp ->
                                mp.isLooping = true
                                start()
                            }
                        }
                    },
                    update = { vv ->
                        if (vv.tag != state.selectedVideoPath) {
                            vv.tag = state.selectedVideoPath
                            vv.setVideoURI(Uri.fromFile(File(state.selectedVideoPath)))
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(250.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth().background(StudioColors.GlassHigh).padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = { vm.saveVideoToGallery(state.selectedVideoPath) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save MP4", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                val file = File(state.selectedVideoPath)
                                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "video/mp4"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(share, "Share Video"))
                            }.onFailure { vm.showToast("Share failed: ${it.message}") }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Share", fontSize = 12.sp)
                    }
                }
            }
        }

        if (backend == VideoBackend.CUSTOM_SPACE) {
            GlassCard {
                OutlinedTextField(
                    value = customSpaceUrl,
                    onValueChange = {
                        customSpaceUrl = it
                        vm.updateSettings { s -> s.copy(customSpaceUrl = it) }
                    },
                    label = { Text("Hugging Face Space / Gradio URL") },
                    placeholder = { Text("https://huggingface.co/spaces/user/space") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { vm.probeCustomSpace(customSpaceUrl) }, modifier = Modifier.weight(1f)) { Text("Check API") }
                    OutlinedButton(onClick = { if (customSpaceUrl.isNotBlank()) openUrl(customSpaceUrl) }, modifier = Modifier.weight(1f)) { Text("Open") }
                }
                if (state.spaceProbeResult.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(state.spaceProbeResult, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = StudioColors.Cyan)
                }
            }
        } else {
            // Prompt + Reference Image
            GlassCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Director Prompt", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { vm.enhanceVideoPrompt(prompt) { prompt = it } }, enabled = !state.isEnhancingPrompt && prompt.isNotBlank()) {
                        if (state.isEnhancingPrompt) CircularProgressIndicator(modifier = Modifier.size(13.dp), strokeWidth = 2.dp, color = StudioColors.Cyan)
                        else Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = StudioColors.Cyan, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (state.isEnhancingPrompt) "Enhancing..." else "AI Enhance", fontSize = 11.sp, color = StudioColors.Cyan)
                    }
                }
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    placeholder = {
                        Text(
                            if (backend == VideoBackend.MUSE_VIDEO_2)
                                "Night, neon rain-slick street. A runner stops beneath a glowing sign and whispers: \"We made it.\" Slow dolly push-in, distant traffic & rain."
                            else "A misty dawn over misty mountains, slow drone forward reveal, soft wind and birdsong...",
                            fontSize = 12.sp,
                            color = StudioColors.TextMuted
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = StudioColors.Magenta,
                        unfocusedBorderColor = StudioColors.GlassBorderSubtle,
                        focusedContainerColor = Color(0x66060912),
                        unfocusedContainerColor = Color(0x66060912)
                    )
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FramePickerCard(
                        label = if (backend == VideoBackend.MUSE_VIDEO_2) "Reference @Image1" else "Start Frame (I2V)",
                        uri = startImageUri,
                        onPick = { startPicker.launch("image/*") },
                        onClear = { startImageUri = null },
                        modifier = Modifier.weight(1f)
                    )
                    if (backend == VideoBackend.LTX_2_TURBO) {
                        FramePickerCard(
                            label = "End Frame",
                            uri = endImageUri,
                            onPick = { endPicker.launch("image/*") },
                            onClear = { endImageUri = null },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                if (backend.requiresStartImage && startImageUri == null) {
                    Spacer(Modifier.height(6.dp))
                    Text("Wan 2.2 Fast requires a Start Frame.", fontSize = 11.sp, color = StudioColors.Amber)
                }
            }

            // Visual Aspect Ratio Card Selector
            if (backend != VideoBackend.WAN_2_2_FAST) {
                GlassCard {
                    Text("Aspect Ratio", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = StudioColors.TextSecondary)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Catalog.aspectPresets.forEachIndexed { idx, preset ->
                            val selected = idx == aspectIndex
                            val rw = if (preset.width >= preset.height) 32 else (32 * preset.width / preset.height).coerceAtLeast(16)
                            val rh = if (preset.height > preset.width) 32 else (32 * preset.height / preset.width).coerceAtLeast(14)
                            Column(
                                modifier = Modifier
                                    .width(68.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) StudioColors.VioletSoft else Color(0x550A0E18))
                                    .border(1.dp, if (selected) StudioColors.Magenta else StudioColors.GlassBorderSubtle, RoundedCornerShape(12.dp))
                                    .clickable { aspectIndex = idx }
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(modifier = Modifier.height(34.dp), contentAlignment = Alignment.Center) {
                                    Box(
                                        modifier = Modifier
                                            .size(rw.dp, rh.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .border(1.5.dp, if (selected) StudioColors.Cyan else StudioColors.TextMuted, RoundedCornerShape(4.dp))
                                    )
                                }
                                Text(preset.label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (selected) StudioColors.TextPrimary else StudioColors.TextSecondary)
                            }
                        }
                    }
                }
            }

            // Duration & Engine Parameters
            GlassCard {
                if (backend != VideoBackend.LTX_2_TURBO) {
                    Text("Duration: ${durationSec.toInt()}s (${if (backend == VideoBackend.MUSE_VIDEO_2) "720p · 24fps · Audio" else "24fps"})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Slider(
                        value = durationSec.coerceIn(minDuration, maxDuration),
                        onValueChange = { durationSec = it },
                        valueRange = minDuration..maxDuration,
                        colors = SliderDefaults.colors(thumbColor = StudioColors.Magenta, activeTrackColor = StudioColors.Violet)
                    )
                }
                if (backend == VideoBackend.LTX_2_5) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Auto Length (≤15s)", fontSize = 12.sp)
                        Switch(checked = autoLength, onCheckedChange = { autoLength = it })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Decoder:", fontSize = 12.sp, color = StudioColors.TextSecondary)
                        listOf("conv", "diffusion").forEach { dec ->
                            FilterChip(selected = decoder == dec, onClick = { decoder = dec }, label = { Text(dec, fontSize = 11.sp) })
                        }
                    }
                }
                if (backend == VideoBackend.LTX_2_TURBO) {
                    Text("Camera Control LoRA", fontSize = 12.sp, color = StudioColors.TextSecondary)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Catalog.ltx2TurboCameraLoras.forEach { lora ->
                            FilterChip(selected = cameraLora == lora, onClick = { cameraLora = lora }, label = { Text(lora, fontSize = 10.sp) })
                        }
                    }
                }
                if (backend == VideoBackend.WAN_2_2_FAST) {
                    Text("Steps: ${steps.toInt()}", fontSize = 12.sp)
                    Slider(value = steps, onValueChange = { steps = it }, valueRange = 4f..12f, steps = 7)
                    OutlinedTextField(value = negativePrompt, onValueChange = { negativePrompt = it }, label = { Text("Negative Prompt") }, modifier = Modifier.fillMaxWidth(), maxLines = 2)
                }
                if (backend == VideoBackend.COMFY_UI) {
                    OutlinedTextField(
                        value = comfyJson,
                        onValueChange = {
                            comfyJson = it
                            vm.updateSettings { s -> s.copy(comfyWorkflowJson = it) }
                        },
                        label = { Text("ComfyUI Workflow JSON ({{PROMPT}}, {{SEED}})") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 5,
                        maxLines = 9,
                        textStyle = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    )
                }
                if (backend != VideoBackend.MUSE_VIDEO_2) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Randomize Seed", fontSize = 12.sp)
                            Spacer(Modifier.width(8.dp))
                            Switch(checked = randomizeSeed, onCheckedChange = { randomizeSeed = it })
                        }
                        if (!randomizeSeed) {
                            OutlinedTextField(
                                value = seedText,
                                onValueChange = { seedText = it.filter { c -> c.isDigit() } },
                                label = { Text("Seed") },
                                modifier = Modifier.width(110.dp),
                                singleLine = true
                            )
                        }
                    }
                }
                if (backend == VideoBackend.LTX_2_5 || backend == VideoBackend.LTX_2_3 || backend == VideoBackend.LTX_2_TURBO) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Server Gemma-4 Prompt Enhance", fontSize = 12.sp)
                        Switch(checked = enhanceOnServer, onCheckedChange = { enhanceOnServer = it })
                    }
                }
            }

            // Animated Shimmer CTA Button
            ShimmerGradientButton(
                text = if (state.videoProgress.isGenerating) "Cancel Render" else "Generate with ${backend.shortTitle}",
                brush = if (state.videoProgress.isGenerating) Brush.linearGradient(listOf(StudioColors.Rose, StudioColors.Magenta)) else StudioColors.MuseGradient,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    if (state.videoProgress.isGenerating) {
                        vm.cancelVideoGeneration()
                    } else {
                        vm.generateVideo(
                            backend = backend,
                            prompt = prompt,
                            negativePrompt = negativePrompt,
                            startImageUri = startImageUri,
                            endImageUri = endImageUri,
                            ratioCode = aspect.ratioCode,
                            width = aspect.width,
                            height = aspect.height,
                            durationSec = durationSec,
                            steps = steps.toInt(),
                            seed = seedText.toLongOrNull() ?: 42L,
                            randomizeSeed = randomizeSeed,
                            autoLength = autoLength,
                            enhanceOnServer = enhanceOnServer,
                            decoder = decoder,
                            cameraLora = cameraLora,
                            comfyWorkflowJson = comfyJson
                        )
                    }
                }
            )

            // Error / Completion Status
            if (!state.videoProgress.isGenerating && state.videoProgress.statusText.isNotBlank()) {
                val err = state.videoProgress.isError
                GlassCard(
                    cornerRadius = 14.dp,
                    containerColor = if (err) StudioColors.RoseSoft else StudioColors.EmeraldSoft,
                    borderBrush = Brush.linearGradient(listOf(if (err) StudioColors.Rose else StudioColors.Emerald, Color(0x14FFFFFF)))
                ) {
                    Text(state.videoProgress.statusText, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (err) StudioColors.Rose else StudioColors.Emerald)
                    if (state.videoProgress.detailText.isNotBlank()) {
                        Text(state.videoProgress.detailText, fontSize = 11.sp, color = StudioColors.TextPrimary)
                    }
                }
            }
        }

        // Video Reel Gallery
        Text("GENERATED REEL", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp, color = StudioColors.TextSecondary)
        if (state.videoHistory.isEmpty()) {
            Text("No videos rendered yet. Your saved MP4 clips will appear here.", fontSize = 12.sp, color = StudioColors.TextMuted)
        } else {
            state.videoHistory.forEach { item ->
                GlassCard(
                    cornerRadius = 16.dp,
                    containerColor = if (state.selectedVideoPath == item.localPath) StudioColors.CyanSoft else StudioColors.Glass,
                    onClick = { vm.selectVideo(item.localPath) }
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            GlowBadge(item.backendTitle, if (item.backendTitle.contains("Muse")) StudioColors.Magenta else StudioColors.Cyan)
                            Spacer(Modifier.height(4.dp))
                            Text(item.prompt, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text("${item.width}×${item.height} · ${item.durationSec.toInt()}s", fontSize = 10.sp, color = StudioColors.TextMuted)
                        }
                        IconButton(onClick = { vm.deleteVideo(item) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = StudioColors.Rose)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FramePickerCard(
    label: String,
    uri: Uri?,
    onPick: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val preview = remember(uri) {
        uri?.let { runCatching { context.contentResolver.openInputStream(it)?.use { ins -> BitmapFactory.decodeStream(ins) } }.getOrNull() }
    }
    Box(
        modifier = modifier
            .height(84.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x66060912))
            .border(1.dp, StudioColors.GlassBorderSubtle, RoundedCornerShape(14.dp))
            .clickable(onClick = onPick),
        contentAlignment = Alignment.Center
    ) {
        if (preview != null) {
            Image(bitmap = preview.asImageBitmap(), contentDescription = label, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .clickable(onClick = onClear)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text("✕", fontSize = 10.sp, color = Color.White)
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.Image, contentDescription = null, tint = StudioColors.TextSecondary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.height(3.dp))
                Text(label, fontSize = 10.sp, color = StudioColors.TextSecondary)
            }
        }
    }
}
