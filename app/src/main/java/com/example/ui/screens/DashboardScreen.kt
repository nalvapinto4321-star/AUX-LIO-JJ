package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import java.util.Locale
import com.example.data.MainUiState
import com.example.data.OptimizationModuleId
import com.example.ui.components.CyberArcGauge
import com.example.ui.components.OptimizationModuleCard
import com.example.ui.theme.CyberCard
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberOrange
import com.example.ui.theme.ElectricYellow
import com.example.ui.theme.FlareOrange
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.SignalLime
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

@Composable
fun DashboardScreen(
    uiState: MainUiState,
    onToggleModule: (OptimizationModuleId) -> Unit,
    onToggleAllTurbo: () -> Unit,
    onOpenGamesTab: () -> Unit,
    onRunPing: () -> Unit,
    modifier: Modifier = Modifier
) {
    val telemetry = uiState.telemetry
    val modules = OptimizationModuleId.entries

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Futuristic JJ Hero Banner
        item(key = "hero") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = CutCornerShape(topStart = 20.dp, bottomEnd = 20.dp),
                color = CyberCard,
                border = BorderStroke(
                    1.2.dp,
                    Brush.linearGradient(
                        listOf(CyberOrange, ElectricYellow.copy(alpha = 0.7f), CyberOrange.copy(alpha = 0.3f))
                    )
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    CyberOrange.copy(alpha = 0.16f),
                                    Color.Transparent,
                                    ElectricYellow.copy(alpha = 0.10f)
                                )
                            )
                        )
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    2.dp,
                                    Brush.linearGradient(listOf(ElectricYellow, CyberOrange)),
                                    RoundedCornerShape(14.dp)
                                )
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.jj_logo_clean),
                                contentDescription = "Logotipo Auxílio JJ",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "AUXÍLIO JJ",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = ElectricYellow,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = CyberOrange.copy(alpha = 0.25f)
                                ) {
                                    Text(
                                        text = "2026",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = ElectricYellow,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "NÚCLEO CYBER // ${uiState.activeModuleCount}/${modules.size} ATIVOS",
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonAmber
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Prontidão Gamer: ${uiState.boostReadinessPercent}% • ${telemetry.networkLabel}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }

        // Real-Time Hardware Arc Gauges
        item(key = "gauges") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = CutCornerShape(topStart = 14.dp, bottomEnd = 14.dp),
                color = CyberCard.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, CyberCardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp, horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val fpsProgress = (telemetry.liveFps.toFloat() / telemetry.maxSupportedHz.coerceAtLeast(60f)).coerceIn(0f, 1f)
                    CyberArcGauge(
                        label = "FPS REAL",
                        valueText = "${telemetry.liveFps}",
                        unitText = "${telemetry.maxSupportedHz.toInt()}Hz",
                        progress = fpsProgress,
                        accentColor = ElectricYellow,
                        secondaryColor = CyberOrange
                    )

                    val freeGbText = String.format(Locale.getDefault(), "%.1fGB", telemetry.availableRamMb / 1024f)
                    CyberArcGauge(
                        label = "RAM USO",
                        valueText = "${telemetry.usedRamPercent}%",
                        unitText = freeGbText,
                        progress = telemetry.usedRamPercent / 100f,
                        accentColor = CyberOrange,
                        secondaryColor = NeonAmber
                    )

                    val pingVal = telemetry.pingMs
                    val pingProgress = if (pingVal != null) (1f - (pingVal / 200f)).coerceIn(0.15f, 1f) else 0.1f
                    CyberArcGauge(
                        label = "PING",
                        valueText = pingVal?.toString() ?: "--",
                        unitText = if (uiState.isPinging) "..." else "ms",
                        progress = pingProgress,
                        accentColor = NeonAmber,
                        secondaryColor = if (pingVal != null && pingVal < 60) SignalLime else ElectricYellow,
                        modifier = Modifier
                            .clip(RoundedCornerShape(44.dp))
                            .clickable(onClick = onRunPing)
                            .testTag("gauge_ping_button")
                    )

                    CyberArcGauge(
                        label = "CPU / TEMP",
                        valueText = "${telemetry.cpuCores}C",
                        unitText = if (telemetry.batteryTempC > 0f) "${telemetry.batteryTempC.toInt()}°C" else telemetry.cpuArch.take(5),
                        progress = if (telemetry.batteryTempC > 0f) (telemetry.batteryTempC / 55f).coerceIn(0.2f, 1f) else 0.65f,
                        accentColor = FlareOrange,
                        secondaryColor = ElectricYellow
                    )
                }
            }
        }

        // Master Turbo Button & Quick PRO Jump
        item(key = "master_actions") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1.45f)
                        .height(54.dp)
                        .testTag("master_turbo_button")
                        .clip(CutCornerShape(topStart = 14.dp, bottomEnd = 14.dp))
                        .clickable(onClick = onToggleAllTurbo),
                    shape = CutCornerShape(topStart = 14.dp, bottomEnd = 14.dp),
                    color = Color.Transparent,
                    border = BorderStroke(
                        1.5.dp,
                        if (uiState.allModulesEnabled) SignalLime else ElectricYellow
                    )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    if (uiState.allModulesEnabled) {
                                        listOf(CyberOrange, ElectricYellow)
                                    } else {
                                        listOf(Color(0xFF331B05), Color(0xFF4A2804))
                                    }
                                )
                            )
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = if (uiState.allModulesEnabled) VoidBlack else ElectricYellow,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (uiState.allModulesEnabled) "TURBO ATIVO (8/8)" else "ATIVAR TURBO TOTAL",
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                                color = if (uiState.allModulesEnabled) VoidBlack else ElectricYellow,
                                maxLines = 1
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(0.95f)
                        .height(54.dp)
                        .testTag("quick_open_games_button")
                        .clip(CutCornerShape(topStart = 14.dp, bottomEnd = 14.dp))
                        .clickable(onClick = onOpenGamesTab),
                    shape = CutCornerShape(topStart = 14.dp, bottomEnd = 14.dp),
                    color = CyberCard,
                    border = BorderStroke(1.2.dp, CyberOrange.copy(alpha = 0.8f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SportsEsports,
                            contentDescription = null,
                            tint = NeonAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "PRO (${uiState.pinnedGamePackages.size})",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                            color = TextPrimary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Section Label
        item(key = "section_modules") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "// MÓDULOS DE OTIMIZAÇÃO",
                    style = MaterialTheme.typography.titleSmall,
                    color = NeonAmber
                )
                Text(
                    text = "Toque na bolinha p/ ativar",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        }

        // All 8 Requested Optimization Modules with Dot Radio Toggles
        items(items = modules, key = { it.name }) { module ->
            val enabled = uiState.enabledModules[module] == true
            val liveLabel = when (module) {
                OptimizationModuleId.TURBO ->
                    "Prontidão: ${uiState.boostReadinessPercent}% • Jogos online"
                OptimizationModuleId.FPS_99 ->
                    "Tela: ${telemetry.currentRefreshHz.toInt()} Hz / Máx: ${telemetry.maxSupportedHz.toInt()} Hz"
                OptimizationModuleId.INTERNET ->
                    "${telemetry.networkLabel} • Ping: ${telemetry.pingMs?.let { "$it ms" } ?: "toque p/ testar"}${if (telemetry.isWifiLowLatencyLocked) " [LOCK]" else ""}"
                OptimizationModuleId.LAG ->
                    "Jank frames: ${telemetry.jankCount} • Economia de energia: ${if (telemetry.isPowerSaveMode) "ON" else "OFF"}"
                OptimizationModuleId.CPU ->
                    "${telemetry.cpuCores} núcleos • ${telemetry.cpuArch} • Térmico: ${telemetry.thermalStatusLabel}"
                OptimizationModuleId.RAM ->
                    "${telemetry.availableRamMb} MB livre / ${telemetry.totalRamMb} MB${if (telemetry.lastFreedRamMb > 0) " (+${telemetry.lastFreedRamMb}MB)" else ""}"
                OptimizationModuleId.CALIBRAR_TELA ->
                    if (uiState.calibration.touchSamples > 0 || uiState.calibration.lastCalibratedAt > 0L)
                        "Calibrado: %.1f ms • Score ${uiState.calibration.precisionScore}%".format(uiState.calibration.avgTouchLatencyMs)
                    else
                        "${telemetry.screenWidthPx}x${telemetry.screenHeightPx} • ${telemetry.screenDensityDpi} dpi"
                OptimizationModuleId.TELA_LISA ->
                    "Escala animação: ${telemetry.animatorScale}x • ${telemetry.maxSupportedHz.toInt()} Hz"
            }

            OptimizationModuleCard(
                module = module,
                icon = moduleIcon(module),
                liveMetricLabel = liveLabel,
                isEnabled = enabled,
                onToggle = { onToggleModule(module) }
            )
        }

        // Cyber Hacker Live Terminal Log
        item(key = "terminal") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                shape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp),
                color = VoidBlack.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, CyberOrange.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Terminal,
                            contentDescription = null,
                            tint = ElectricYellow,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "CONSOLE JJ // REGISTRO AO VIVO",
                            style = MaterialTheme.typography.titleSmall,
                            color = ElectricYellow
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    uiState.recentLogs.take(5).forEach { line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (line.contains("LIGADA") || line.contains("PRO LAUNCH")) NeonAmber else TextMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

private fun moduleIcon(id: OptimizationModuleId): ImageVector = when (id) {
    OptimizationModuleId.TURBO -> Icons.Rounded.RocketLaunch
    OptimizationModuleId.FPS_99 -> Icons.Rounded.Speed
    OptimizationModuleId.INTERNET -> Icons.Rounded.Wifi
    OptimizationModuleId.LAG -> Icons.Rounded.NetworkCheck
    OptimizationModuleId.CPU -> Icons.Rounded.Bolt
    OptimizationModuleId.RAM -> Icons.Rounded.Memory
    OptimizationModuleId.CALIBRAR_TELA -> Icons.Rounded.TouchApp
    OptimizationModuleId.TELA_LISA -> Icons.Rounded.Tune
}
