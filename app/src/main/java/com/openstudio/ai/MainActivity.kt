package com.openstudio.ai

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.openstudio.ai.data.Strings
import com.openstudio.ai.model.AppLanguage
import com.openstudio.ai.model.StudioTab
import com.openstudio.ai.ui.StudioViewModel
import com.openstudio.ai.ui.screens.ChatScreen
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
    val s = Strings.of(state.settings.language)
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearToast()
    }

    val openUrl: (String) -> Unit = { url ->
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        }
    }

    Scaffold(
        containerColor = StudioColors.Bg,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = StudioColors.SurfaceHigh,
                    contentColor = StudioColors.TextPrimary,
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioColors.NavBar)
                    .padding(top = 34.dp, bottom = 10.dp, start = 16.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(StudioColors.Cyan, StudioColors.Violet)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFF061018),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = s.appTitle,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = StudioColors.TextPrimary
                        )
                        Text(
                            text = "Open-Source LLM & Video",
                            fontSize = 10.sp,
                            color = StudioColors.Cyan
                        )
                    }
                }

                // 1-tap Malayalam / English toggle
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(StudioColors.SurfaceHigh)
                        .border(1.dp, StudioColors.Border, RoundedCornerShape(20.dp))
                        .clickable { vm.toggleLanguage() }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (state.settings.language == AppLanguage.ML) "മല / EN" else "EN / മല",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = StudioColors.TextPrimary
                    )
                }
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = StudioColors.NavBar,
                tonalElevation = 0.dp,
                modifier = Modifier.border(
                    width = 1.dp,
                    color = StudioColors.Border.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(topStart = 0.dp, topEnd = 0.dp)
                )
            ) {
                val items = listOf(
                    Triple(StudioTab.CHAT, s.tabChat, Icons.Rounded.ChatBubbleOutline),
                    Triple(StudioTab.VIDEO, s.tabVideo, Icons.Rounded.Videocam),
                    Triple(StudioTab.MODELS, s.tabModels, Icons.Rounded.Memory),
                    Triple(StudioTab.SETTINGS, s.tabSettings, Icons.Rounded.Settings)
                )
                items.forEach { (tab, label, icon) ->
                    NavigationBarItem(
                        selected = state.activeTab == tab,
                        onClick = { vm.setTab(tab) },
                        icon = { Icon(icon, contentDescription = label, modifier = Modifier.size(22.dp)) },
                        label = { Text(label, fontSize = 11.sp, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = StudioColors.Cyan,
                            selectedTextColor = StudioColors.Cyan,
                            indicatorColor = StudioColors.CyanSoft,
                            unselectedIconColor = StudioColors.TextSecondary,
                            unselectedTextColor = StudioColors.TextSecondary
                        )
                    )
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (state.activeTab) {
                StudioTab.CHAT -> ChatScreen(state = state, strings = s, vm = vm)
                StudioTab.VIDEO -> VideoScreen(state = state, strings = s, vm = vm, openUrl = openUrl)
                StudioTab.MODELS -> ModelsScreen(state = state, strings = s, vm = vm, openUrl = openUrl)
                StudioTab.SETTINGS -> SettingsScreen(state = state, strings = s, vm = vm, openUrl = openUrl)
            }
        }
    }
}
