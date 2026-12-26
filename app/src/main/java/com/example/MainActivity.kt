package com.example

import android.os.Bundle
import android.view.Choreographer
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.OptimizationModuleId
import com.example.data.ToggleBannerEvent
import com.example.ui.components.CyberHudBackground
import com.example.ui.components.ProBoostOverlay
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DisplayCpuScreen
import com.example.ui.screens.ProGamesScreen
import com.example.ui.theme.AuxilioJJTheme
import com.example.ui.theme.CyberCardActive
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberOrange
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.ElectricYellow
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private var frameCount = 0
    private var pendingJank = 0
    private var lastFpsTimestampNs = 0L
    private var lastFrameNs = 0L
    private var isMonitoringFrames = false
    private var lastAppliedHighHz: Boolean? = null

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!isMonitoringFrames) return
            if (lastFpsTimestampNs == 0L) {
                lastFpsTimestampNs = frameTimeNanos
                lastFrameNs = frameTimeNanos
            }
            val deltaFrameMs = (frameTimeNanos - lastFrameNs) / 1_000_000f
            if (deltaFrameMs > 34f) {
                pendingJank++
            }
            lastFrameNs = frameTimeNanos
            frameCount++

            val elapsedNs = frameTimeNanos - lastFpsTimestampNs
            if (elapsedNs >= 1_000_000_000L) {
                val fps = ((frameCount * 1_000_000_000.0) / elapsedNs).toInt()
                viewModel.updateLiveFps(fps, pendingJank)
                frameCount = 0
                pendingJank = 0
                lastFpsTimestampNs = frameTimeNanos
            }
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            AuxilioJJTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val toastEvent by viewModel.toastQueue.collectAsStateWithLifecycle()

                // Real Android Toast whenever any module is turned ON or OFF
                LaunchedEffect(toastEvent?.first) {
                    toastEvent?.let { (id, text) ->
                        Toast.makeText(this@MainActivity, text, Toast.LENGTH_SHORT).show()
                        viewModel.consumeToast(id)
                    }
                }

                // Auto-dismiss glowing top HUD banner after 2.6 seconds
                LaunchedEffect(uiState.bannerEvent?.id) {
                    if (uiState.bannerEvent != null) {
                        delay(2600L)
                        viewModel.dismissBanner()
                    }
                }

                // Sync real window refresh rate preference only when toggled
                val wantHighHz = uiState.enabledModules[OptimizationModuleId.FPS_99] == true ||
                    uiState.enabledModules[OptimizationModuleId.TELA_LISA] == true ||
                    uiState.enabledModules[OptimizationModuleId.TURBO] == true
                LaunchedEffect(wantHighHz) {
                    if (lastAppliedHighHz != wantHighHz) {
                        lastAppliedHighHz = wantHighHz
                        viewModel.engine.applyPreferredRefreshRate(this@MainActivity, wantHighHz)
                    }
                }

                BackHandler(enabled = uiState.selectedTab != 0) {
                    viewModel.selectTab(0)
                }

                val navItems = listOf(
                    NavDestination(0, "PAINEL", Icons.Rounded.Dashboard, "nav_painel"),
                    NavDestination(1, "JOGOS PRO", Icons.Rounded.SportsEsports, "nav_jogos"),
                    NavDestination(2, "TELA & CPU", Icons.Rounded.Speed, "nav_tela")
                )

                CyberHudBackground {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useRail = maxWidth >= 600.dp

                        Scaffold(
                            containerColor = Color.Transparent,
                            contentWindowInsets = WindowInsets.navigationBars,
                            bottomBar = {
                                if (!useRail) {
                                    NavigationBar(
                                        containerColor = DeepObsidian.copy(alpha = 0.96f),
                                        tonalElevation = 0.dp,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        navItems.forEach { item ->
                                            val selected = uiState.selectedTab == item.index
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { viewModel.selectTab(item.index) },
                                                icon = {
                                                    Icon(
                                                        imageVector = item.icon,
                                                        contentDescription = item.label
                                                    )
                                                },
                                                label = {
                                                    Text(
                                                        text = item.label,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontSize = 9.sp,
                                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                        )
                                                    )
                                                },
                                                colors = NavigationBarItemDefaults.colors(
                                                    selectedIconColor = VoidBlack,
                                                    selectedTextColor = ElectricYellow,
                                                    indicatorColor = CyberOrange,
                                                    unselectedIconColor = TextMuted,
                                                    unselectedTextColor = TextMuted
                                                ),
                                                modifier = Modifier.testTag(item.testTag)
                                            )
                                        }
                                    }
                                }
                            }
                        ) { innerPadding ->
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                                    .statusBarsPadding()
                            ) {
                                if (useRail) {
                                    NavigationRail(
                                        containerColor = DeepObsidian.copy(alpha = 0.95f),
                                        modifier = Modifier.fillMaxHeight()
                                    ) {
                                        navItems.forEach { item ->
                                            val selected = uiState.selectedTab == item.index
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = { viewModel.selectTab(item.index) },
                                                icon = {
                                                    Icon(item.icon, contentDescription = item.label)
                                                },
                                                label = {
                                                    Text(
                                                        item.label,
                                                        style = MaterialTheme.typography.labelSmall
                                                    )
                                                },
                                                colors = NavigationRailItemDefaults.colors(
                                                    selectedIconColor = VoidBlack,
                                                    selectedTextColor = ElectricYellow,
                                                    indicatorColor = CyberOrange,
                                                    unselectedIconColor = TextMuted,
                                                    unselectedTextColor = TextMuted
                                                ),
                                                modifier = Modifier.testTag(item.testTag)
                                            )
                                        }
                                    }
                                }

                                Box(
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .widthIn(max = 680.dp)
                                    ) {
                                        when (uiState.selectedTab) {
                                            0 -> DashboardScreen(
                                                uiState = uiState,
                                                onToggleModule = { viewModel.toggleModule(it, this@MainActivity) },
                                                onToggleAllTurbo = { viewModel.toggleAllModulesTurbo(this@MainActivity) },
                                                onOpenGamesTab = { viewModel.selectTab(1) },
                                                onRunPing = { viewModel.runPingCheck() }
                                            )
                                            1 -> ProGamesScreen(
                                                uiState = uiState,
                                                onSearchChange = viewModel::updateSearchQuery,
                                                onToggleOnlyGamesFilter = viewModel::toggleOnlyGamesFilter,
                                                onRefreshApps = viewModel::loadInstalledApps,
                                                onTogglePinGame = viewModel::togglePinGame,
                                                onLaunchGamePro = { viewModel.launchGameWithProBoost(it, this@MainActivity) },
                                                onOpenAppSettings = viewModel::openAppDetails
                                            )
                                            2 -> DisplayCpuScreen(
                                                uiState = uiState,
                                                onSaveCalibration = viewModel::saveCalibrationResult,
                                                onResetCalibration = viewModel::resetCalibration,
                                                onRunPing = { viewModel.runPingCheck() },
                                                onOpenDeveloperOptions = viewModel::openDeveloperOptions,
                                                onOpenDisplaySettings = viewModel::openDisplaySettings,
                                                onOpenWifiSettings = viewModel::openWifiSettings,
                                                onOpenBatterySettings = viewModel::openBatterySettings
                                            )
                                        }
                                    }

                                    // Floating Cyber Status Banner ("LIGADA COM SUCESSO" / "DESLIGADA COM SUCESSO")
                                    StatusConfirmationBanner(
                                        event = uiState.bannerEvent,
                                        onDismiss = viewModel::dismissBanner,
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .padding(horizontal = 16.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }

                        // Full-screen Pro Boost Launch Overlay
                        ProBoostOverlay(
                            state = uiState.boostOverlay,
                            onDismiss = viewModel::dismissBoostOverlay
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        isMonitoringFrames = true
        lastFpsTimestampNs = 0L
        frameCount = 0
        pendingJank = 0
        Choreographer.getInstance().postFrameCallback(frameCallback)
        viewModel.setAppForeground(true)
    }

    override fun onPause() {
        super.onPause()
        isMonitoringFrames = false
        Choreographer.getInstance().removeFrameCallback(frameCallback)
        viewModel.setAppForeground(false)
    }
}

private data class NavDestination(
    val index: Int,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

@Composable
private fun StatusConfirmationBanner(
    event: ToggleBannerEvent?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = event != null,
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut(),
        modifier = modifier
    ) {
        event?.let { ev ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .testTag("toggle_status_banner")
                    .clickable(onClick = onDismiss),
                shape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp),
                color = CyberCardActive,
                border = BorderStroke(
                    1.6.dp,
                    if (ev.isEnabled) ElectricYellow else CyberOrange.copy(alpha = 0.7f)
                ),
                shadowElevation = 10.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (ev.isEnabled) CyberOrange.copy(alpha = 0.2f) else Color.Transparent
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Start
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(if (ev.isEnabled) ElectricYellow else CyberCardBorder),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (ev.isEnabled) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (ev.isEnabled) VoidBlack else NeonAmber,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${ev.moduleTitle.uppercase()} • ${ev.message}",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                            color = if (ev.isEnabled) ElectricYellow else TextPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = ev.detail,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                            color = TextSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
