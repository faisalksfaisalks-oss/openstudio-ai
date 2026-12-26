package com.openstudio.ai

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.openstudio.ai.model.StudioTab
import com.openstudio.ai.ui.StudioViewModel
import com.openstudio.ai.ui.components.AuroraBackground
import com.openstudio.ai.ui.components.OrbitalBrandLogo
import com.openstudio.ai.ui.components.SplashOverlay
import com.openstudio.ai.ui.screens.ChatScreen
import com.openstudio.ai.ui.screens.HomeScreen
import com.openstudio.ai.ui.screens.ModelsScreen
import com.openstudio.ai.ui.screens.SettingsScreen
import com.openstudio.ai.ui.screens.VideoScreen
import com.openstudio.ai.ui.theme.OpenStudioTheme
import com.openstudio.ai.ui.theme.StudioColors

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OpenStudioTheme {
                OpenStudioApp()
            }
        }
    }
}

@Composable
fun OpenStudioApp(vm: StudioViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var showSplash by remember { mutableStateOf(true) }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearToast()
    }

    val openUrl: (String) -> Unit = { url ->
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }

    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.material3.LocalContentColor provides StudioColors.TextPrimary
    ) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Persistent live motion-graphics aurora canvas
        AuroraBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Sleek minimal glass top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { vm.setTab(StudioTab.HOME) }
                ) {
                    OrbitalBrandLogo(size = 34.dp, strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "OpenStudio AI",
                            style = TextStyle(
                                brush = StudioColors.BrandGradient,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.3).sp
                            )
                        )
                        Text(
                            text = "ASTRA · MUSE 2 · OPEN SOURCE",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp,
                            color = StudioColors.TextSecondary
                        )
                    }
                }

                // Live glowing status dot pill
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(StudioColors.Glass)
                        .border(1.dp, StudioColors.GlassBorderSubtle, RoundedCornerShape(50))
                        .clickable { vm.setTab(StudioTab.SETTINGS) }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    state.settings.astraApiKey.isNotBlank() || state.settings.metaApiKey.isNotBlank() -> StudioColors.Magenta
                                    state.settings.cloudApiKey.isNotBlank() || state.loadedGgufPath.isNotBlank() -> StudioColors.Emerald
                                    else -> StudioColors.Cyan
                                }
                            )
                    )
                    Text("v2.0.1", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = StudioColors.TextPrimary)
                }
            }

            // Smooth animated screen transitions
            AnimatedContent(
                targetState = state.activeTab,
                transitionSpec = {
                    (fadeIn(tween(240)) + slideInVertically(tween(260)) { 18 }) togetherWith fadeOut(tween(180))
                },
                modifier = Modifier.weight(1f).fillMaxWidth(),
                label = "tab_content"
            ) { tab ->
                when (tab) {
                    StudioTab.HOME -> HomeScreen(state = state, vm = vm)
                    StudioTab.CHAT -> ChatScreen(state = state, vm = vm)
                    StudioTab.VIDEO -> VideoScreen(state = state, vm = vm, openUrl = openUrl)
                    StudioTab.MODELS -> ModelsScreen(state = state, vm = vm, openUrl = openUrl)
                    StudioTab.SETTINGS -> SettingsScreen(state = state, vm = vm, openUrl = openUrl)
                }
            }
        }

        // Snackbar above floating dock
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 86.dp, start = 16.dp, end = 16.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = StudioColors.GlassHigh,
                contentColor = StudioColors.TextPrimary,
                shape = RoundedCornerShape(14.dp)
            )
        }

        // Floating Glass Bottom Dock (5 tabs)
        val navItems = listOf(
            Triple(StudioTab.HOME, "Studio", Icons.Rounded.Home),
            Triple(StudioTab.CHAT, "Astra", Icons.Rounded.ChatBubble),
            Triple(StudioTab.VIDEO, "Muse 2", Icons.Rounded.MovieCreation),
            Triple(StudioTab.MODELS, "Models", Icons.Rounded.Memory),
            Triple(StudioTab.SETTINGS, "Keys", Icons.Rounded.Settings)
        )
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .fillMaxWidth()
                .height(66.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(Color(0xF50A0E19))
                .border(1.dp, StudioColors.CardStroke, RoundedCornerShape(26.dp))
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            navItems.forEach { (tab, label, icon) ->
                val selected = state.activeTab == tab
                val accent = when (tab) {
                    StudioTab.VIDEO -> StudioColors.Magenta
                    StudioTab.CHAT -> StudioColors.Cyan
                    else -> StudioColors.Cyan
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (selected) accent.copy(alpha = 0.20f) else Color.Transparent)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { vm.setTab(tab) }
                        .padding(vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (selected) accent else StudioColors.TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = label,
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                        color = if (selected) StudioColors.TextPrimary else StudioColors.TextSecondary,
                        maxLines = 1
                    )
                }
            }
        }

        // Animated Splash Reveal on Cold Launch
        AnimatedVisibility(
            visible = showSplash,
            exit = fadeOut(tween(420))
        ) {
            SplashOverlay(onFinished = { showSplash = false })
        }
    }
    }
}
