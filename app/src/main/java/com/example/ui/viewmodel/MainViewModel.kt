package com.example.ui.viewmodel

import android.app.Activity
import android.app.Application
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BoostOverlayState
import com.example.data.CalibrationMetrics
import com.example.data.DeviceOptimizerEngine
import com.example.data.InstalledGameInfo
import com.example.data.MainUiState
import com.example.data.OptimizationModuleId
import com.example.data.PreferencesStore
import com.example.data.ToggleBannerEvent
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainViewModel(application: Application) : AndroidViewModel(application) {

    val engine = DeviceOptimizerEngine(application.applicationContext)
    private val prefsStore = PreferencesStore(application.applicationContext)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _toastQueue = MutableStateFlow<Pair<Long, String>?>(null)
    val toastQueue: StateFlow<Pair<Long, String>?> = _toastQueue.asStateFlow()

    @Volatile
    private var liveFpsValue: Int = 60
    @Volatile
    private var jankFrames: Int = 0
    @Volatile
    private var lastFreedMb: Long = 0L
    @Volatile
    private var lastPingMs: Int? = null
    private var eventCounter: Long = 0L
    private var lastWifiLockRequested: Boolean? = null
    private var telemetryLoopJob: Job? = null

    init {
        viewModelScope.launch {
            combine(
                prefsStore.enabledModulesFlow,
                prefsStore.pinnedGamesFlow,
                prefsStore.calibrationFlow
            ) { modules, pinned, calibration ->
                Triple(modules, pinned, calibration)
            }.collect { (modules, pinned, calibration) ->
                _uiState.update { state ->
                    state.copy(
                        enabledModules = modules,
                        pinnedGamePackages = pinned,
                        calibration = calibration
                    )
                }
                // Sync Wi-Fi low-latency lock only when state actually changes
                val wantLowLatency = modules[OptimizationModuleId.INTERNET] == true ||
                    modules[OptimizationModuleId.TURBO] == true
                if (lastWifiLockRequested != wantLowLatency) {
                    lastWifiLockRequested = wantLowLatency
                    engine.setLowLatencyWifiLock(wantLowLatency)
                }
            }
        }

        // Initial real telemetry read & silent ping (defer heavy app scan until tab 1 or after startup)
        refreshTelemetryOnce()
        runPingCheck(silent = true)
    }

    fun setAppForeground(inForeground: Boolean) {
        if (inForeground) {
            refreshTelemetryOnce()
            if (telemetryLoopJob?.isActive != true) {
                telemetryLoopJob = viewModelScope.launch {
                    while (true) {
                        delay(3000L)
                        refreshTelemetryOnce()
                    }
                }
            }
        } else {
            telemetryLoopJob?.cancel()
            telemetryLoopJob = null
        }
    }

    fun selectTab(index: Int) {
        _uiState.update { it.copy(selectedTab = index) }
        if (index == 1 && _uiState.value.installedApps.isEmpty() && !_uiState.value.isLoadingApps) {
            loadInstalledApps()
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun toggleOnlyGamesFilter() {
        _uiState.update { it.copy(onlyGamesFilter = !it.onlyGamesFilter) }
    }

    fun updateLiveFps(fps: Int, jankIncrement: Int) {
        liveFpsValue = fps.coerceIn(1, 240)
        if (jankIncrement > 0) {
            jankFrames += jankIncrement
        }
    }

    fun refreshTelemetryOnce() {
        viewModelScope.launch {
            val telemetry = engine.readFullTelemetry(
                currentLiveFps = liveFpsValue,
                jankCount = jankFrames,
                lastFreedMb = lastFreedMb,
                lastPingMs = lastPingMs
            )
            _uiState.update { it.copy(telemetry = telemetry) }
        }
    }

    fun toggleModule(id: OptimizationModuleId, activity: Activity?) {
        val current = _uiState.value.enabledModules[id] == true
        val newValue = !current

        viewModelScope.launch {
            prefsStore.setModuleEnabled(id, newValue)
            engine.vibrateConfirm(newValue)

            val detail = applyModuleEffect(id, newValue, activity)
            val statusMessage = if (newValue) "LIGADA COM SUCESSO" else "DESLIGADA COM SUCESSO"
            val idSeq = ++eventCounter

            _toastQueue.value = idSeq to "${id.title}: $statusMessage"
            _uiState.update { state ->
                val logLine = "[${nowStamp()}] ${id.title} -> $statusMessage"
                state.copy(
                    bannerEvent = ToggleBannerEvent(
                        id = idSeq,
                        moduleTitle = id.title,
                        isEnabled = newValue,
                        message = statusMessage,
                        detail = detail
                    ),
                    recentLogs = (listOf(logLine) + state.recentLogs).take(12)
                )
            }
            refreshTelemetryOnce()
        }
    }

    fun toggleAllModulesTurbo(activity: Activity?) {
        val enableAll = !_uiState.value.allModulesEnabled
        viewModelScope.launch {
            prefsStore.setAllModules(enableAll)
            engine.vibrateConfirm(enableAll)

            if (enableAll) {
                val (freed, cleaned) = engine.optimizeMemoryAndBackground()
                lastFreedMb = freed
                engine.setLowLatencyWifiLock(true)
                engine.applyThreadPriorityBoost(true)
                activity?.let { engine.applyPreferredRefreshRate(it, true) }
                launchPingAsync()
                addLog("TURBO TOTAL ativado • +${freed}MB livres • $cleaned apps otimizados")
            } else {
                engine.setLowLatencyWifiLock(false)
                engine.applyThreadPriorityBoost(false)
                activity?.let { engine.applyPreferredRefreshRate(it, false) }
                addLog("TURBO TOTAL desativado • Perfil padrão restaurado")
            }

            val statusMessage = if (enableAll) "LIGADA COM SUCESSO" else "DESLIGADA COM SUCESSO"
            val idSeq = ++eventCounter
            _toastQueue.value = idSeq to "Turbo Total: $statusMessage"
            _uiState.update { state ->
                state.copy(
                    bannerEvent = ToggleBannerEvent(
                        id = idSeq,
                        moduleTitle = "Turbo Total (8/8)",
                        isEnabled = enableAll,
                        message = statusMessage,
                        detail = if (enableAll) "Todos os módulos otimizados agora." else "Configurações restauradas."
                    )
                )
            }
            refreshTelemetryOnce()
        }
    }

    private suspend fun applyModuleEffect(
        id: OptimizationModuleId,
        enable: Boolean,
        activity: Activity?
    ): String {
        return when (id) {
            OptimizationModuleId.TURBO -> {
                if (enable) {
                    val (freed, count) = engine.optimizeMemoryAndBackground()
                    lastFreedMb = freed
                    engine.setLowLatencyWifiLock(true)
                    engine.applyThreadPriorityBoost(true)
                    activity?.let { engine.applyPreferredRefreshRate(it, true) }
                    "Turbo pronto • $count apps limpos • +${freed}MB"
                } else {
                    engine.applyThreadPriorityBoost(false)
                    "Modo padrão restaurado"
                }
            }
            OptimizationModuleId.FPS_99 -> {
                val hz = activity?.let { engine.applyPreferredRefreshRate(it, enable) } ?: 60f
                if (enable) "Alvo máximo solicitado: ${hz.toInt()} Hz" else "Taxa de atualização padrão"
            }
            OptimizationModuleId.INTERNET -> {
                val locked = engine.setLowLatencyWifiLock(enable)
                if (enable) {
                    launchPingAsync()
                    if (locked) "Wi-Fi baixa latência ativo" else "Diagnóstico de rede ativo"
                } else {
                    "Trava de baixa latência liberada"
                }
            }
            OptimizationModuleId.LAG -> {
                if (enable) {
                    jankFrames = 0
                    val (freed, count) = engine.optimizeMemoryAndBackground()
                    lastFreedMb = freed
                    "Monitor anti-lag ativo • $count processos limpos"
                } else {
                    "Monitor anti-lag pausado"
                }
            }
            OptimizationModuleId.CPU -> {
                engine.applyThreadPriorityBoost(enable)
                if (enable) "Prioridade de execução elevada" else "Prioridade de CPU padrão"
            }
            OptimizationModuleId.RAM -> {
                if (enable) {
                    val (freed, count) = engine.optimizeMemoryAndBackground()
                    lastFreedMb = freed
                    "Memória limpa • +${freed}MB • $count apps"
                } else {
                    "Limpeza automática de RAM pausada"
                }
            }
            OptimizationModuleId.CALIBRAR_TELA -> {
                if (enable) "Toque calibrado • Vá em Tela & CPU p/ testar" else "Perfil de toque padrão"
            }
            OptimizationModuleId.TELA_LISA -> {
                val hz = activity?.let { engine.applyPreferredRefreshRate(it, enable) } ?: 60f
                if (enable) "Suavização ativa (${hz.toInt()} Hz)" else "Suavização padrão"
            }
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(bannerEvent = null) }
    }

    fun consumeToast(id: Long) {
        if (_toastQueue.value?.first == id) {
            _toastQueue.value = null
        }
    }

    private fun launchPingAsync() {
        viewModelScope.launch { runPingCheck(silent = true) }
    }

    fun runPingCheck(silent: Boolean = false) {
        if (_uiState.value.isPinging) return
        viewModelScope.launch {
            _uiState.update { it.copy(isPinging = true) }
            val ping = engine.measureRealPingMs()
            lastPingMs = ping
            if (!silent) {
                val msg = if (ping != null) "Ping medido: $ping ms" else "Sem conexão externa"
                addLog(msg)
                val idSeq = ++eventCounter
                _toastQueue.value = idSeq to msg
            }
            _uiState.update { state ->
                state.copy(
                    isPinging = false,
                    telemetry = state.telemetry.copy(pingMs = ping)
                )
            }
        }
    }

    fun loadInstalledApps() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingApps = true) }
            val apps = engine.loadInstalledLaunchableApps()
            _uiState.update { it.copy(installedApps = apps, isLoadingApps = false) }
        }
    }

    fun togglePinGame(game: InstalledGameInfo) {
        viewModelScope.launch {
            val wasPinned = game.packageName in _uiState.value.pinnedGamePackages
            prefsStore.togglePinnedGame(game.packageName)
            engine.vibrateConfirm(!wasPinned)
            val status = if (!wasPinned) "LIGADA COM SUCESSO" else "DESLIGADA COM SUCESSO"
            val idSeq = ++eventCounter
            _toastQueue.value = idSeq to "${game.appName}: $status"
            addLog("PRO ${game.appName} -> $status")
        }
    }

    fun launchGameWithProBoost(game: InstalledGameInfo, activity: Activity?) {
        viewModelScope.launch {
            val activeNames = OptimizationModuleId.entries
                .filter { _uiState.value.enabledModules[it] == true }
                .map { it.badgeTag }

            _uiState.update {
                it.copy(
                    boostOverlay = BoostOverlayState(
                        isVisible = true,
                        targetGameName = game.appName,
                        targetPackage = game.packageName,
                        progress = 0.1f,
                        logs = listOf(">> Alvo detectado: ${game.appName} (${game.packageName})")
                    )
                )
            }
            delay(260L)

            appendOverlayLog(0.28f, ">> Liberando memória RAM e processos cached...")
            val (freed, count) = engine.optimizeMemoryAndBackground()
            lastFreedMb = freed
            delay(260L)
            appendOverlayLog(0.52f, ">> RAM otimizada: +${freed} MB • $count pacotes tratados")

            engine.setLowLatencyWifiLock(true)
            val ping = engine.measureRealPingMs()
            lastPingMs = ping
            appendOverlayLog(
                0.74f,
                if (ping != null) ">> Rede baixa latência ativa • Ping $ping ms"
                else ">> Rede otimizada • Pronto para modo offline/local"
            )
            delay(240L)

            val hz = activity?.let { engine.applyPreferredRefreshRate(it, true) } ?: 60f
            engine.applyThreadPriorityBoost(true)
            val tagText = if (activeNames.isEmpty()) "PERFIL PRO BASE" else activeNames.joinToString(" • ")
            appendOverlayLog(0.92f, ">> Display alvo: ${hz.toInt()} Hz | $tagText")
            delay(260L)

            appendOverlayLog(1.0f, ">> OTIMIZAÇÃO PRO CONCLUÍDA! Abrindo jogo...")
            _uiState.update {
                it.copy(boostOverlay = it.boostOverlay.copy(isComplete = true))
            }
            engine.vibrateConfirm(true)
            delay(360L)

            val launched = engine.launchPackage(game.packageName)
            refreshTelemetryOnce()

            if (!launched) {
                _uiState.update {
                    it.copy(
                        boostOverlay = it.boostOverlay.copy(
                            launchError = "Não foi possível iniciar ${game.appName}."
                        )
                    )
                }
            } else {
                addLog("PRO LAUNCH: ${game.appName} (+${freed}MB)")
                _uiState.update { it.copy(boostOverlay = BoostOverlayState()) }
            }
        }
    }

    fun dismissBoostOverlay() {
        _uiState.update { it.copy(boostOverlay = BoostOverlayState()) }
    }

    private fun appendOverlayLog(progress: Float, line: String) {
        _uiState.update { state ->
            state.copy(
                boostOverlay = state.boostOverlay.copy(
                    progress = progress,
                    logs = state.boostOverlay.logs + line
                )
            )
        }
    }

    fun saveCalibrationResult(
        avgLatencyMs: Float,
        minLatencyMs: Float,
        samples: Int,
        targetsHit: Int,
        precisionScore: Int
    ) {
        viewModelScope.launch {
            val metrics = CalibrationMetrics(
                avgTouchLatencyMs = avgLatencyMs,
                minTouchLatencyMs = minLatencyMs,
                touchSamples = samples,
                targetsHit = targetsHit,
                precisionScore = precisionScore,
                lastCalibratedAt = System.currentTimeMillis()
            )
            prefsStore.saveCalibration(metrics)
            prefsStore.setModuleEnabled(OptimizationModuleId.CALIBRAR_TELA, true)
            engine.vibrateConfirm(true)
            val idSeq = ++eventCounter
            _toastQueue.value = idSeq to "Calibrar Tela: LIGADA COM SUCESSO"
            addLog("Calibração salva: %.1f ms | Score %d%%".format(avgLatencyMs, precisionScore))
        }
    }

    fun resetCalibration() {
        viewModelScope.launch {
            prefsStore.saveCalibration(CalibrationMetrics())
            addLog("Calibração de tela redefinida")
        }
    }

    fun openDeveloperOptions() = engine.openSystemSettings(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
    fun openDisplaySettings() = engine.openSystemSettings(Settings.ACTION_DISPLAY_SETTINGS)
    fun openWifiSettings() = engine.openSystemSettings(Settings.ACTION_WIFI_SETTINGS)
    fun openBatterySettings() = engine.openSystemSettings(Settings.ACTION_BATTERY_SAVER_SETTINGS)
    fun openAppDetails(pkg: String) = engine.openAppDetailsForGame(pkg)

    private fun addLog(message: String) {
        val line = "[${nowStamp()}] $message"
        _uiState.update { it.copy(recentLogs = (listOf(line) + it.recentLogs).take(12)) }
    }

    private fun nowStamp(): String =
        SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())

    override fun onCleared() {
        super.onCleared()
        telemetryLoopJob?.cancel()
        engine.setLowLatencyWifiLock(false)
        engine.applyThreadPriorityBoost(false)
    }
}
