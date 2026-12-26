package com.openstudio.ai.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.openstudio.ai.R
import com.openstudio.ai.model.StudioTab
import com.openstudio.ai.model.VideoBackend
import com.openstudio.ai.ui.StudioUiState
import com.openstudio.ai.ui.StudioViewModel
import com.openstudio.ai.ui.components.GlassCard
import com.openstudio.ai.ui.components.GlowBadge
import com.openstudio.ai.ui.components.OrbitalBrandLogo
import com.openstudio.ai.ui.components.ShimmerGradientButton
import com.openstudio.ai.ui.theme.StudioColors
import java.io.File

@Composable
fun HomeScreen(
    state: StudioUiState,
    vm: StudioViewModel
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Banner with custom artwork & orbital logo
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(450)) + slideInVertically(tween(500)) { -28 }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, StudioColors.CardStroke, RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(R.drawable.hero_banner),
                    contentDescription = "OpenStudio Hero",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xE805070D),
                                    Color(0xAA05070D),
                                    Color(0x3305070D)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OrbitalBrandLogo(size = 42.dp, strokeWidth = 2.dp)
                        GlowBadge("STUDIO v2.0", StudioColors.Cyan)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Create Without\nLimits",
                            style = TextStyle(
                                color = StudioColors.TextPrimary,
                                fontSize = 27.sp,
                                lineHeight = 31.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.6).sp
                            )
                        )
                        Text(
                            text = "GPT-6.3 Astra · Meta Muse Video 2 · Free Open AI",
                            fontSize = 11.sp,
                            color = StudioColors.TextSecondary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Flagship Feature Card 1: GPT-6.3 Astra
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(550, 90)) + slideInVertically(tween(550, 90)) { 36 }
        ) {
            ArtFeatureCard(
                imageRes = R.drawable.astra_card_art,
                badgeText = if (state.settings.astraApiKey.isNotBlank()) "KEY READY · BYOK" else "OFFICIAL API · BYOK",
                badgeColor = StudioColors.Cyan,
                title = "GPT-6.3 Astra",
                subtitle = "Flagship reasoning, coding & vision via OpenAI / OpenRouter API",
                accent = StudioColors.Cyan,
                onClick = { vm.launchAstraChat() }
            )
        }

        // Flagship Feature Card 2: Meta Muse Video 2
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(550, 160)) + slideInVertically(tween(550, 160)) { 36 }
        ) {
            ArtFeatureCard(
                imageRes = R.drawable.muse_card_art,
                badgeText = if (state.settings.metaApiKey.isNotBlank()) "KEY READY · 4–30s" else "OFFICIAL API · BYOK",
                badgeColor = StudioColors.Magenta,
                title = "Meta Muse Video 2",
                subtitle = "Cinema 720p video with synchronized dialogue, audio & 6 ratios",
                accent = StudioColors.Magenta,
                onClick = { vm.launchVideoBackend(VideoBackend.MUSE_VIDEO_2) }
            )
        }

        // Quick-Launch Free & Offline Row
        Text(
            text = "FREE & OPEN-SOURCE ENGINES",
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.4.sp,
            color = StudioColors.TextSecondary,
            modifier = Modifier.padding(top = 4.dp, start = 2.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickTile(
                icon = Icons.Rounded.MovieCreation,
                title = "LTX-2.5",
                subtitle = "Free Video+Audio",
                badge = "FREE",
                color = StudioColors.Violet,
                modifier = Modifier.weight(1f),
                onClick = { vm.launchVideoBackend(VideoBackend.LTX_2_5) }
            )
            QuickTile(
                icon = Icons.Rounded.Bolt,
                title = "GLM 5.3",
                subtitle = "1M Free Chat",
                badge = "\$0",
                color = StudioColors.Emerald,
                modifier = Modifier.weight(1f),
                onClick = { vm.launchFreeChat() }
            )
            QuickTile(
                icon = Icons.Rounded.Memory,
                title = "Offline AI",
                subtitle = if (state.loadedGgufPath.isNotBlank()) "Loaded" else "llama.cpp",
                badge = "GGUF",
                color = StudioColors.Amber,
                modifier = Modifier.weight(1f),
                onClick = { vm.setTab(StudioTab.MODELS) }
            )
        }

        // Dual action CTA
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ShimmerGradientButton(
                text = "Launch Astra",
                brush = StudioColors.AstraGradient,
                modifier = Modifier.weight(1f),
                onClick = { vm.launchAstraChat() }
            )
            ShimmerGradientButton(
                text = "Create Video",
                brush = StudioColors.MuseGradient,
                modifier = Modifier.weight(1f),
                onClick = { vm.setTab(StudioTab.VIDEO) }
            )
        }

        // Live Studio Metrics
        GlassCard(borderBrush = StudioColors.CardStroke) {
            Text(
                text = "STUDIO STATUS",
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.2.sp,
                color = StudioColors.Cyan
            )
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MetricCol("Chats", state.sessions.sumOf { it.messages.size }.toString(), StudioColors.Cyan)
                MetricCol("Videos", state.videoHistory.size.toString(), StudioColors.Magenta)
                MetricCol("GGUFs", state.downloadedFiles.size.toString(), StudioColors.Emerald)
                MetricCol(
                    "Local",
                    if (state.loadedGgufPath.isNotBlank()) File(state.loadedGgufPath).name.take(6) else "Idle",
                    StudioColors.Amber
                )
            }
        }

        // Honest Transparency Card
        GlassCard(
            containerColor = Color(0xAA0C1422),
            borderBrush = Brush.linearGradient(listOf(StudioColors.Cyan.copy(alpha = 0.35f), StudioColors.Violet.copy(alpha = 0.25f)))
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = StudioColors.Cyan, modifier = Modifier.size(18.dp))
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Honest Hybrid Architecture", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = StudioColors.TextPrimary)
                    Text(
                        "GPT-6.3 Astra & Meta Muse Video 2 are closed-source proprietary APIs — connected directly via your own API keys (BYOK). GLM 5.3, Nemotron 550B, Gemma 4, LTX-2.5, Wan 2.2 & offline llama.cpp are free / open-source.",
                        fontSize = 11.sp,
                        color = StudioColors.TextSecondary,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ArtFeatureCard(
    imageRes: Int,
    badgeText: String,
    badgeColor: Color,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(138.dp)
            .clip(RoundedCornerShape(22.dp))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
    ) {
        Image(
            painter = painterResource(imageRes),
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xEE060912), Color(0xBB060912), Color(0x11060912))
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlowBadge(badgeText, badgeColor)
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.22f))
                        .border(1.dp, accent.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.ArrowForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
            Column(modifier = Modifier.fillMaxWidth(0.72f)) {
                Text(
                    text = title,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = StudioColors.TextPrimary
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = StudioColors.TextSecondary,
                    lineHeight = 15.sp
                )
            }
        }
    }
}

@Composable
private fun QuickTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badge: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = modifier,
        cornerRadius = 18.dp,
        borderBrush = Brush.linearGradient(listOf(color.copy(alpha = 0.45f), Color(0x14FFFFFF))),
        onClick = onClick
    ) {
        GlowBadge(badge, color)
        Spacer(Modifier.height(10.dp))
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(6.dp))
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = StudioColors.TextPrimary, maxLines = 1)
        Text(subtitle, fontSize = 10.sp, color = StudioColors.TextSecondary, maxLines = 1)
    }
}

@Composable
private fun MetricCol(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = color)
        Text(label, fontSize = 10.sp, color = StudioColors.TextMuted)
    }
}
