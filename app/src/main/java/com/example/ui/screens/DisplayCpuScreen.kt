package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MainUiState
import com.example.ui.theme.CyberCard
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberOrange
import com.example.ui.theme.ElectricYellow
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.SignalLime
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import kotlin.math.hypot
import kotlin.random.Random

@Composable
fun DisplayCpuScreen(
    uiState: MainUiState,
    onSaveCalibration: (avgMs: Float, minMs: Float, samples: Int, hits: Int, score: Int) -> Unit,
    onResetCalibration: () -> Unit,
    onRunPing: () -> Unit,
    onOpenDeveloperOptions: () -> Unit,
    onOpenDisplaySettings: () -> Unit,
    onOpenWifiSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val telemetry = uiState.telemetry
    var isCalibrating by remember { mutableStateOf(false) }
    var targetX by remember { mutableFloatStateOf(0.5f) }
    var targetY by remember { mutableFloatStateOf(0.5f) }
    var targetSpawnNs by remember { mutableLongStateOf(0L) }
    var hitCount by remember { mutableIntStateOf(0) }
    val samples = remember { mutableStateListOf<Float>() }
    var precisionSum by remember { mutableFloatStateOf(0f) }

    val totalTargets = 5

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Screen Calibration Radar Pad
        item(key = "calibrate_section") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = CutCornerShape(topStart = 18.dp, bottomEnd = 18.dp),
                color = CyberCard,
                border = BorderStroke(
                    1.4.dp,
                    Brush.linearGradient(listOf(CyberOrange, ElectricYellow))
                )
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TouchApp,
                            contentDescription = null,
                            tint = ElectricYellow,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "CALIBRAR TELA & TOQUE",
                                style = MaterialTheme.typography.headlineSmall,
                                color = ElectricYellow
                            )
                            Text(
                                text = "Teste real de resposta ao toque (ms) e precisão",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                color = TextSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Interactive Radar Pad
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp))
                            .background(VoidBlack)
                            .testTag("calibration_radar_pad")
                            .pointerInput(isCalibrating, targetX, targetY, hitCount) {
                                if (isCalibrating) {
                                    detectTapGestures { offset ->
                                        if (targetSpawnNs <= 0L) return@detectTapGestures
                                        val now = System.nanoTime()
                                        val reactionMs = ((now - targetSpawnNs) / 1_000_000f).coerceIn(1f, 2000f)
                                        val tx = size.width * targetX
                                        val ty = size.height * targetY
                                        val dist = hypot(offset.x - tx, offset.y - ty)
                                        val maxR = size.width.coerceAtLeast(1) * 0.25f
                                        val accuracy = (1f - (dist / maxR)).coerceIn(0.25f, 1f) * 100f

                                        samples.add(reactionMs)
                                        precisionSum += accuracy
                                        val nextHit = hitCount + 1
                                        hitCount = nextHit

                                        if (nextHit >= totalTargets) {
                                            isCalibrating = false
                                            val avg = samples.average().toFloat()
                                            val min = samples.minOrNull() ?: avg
                                            val score = (precisionSum / totalTargets).toInt().coerceIn(50, 100)
                                            onSaveCalibration(avg, min, samples.size, totalTargets, score)
                                        } else {
                                            targetX = 0.18f + Random.nextFloat() * 0.64f
                                            targetY = 0.20f + Random.nextFloat() * 0.60f
                                            targetSpawnNs = System.nanoTime()
                                        }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            // Crosshair grid
                            val gridColor = CyberOrange.copy(alpha = 0.16f)
                            drawLine(gridColor, Offset(size.width / 2, 0f), Offset(size.width / 2, size.height), 1f)
                            drawLine(gridColor, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 1f)
                            drawCircle(
                                color = CyberOrange.copy(alpha = 0.18f),
                                radius = size.minDimension * 0.32f,
                                style = Stroke(width = 1.2f)
                            )
                            drawCircle(
                                color = ElectricYellow.copy(alpha = 0.14f),
                                radius = size.minDimension * 0.45f,
                                style = Stroke(width = 1f)
                            )

                            if (isCalibrating) {
                                val cx = size.width * targetX
                                val cy = size.height * targetY
                                drawCircle(
                                    color = CyberOrange.copy(alpha = 0.35f),
                                    radius = 30.dp.toPx(),
                                    center = Offset(cx, cy),
                                    style = Stroke(width = 2.dp.toPx())
                                )
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        listOf(ElectricYellow, CyberOrange),
                                        center = Offset(cx, cy),
                                        radius = 18.dp.toPx()
                                    ),
                                    radius = 18.dp.toPx(),
                                    center = Offset(cx, cy)
                                )
                                drawLine(
                                    color = VoidBlack,
                                    start = Offset(cx - 8.dp.toPx(), cy),
                                    end = Offset(cx + 8.dp.toPx(), cy),
                                    strokeWidth = 2.dp.toPx()
                                )
                                drawLine(
                                    color = VoidBlack,
                                    start = Offset(cx, cy - 8.dp.toPx()),
                                    end = Offset(cx, cy + 8.dp.toPx()),
                                    strokeWidth = 2.dp.toPx()
                                )
                            }
                        }

                        if (!isCalibrating) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (uiState.calibration.lastCalibratedAt > 0L)
                                        "SCORE ${uiState.calibration.precisionScore}%"
                                    else
                                        "PRONTO PARA CALIBRAR",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = ElectricYellow
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (uiState.calibration.lastCalibratedAt > 0L)
                                        "Média %.0f ms • Mín %.0f ms".format(
                                            uiState.calibration.avgTouchLatencyMs,
                                            uiState.calibration.minTouchLatencyMs
                                        )
                                    else
                                        "Toque em $totalTargets alvos brilhantes",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(10.dp),
                                contentAlignment = Alignment.TopStart
                            ) {
                                Text(
                                    text = "ALVO ${hitCount + 1}/$totalTargets — TOQUE RÁPIDO!",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ElectricYellow
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                samples.clear()
                                hitCount = 0
                                precisionSum = 0f
                                targetX = 0.25f + Random.nextFloat() * 0.5f
                                targetY = 0.28f + Random.nextFloat() * 0.44f
                                targetSpawnNs = System.nanoTime()
                                isCalibrating = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("start_calibration_button"),
                            shape = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyberOrange,
                                contentColor = VoidBlack
                            )
                        ) {
                            Text("INICIAR CALIBRAÇÃO", style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp))
                        }
                        OutlinedButton(
                            onClick = {
                                isCalibrating = false
                                onResetCalibration()
                            },
                            modifier = Modifier.height(48.dp),
                            shape = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp),
                            border = BorderStroke(1.dp, CyberCardBorder)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Redefinir", tint = NeonAmber)
                        }
                    }
                }
            }
        }

        // Display & Tela Lisa Info
        item(key = "display_panel") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = CutCornerShape(topStart = 14.dp, bottomEnd = 14.dp),
                color = CyberCard,
                border = BorderStroke(1.dp, CyberCardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Speed, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(18.dp))
                        Text("TELA LISA & TAXA DE ATUALIZAÇÃO", style = MaterialTheme.typography.titleSmall, color = NeonAmber)
                    }
                    StatLine("Taxa Atual / Máxima", "${telemetry.currentRefreshHz.toInt()} Hz / ${telemetry.maxSupportedHz.toInt()} Hz", ElectricYellow)
                    StatLine("Modos Suportados", telemetry.supportedModesHz.joinToString(" • ") { "${it.toInt()}Hz" }, TextPrimary)
                    StatLine("Resolução / DPI", "${telemetry.screenWidthPx} x ${telemetry.screenHeightPx} (${telemetry.screenDensityDpi} dpi)", TextPrimary)
                    StatLine(
                        "Escala de Animação",
                        if (telemetry.animatorScale <= 0.5f) "${telemetry.animatorScale}x (ULTRA LISA)" else "${telemetry.animatorScale}x (Reduza p/ 0.5x)",
                        if (telemetry.animatorScale <= 0.5f) SignalLime else NeonAmber
                    )
                }
            }
        }

        // CPU, RAM & Battery Real Telemetry
        item(key = "cpu_battery_panel") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = CutCornerShape(topStart = 14.dp, bottomEnd = 14.dp),
                color = CyberCard,
                border = BorderStroke(1.dp, CyberCardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null, tint = CyberOrange, modifier = Modifier.size(18.dp))
                        Text("CPU, TÉRMICO & BATERIA", style = MaterialTheme.typography.titleSmall, color = CyberOrange)
                    }
                    StatLine("Processador", "${telemetry.cpuCores} núcleos • ${telemetry.cpuArch}", ElectricYellow)
                    StatLine("Status Térmico", telemetry.thermalStatusLabel, if (telemetry.thermalStatusLabel.contains("Frio")) SignalLime else NeonAmber)
                    StatLine("Bateria / Temp", "${telemetry.batteryPercent}% • ${if (telemetry.batteryTempC > 0f) "${telemetry.batteryTempC}°C" else "N/A"}${if (telemetry.isCharging) " (Carregando)" else ""}", TextPrimary)
                    StatLine("Memória RAM", "${telemetry.availableRamMb} MB livre de ${telemetry.totalRamMb} MB", TextPrimary)

                    LinearProgressIndicator(
                        progress = { telemetry.usedRamPercent / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = CyberOrange,
                        trackColor = Color(0xFF2B1D0F)
                    )

                    if (telemetry.cpuFreqsMhz.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "CLOCK REAL POR NÚCLEO (MHz)",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            telemetry.cpuFreqsMhz.take(4).forEachIndexed { idx, mhz ->
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    color = VoidBlack,
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, CyberOrange.copy(alpha = 0.35f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text("C$idx", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                        Text("$mhz", style = MaterialTheme.typography.labelMedium, color = ElectricYellow)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Real Network Ping Test + System Shortcuts
        item(key = "shortcuts_panel") {
            Text(
                text = "// AJUSTES REAIS DO SISTEMA",
                style = MaterialTheme.typography.titleSmall,
                color = NeonAmber
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ShortcutTile(
                    icon = Icons.Rounded.NetworkCheck,
                    title = "Testar Ping Real Agora",
                    subtitle = telemetry.pingMs?.let { "Última medição: $it ms (${telemetry.networkLabel})" } ?: "Medir latência TCP real",
                    onClick = onRunPing,
                    testTag = "btn_test_ping_real"
                )
                ShortcutTile(
                    icon = Icons.Rounded.Build,
                    title = "Opções do Desenvolvedor",
                    subtitle = "Reduza escalas de animação para 0.5x (Tela Lisa real)",
                    onClick = onOpenDeveloperOptions,
                    testTag = "btn_open_dev_options"
                )
                ShortcutTile(
                    icon = Icons.Rounded.DisplaySettings,
                    title = "Taxa de Atualização da Tela",
                    subtitle = "Ative 90Hz / 120Hz no sistema se disponível",
                    onClick = onOpenDisplaySettings,
                    testTag = "btn_open_display_settings"
                )
                ShortcutTile(
                    icon = Icons.Rounded.Wifi,
                    title = "Configurações de Wi-Fi & DNS",
                    subtitle = "Troque para rede 5GHz ou DNS privado rápido",
                    onClick = onOpenWifiSettings,
                    testTag = "btn_open_wifi_settings"
                )
                ShortcutTile(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = "Economia de Bateria",
                    subtitle = if (telemetry.isPowerSaveMode) "ATENÇÃO: Economia ativa — pode limitar FPS!" else "Desativada (desempenho livre)",
                    onClick = onOpenBatterySettings,
                    testTag = "btn_open_battery_settings"
                )
            }
        }
    }
}

@Composable
private fun StatLine(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = valueColor
        )
    }
}

@Composable
private fun ShortcutTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clip(CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp))
            .clickable(onClick = onClick),
        shape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp),
        color = CyberCard,
        border = BorderStroke(1.dp, CyberCardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(CyberOrange.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = ElectricYellow, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(text = subtitle, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = TextMuted)
            }
        }
    }
}
