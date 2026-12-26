package com.example.data

import android.graphics.drawable.Drawable

enum class OptimizationModuleId(
    val title: String,
    val subtitle: String,
    val badgeTag: String,
    val defaultEnabled: Boolean = false
) {
    TURBO(
        title = "Otimização Turbo",
        subtitle = "Prioridade total e limpeza rápida para todos os jogos online.",
        badgeTag = "GLOBAL"
    ),
    FPS_99(
        title = "99 FPS",
        subtitle = "Solicita a maior taxa de atualização suportada pela tela.",
        badgeTag = "REFRESH"
    ),
    INTERNET(
        title = "Otimização de Internet",
        subtitle = "Modo Wi-Fi de baixa latência e diagnóstico real de ping.",
        badgeTag = "REDE"
    ),
    LAG(
        title = "Otimização de Lag",
        subtitle = "Reduz processos em segundo plano e monitora travamentos.",
        badgeTag = "FLUIDEZ"
    ),
    CPU(
        title = "Otimização de CPU",
        subtitle = "Prioriza threads de execução e monitora temperatura e núcleos.",
        badgeTag = "NÚCLEO"
    ),
    RAM(
        title = "Otimização de RAM",
        subtitle = "Libera memória cached e limpa resíduos temporários do app.",
        badgeTag = "MEMÓRIA"
    ),
    CALIBRAR_TELA(
        title = "Calibrar Tela",
        subtitle = "Ativa perfil de resposta rápida e validação real do toque.",
        badgeTag = "TOQUE"
    ),
    TELA_LISA(
        title = "Tela Lisa",
        subtitle = "Suavização gráfica por hardware e checagem de animações.",
        badgeTag = "SMOOTH"
    )
}

data class DeviceTelemetry(
    val totalRamMb: Long = 0L,
    val availableRamMb: Long = 0L,
    val usedRamPercent: Int = 0,
    val isLowMemory: Boolean = false,
    val lastFreedRamMb: Long = 0L,
    val liveFps: Int = 60,
    val jankCount: Int = 0,
    val currentRefreshHz: Float = 60f,
    val maxSupportedHz: Float = 60f,
    val supportedModesHz: List<Float> = listOf(60f),
    val pingMs: Int? = null,
    val networkLabel: String = "Verificando...",
    val isWifiConnected: Boolean = false,
    val downloadBandwidthKbps: Int = 0,
    val cpuCores: Int = Runtime.getRuntime().availableProcessors(),
    val cpuArch: String = "ARM64",
    val cpuFreqsMhz: List<Int> = emptyList(),
    val batteryPercent: Int = 100,
    val batteryTempC: Float = 0f,
    val isCharging: Boolean = false,
    val isPowerSaveMode: Boolean = false,
    val animatorScale: Float = 1f,
    val thermalStatusLabel: String = "Normal",
    val screenWidthPx: Int = 0,
    val screenHeightPx: Int = 0,
    val screenDensityDpi: Int = 0,
    val isWifiLowLatencyLocked: Boolean = false
)

data class InstalledGameInfo(
    val packageName: String,
    val appName: String,
    val isDetectedGame: Boolean,
    val versionName: String,
    val icon: Drawable? = null
)

data class CalibrationMetrics(
    val avgTouchLatencyMs: Float = 0f,
    val minTouchLatencyMs: Float = 0f,
    val touchSamples: Int = 0,
    val targetsHit: Int = 0,
    val precisionScore: Int = 0,
    val lastCalibratedAt: Long = 0L
)

data class ToggleBannerEvent(
    val id: Long,
    val moduleTitle: String,
    val isEnabled: Boolean,
    val message: String,
    val detail: String
)

data class BoostOverlayState(
    val isVisible: Boolean = false,
    val targetGameName: String = "",
    val targetPackage: String = "",
    val progress: Float = 0f,
    val logs: List<String> = emptyList(),
    val isComplete: Boolean = false,
    val launchError: String? = null
)

data class MainUiState(
    val enabledModules: Map<OptimizationModuleId, Boolean> = OptimizationModuleId.entries.associateWith { false },
    val telemetry: DeviceTelemetry = DeviceTelemetry(),
    val installedApps: List<InstalledGameInfo> = emptyList(),
    val pinnedGamePackages: Set<String> = emptySet(),
    val isLoadingApps: Boolean = false,
    val isPinging: Boolean = false,
    val calibration: CalibrationMetrics = CalibrationMetrics(),
    val bannerEvent: ToggleBannerEvent? = null,
    val boostOverlay: BoostOverlayState = BoostOverlayState(),
    val selectedTab: Int = 0,
    val searchQuery: String = "",
    val onlyGamesFilter: Boolean = false,
    val recentLogs: List<String> = listOf(
        "[00:00] Auxílio JJ Core v2026 inicializado",
        "[00:00] Telemetria real de hardware pronta"
    )
) {
    val activeModuleCount: Int
        get() = enabledModules.values.count { it }

    val allModulesEnabled: Boolean
        get() = OptimizationModuleId.entries.all { enabledModules[it] == true }

    val boostReadinessPercent: Int
        get() {
            val moduleWeight = (activeModuleCount.toFloat() / OptimizationModuleId.entries.size) * 70f
            val ramHealth = ((100 - telemetry.usedRamPercent).coerceIn(0, 100) / 100f) * 20f
            val pingBonus = when {
                telemetry.pingMs == null -> 5f
                telemetry.pingMs < 45 -> 10f
                telemetry.pingMs < 90 -> 6f
                else -> 3f
            }
            return (moduleWeight + ramHealth + pingBonus).toInt().coerceIn(5, 100)
        }
}
