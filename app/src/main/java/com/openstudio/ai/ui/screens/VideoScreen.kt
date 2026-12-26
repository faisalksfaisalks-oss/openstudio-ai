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
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import com.openstudio.ai.data.UiStrings
import com.openstudio.ai.model.AppLanguage
import com.openstudio.ai.model.VideoBackend
import com.openstudio.ai.ui.StudioUiState
import com.openstudio.ai.ui.StudioViewModel
import com.openstudio.ai.ui.theme.StudioColors
import java.io.File

@Composable
fun VideoScreen(
    state: StudioUiState,
    strings: UiStrings,
    vm: StudioViewModel,
    openUrl: (String) -> Unit
) {
    val context = LocalContext.current
    var backend by remember { mutableStateOf(VideoBackend.LTX_2_5) }
    var prompt by remember { mutableStateOf("") }
    var negativePrompt by remember { mutableStateOf("blurry, distorted, low quality, watermark, static") }
    var startImageUri by remember { mutableStateOf<Uri?>(null) }
    var endImageUri by remember { mutableStateOf<Uri?>(null) }
    var aspectIndex by remember { mutableStateOf(0) }
    var durationSec by remember { mutableStateOf(2f) }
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioColors.Bg)
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header card
        Column {
            Text(strings.videoTitle, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = StudioColors.TextPrimary)
            Text(strings.videoSubtitle, fontSize = 12.sp, color = StudioColors.TextSecondary)
        }

        // Backend chips
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VideoBackend.entries.forEach { b ->
                val selected = backend == b
                FilterChip(
                    selected = selected,
                    onClick = { backend = b },
                    label = {
                        Text(
                            text = if (b.supportsAudio) "${b.title} ♪" else b.title,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = StudioColors.VioletSoft,
                        selectedLabelColor = Color(0xFFD8C8FF),
                        containerColor = StudioColors.Surface,
                        labelColor = StudioColors.TextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = StudioColors.Border,
                        selectedBorderColor = StudioColors.Violet
                    )
                )
            }
        }

        // Active backend description card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(StudioColors.Surface)
                .border(1.dp, StudioColors.Border, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(backend.title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = StudioColors.Cyan)
                Text(
                    if (state.settings.language == AppLanguage.ML) backend.subtitleMl else backend.subtitleEn,
                    fontSize = 11.sp,
                    color = StudioColors.TextSecondary
                )
            }
            if (backend.spaceUrl.isNotBlank()) {
                TextButton(onClick = { openUrl(backend.spaceUrl) }) {
                    Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.openSpaceBrowser, fontSize = 11.sp)
                }
            }
        }

        // Active video player (if any video exists)
        if (state.selectedVideoPath.isNotBlank() && File(state.selectedVideoPath).exists()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black)
                    .border(1.dp, StudioColors.Cyan.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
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
                        val targetUri = Uri.fromFile(File(state.selectedVideoPath))
                        if (vv.tag != state.selectedVideoPath) {
                            vv.tag = state.selectedVideoPath
                            vv.setVideoURI(targetUri)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioColors.Surface)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { vm.saveVideoToGallery(state.selectedVideoPath) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.saveToGallery, fontSize = 11.sp, maxLines = 1)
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
                                context.startActivity(Intent.createChooser(share, strings.share))
                            }.onFailure { vm.showToast("Share failed: ${it.message}") }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.share, fontSize = 11.sp, maxLines = 1)
                    }
                }
            }
        }

        // Custom Space / ComfyUI specific fields
        if (backend == VideoBackend.CUSTOM_SPACE) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(StudioColors.Surface)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = customSpaceUrl,
                    onValueChange = {
                        customSpaceUrl = it
                        vm.updateSettings { s -> s.copy(customSpaceUrl = it) }
                    },
                    label = { Text(strings.customSpaceLabel, fontSize = 12.sp) },
                    placeholder = { Text("https://huggingface.co/spaces/user/space", fontSize = 11.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { vm.probeCustomSpace(customSpaceUrl) }, modifier = Modifier.weight(1f)) {
                        Text(strings.probeSpace, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { if (customSpaceUrl.isNotBlank()) openUrl(customSpaceUrl) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(strings.openSpaceBrowser, fontSize = 12.sp)
                    }
                }
                if (state.spaceProbeResult.isNotBlank()) {
                    Text(state.spaceProbeResult, fontSize = 11.sp, color = StudioColors.Cyan, fontFamily = FontFamily.Monospace)
                }
            }
        } else {
            // Prompt input + AI Enhance
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(StudioColors.Surface)
                    .border(1.dp, StudioColors.Border, RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.promptLabel, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    TextButton(
                        onClick = { vm.enhanceVideoPrompt(prompt) { prompt = it } },
                        enabled = !state.isEnhancingPrompt && prompt.isNotBlank()
                    ) {
                        if (state.isEnhancingPrompt) {
                            CircularProgressIndicator(modifier = Modifier.size(13.dp), strokeWidth = 2.dp, color = StudioColors.Cyan)
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp), tint = StudioColors.Cyan)
                        }
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (state.isEnhancingPrompt) strings.enhancing else strings.enhancePrompt,
                            fontSize = 11.sp,
                            color = StudioColors.Cyan
                        )
                    }
                }
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    placeholder = { Text(strings.promptHint, fontSize = 12.sp, color = StudioColors.TextMuted) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 6,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = StudioColors.Violet,
                        unfocusedBorderColor = StudioColors.Border,
                        focusedContainerColor = StudioColors.SurfaceHigh,
                        unfocusedContainerColor = StudioColors.SurfaceHigh
                    )
                )

                // Image pickers
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    ImagePickerBox(
                        label = strings.startImage,
                        uri = startImageUri,
                        onPick = { startPicker.launch("image/*") },
                        onClear = { startImageUri = null },
                        modifier = Modifier.weight(1f)
                    )
                    if (backend == VideoBackend.LTX_2_TURBO) {
                        ImagePickerBox(
                            label = strings.endImage,
                            uri = endImageUri,
                            onPick = { endPicker.launch("image/*") },
                            onClear = { endImageUri = null },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (backend.requiresStartImage && startImageUri == null) {
                    Text(strings.imageRequiredForWan, fontSize = 11.sp, color = StudioColors.Amber)
                }
            }

            // Parameters card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(StudioColors.Surface)
                    .border(1.dp, StudioColors.Border, RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (backend != VideoBackend.WAN_2_2_FAST) {
                    Text("Aspect Ratio & Resolution", fontSize = 12.sp, color = StudioColors.TextSecondary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Catalog.aspectPresets.forEachIndexed { idx, preset ->
                            FilterChip(
                                selected = idx == aspectIndex,
                                onClick = { aspectIndex = idx },
                                label = { Text("${preset.label} (${preset.width}×${preset.height})", fontSize = 10.sp) }
                            )
                        }
                    }
                }

                if (backend == VideoBackend.LTX_2_5 || backend == VideoBackend.LTX_2_3 || backend == VideoBackend.WAN_2_2_FAST) {
                    Text("${strings.durationSec}: ${"%.1f".format(durationSec)}s", fontSize = 12.sp, color = StudioColors.TextPrimary)
                    Slider(
                        value = durationSec,
                        onValueChange = { durationSec = it },
                        valueRange = 1f..5f,
                        steps = 7,
                        colors = SliderDefaults.colors(thumbColor = StudioColors.Violet, activeTrackColor = StudioColors.Violet)
                    )
                }

                if (backend == VideoBackend.LTX_2_5) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.autoLength, fontSize = 12.sp)
                        Switch(checked = autoLength, onCheckedChange = { autoLength = it })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${strings.decoderLabel}:", fontSize = 12.sp, color = StudioColors.TextSecondary)
                        listOf("conv", "diffusion").forEach { dec ->
                            FilterChip(selected = decoder == dec, onClick = { decoder = dec }, label = { Text(dec, fontSize = 11.sp) })
                        }
                    }
                }

                if (backend == VideoBackend.LTX_2_TURBO) {
                    Text(strings.cameraLoraLabel, fontSize = 12.sp, color = StudioColors.TextSecondary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Catalog.ltx2TurboCameraLoras.forEach { lora ->
                            FilterChip(selected = cameraLora == lora, onClick = { cameraLora = lora }, label = { Text(lora, fontSize = 10.sp) })
                        }
                    }
                }

                if (backend == VideoBackend.WAN_2_2_FAST) {
                    Text("${strings.stepsLabel}: ${steps.toInt()}", fontSize = 12.sp)
                    Slider(value = steps, onValueChange = { steps = it }, valueRange = 4f..12f, steps = 7)
                    OutlinedTextField(
                        value = negativePrompt,
                        onValueChange = { negativePrompt = it },
                        label = { Text(strings.negativePromptLabel, fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 2
                    )
                }

                if (backend == VideoBackend.COMFY_UI) {
                    Text(strings.comfyWorkflowHint, fontSize = 11.sp, color = StudioColors.TextSecondary)
                    OutlinedTextField(
                        value = comfyJson,
                        onValueChange = {
                            comfyJson = it
                            vm.updateSettings { s -> s.copy(comfyWorkflowJson = it) }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 5,
                        maxLines = 10,
                        textStyle = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(strings.randomizeSeed, fontSize = 12.sp)
                        Spacer(Modifier.width(8.dp))
                        Switch(checked = randomizeSeed, onCheckedChange = { randomizeSeed = it })
                    }
                    if (!randomizeSeed) {
                        OutlinedTextField(
                            value = seedText,
                            onValueChange = { seedText = it.filter { c -> c.isDigit() } },
                            label = { Text(strings.seedLabel, fontSize = 10.sp) },
                            modifier = Modifier.width(120.dp),
                            singleLine = true
                        )
                    }
                }

                if (backend == VideoBackend.LTX_2_5 || backend == VideoBackend.LTX_2_3 || backend == VideoBackend.LTX_2_TURBO) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Server Gemma-4 Prompt Enhance", fontSize = 12.sp)
                        Switch(checked = enhanceOnServer, onCheckedChange = { enhanceOnServer = it })
                    }
                }
            }

            // Generate / Cancel button
            Button(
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
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (state.videoProgress.isGenerating) StudioColors.Rose else StudioColors.Violet,
                    contentColor = Color.White
                )
            ) {
                if (state.videoProgress.isGenerating) {
                    Icon(Icons.Rounded.Stop, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.stop, fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.generateVideo, fontWeight = FontWeight.Bold)
                }
            }

            // Progress / status banner
            if (state.videoProgress.statusText.isNotBlank()) {
                val err = state.videoProgress.isError
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (err) StudioColors.RoseSoft else StudioColors.CyanSoft)
                        .border(1.dp, if (err) StudioColors.Rose else StudioColors.Cyan.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (state.videoProgress.isGenerating) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = StudioColors.Cyan)
                        }
                        Text(
                            state.videoProgress.statusText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (err) StudioColors.Rose else StudioColors.Cyan
                        )
                    }
                    if (state.videoProgress.detailText.isNotBlank()) {
                        Text(state.videoProgress.detailText, fontSize = 11.sp, color = StudioColors.TextPrimary)
                    }
                }
            }
        }

        // Honest ZeroGPU quota hint
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(StudioColors.AmberSoft)
                .border(1.dp, StudioColors.Amber.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                .padding(10.dp)
        ) {
            Text(strings.hfQuotaHint, fontSize = 11.sp, color = StudioColors.Amber, lineHeight = 17.sp)
        }

        // History gallery
        Text(strings.savedVideos, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        if (state.videoHistory.isEmpty()) {
            Text(strings.noVideosYet, fontSize = 12.sp, color = StudioColors.TextMuted)
        } else {
            state.videoHistory.forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (state.selectedVideoPath == item.localPath) StudioColors.CyanSoft else StudioColors.Surface)
                        .border(1.dp, StudioColors.Border, RoundedCornerShape(12.dp))
                        .clickable { vm.selectVideo(item.localPath) }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.backendTitle, fontSize = 11.sp, color = StudioColors.Cyan, fontWeight = FontWeight.Bold)
                        Text(item.prompt, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text("${item.width}×${item.height} · ${item.durationSec}s · seed ${item.seed}", fontSize = 10.sp, color = StudioColors.TextMuted)
                    }
                    IconButton(onClick = { vm.deleteVideo(item) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete, tint = StudioColors.Rose)
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun ImagePickerBox(
    label: String,
    uri: Uri?,
    onPick: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val previewBitmap = remember(uri) {
        uri?.let {
            runCatching {
                context.contentResolver.openInputStream(it)?.use { ins -> BitmapFactory.decodeStream(ins) }
            }.getOrNull()
        }
    }
    Box(
        modifier = modifier
            .height(90.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(StudioColors.SurfaceHigh)
            .border(1.dp, StudioColors.Border, RoundedCornerShape(10.dp))
            .clickable { onPick() },
        contentAlignment = Alignment.Center
    ) {
        if (previewBitmap != null) {
            Image(
                bitmap = previewBitmap.asImageBitmap(),
                contentDescription = label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.7f))
                    .clickable { onClear() }
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text("✕", fontSize = 10.sp, color = Color.White)
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.Image, contentDescription = null, tint = StudioColors.TextSecondary, modifier = Modifier.size(22.dp))
                Spacer(Modifier.height(4.dp))
                Text(label, fontSize = 10.sp, color = StudioColors.TextSecondary)
            }
        }
    }
}
