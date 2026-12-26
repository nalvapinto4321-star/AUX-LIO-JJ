package com.example.data

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.hardware.display.DisplayManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.Display
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.math.roundToInt

class DeviceOptimizerEngine(private val context: Context) {

    private var wifiLock: WifiManager.WifiLock? = null

    private val knownGameKeywords = listOf(
        "freefire", "free fire", "pubg", "cod", "call of duty", "fortnite",
        "minecraft", "roblox", "genshin", "brawl", "clash", "mobile legends",
        "mlbb", "valorant", "stumble", "fifa", "efootball", "pes", "asphalt",
        "apex", "wild rift", "league", "standoff", "blood strike", "farlight",
        "honor of kings", "carx", "subway", "brawlhalla", "terraria", "gta",
        "sonic", "mario", "pokemon", "among us", "geometry", "rocket", "shooter",
        "battle", "arena", "racing", "soccer", "gaming", "game"
    )

    fun readMemoryInfo(): Triple<Long, Long, Int> {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ?: return Triple(0L, 0L, 0)
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        val totalMb = memInfo.totalMem / (1024L * 1024L)
        val availMb = memInfo.availMem / (1024L * 1024L)
        val usedPct = if (totalMb > 0) (((totalMb - availMb).toFloat() / totalMb) * 100f).roundToInt() else 0
        return Triple(totalMb, availMb, usedPct.coerceIn(0, 100))
    }

    /**
     * Real RAM & background cleanup allowed on non-root Android:
     * invokes ActivityManager.killBackgroundProcesses for visible non-foreground packages
     * and trims this app's cache directory. Returns MB delta freed.
     */
    suspend fun optimizeMemoryAndBackground(): Pair<Long, Int> = withContext(Dispatchers.IO) {
        val (_, beforeAvail, _) = readMemoryInfo()
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        var killedRequests = 0
        if (am != null) {
            val pm = context.packageManager
            val myPkg = context.packageName
            val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolved = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.queryIntentActivities(launcherIntent, 0)
                }
            }.getOrDefault(emptyList())

            resolved.mapNotNull { it.activityInfo?.packageName }
                .distinct()
                .filter { it != myPkg && !it.startsWith("com.android.systemui") }
                .forEach { pkg ->
                    runCatching {
                        am.killBackgroundProcesses(pkg)
                        killedRequests++
                    }
                }
        }

        // Clear own temporary cache files safely per entry
        context.cacheDir?.listFiles()?.forEach { child ->
            runCatching { child.deleteRecursively() }
        }
        val (_, afterAvail, _) = readMemoryInfo()
        val freed = (afterAvail - beforeAvail).coerceAtLeast(0L)
        freed to killedRequests
    }

    /**
     * Requests/releases real low-latency Wi-Fi lock when available.
     */
    fun setLowLatencyWifiLock(enable: Boolean): Boolean {
        return runCatching {
            if (enable) {
                if (wifiLock?.isHeld == true) return true
                val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                    ?: return false
                val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    WifiManager.WIFI_MODE_FULL_LOW_LATENCY
                } else {
                    @Suppress("DEPRECATION")
                    WifiManager.WIFI_MODE_FULL_HIGH_PERF
                }
                wifiLock = wm.createWifiLock(mode, "AuxilioJJ:LowLatencyLock").apply {
                    setReferenceCounted(false)
                    acquire()
                }
                true
            } else {
                wifiLock?.let { lock ->
                    if (lock.isHeld) lock.release()
                }
                wifiLock = null
                false
            }
        }.getOrDefault(false)
    }

    /**
     * Real TCP handshake latency test against public DNS endpoints.
     */
    suspend fun measureRealPingMs(): Int? = withContext(Dispatchers.IO) {
        val targets = listOf(
            "1.1.1.1" to 443,
            "8.8.8.8" to 53,
            "1.0.0.1" to 53
        )
        for ((host, port) in targets) {
            val start = System.nanoTime()
            val ok = runCatching {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(host, port), 1500)
                }
                true
            }.getOrDefault(false)
            if (ok) {
                val ms = ((System.nanoTime() - start) / 1_000_000L).toInt()
                return@withContext ms.coerceIn(1, 999)
            }
        }
        null
    }

    /**
     * Applies maximum supported display refresh rate & mode to the Activity window.
     */
    fun applyPreferredRefreshRate(activity: Activity, enableHighRefresh: Boolean): Float {
        val display = readDefaultDisplay()
        val modes = display?.supportedModes.orEmpty()
        val currentRefresh = display?.refreshRate ?: 60f
        if (modes.isEmpty()) return currentRefresh

        val targetMode = if (enableHighRefresh) {
            modes.maxByOrNull { it.refreshRate }
        } else {
            null
        }

        activity.runOnUiThread {
            if (activity.isFinishing || activity.isDestroyed) return@runOnUiThread
            val params = activity.window.attributes
            val desiredModeId = if (enableHighRefresh && targetMode != null) targetMode.modeId else 0
            val desiredHz = if (enableHighRefresh && targetMode != null) targetMode.refreshRate else 0f
            if (params.preferredDisplayModeId != desiredModeId || params.preferredRefreshRate != desiredHz) {
                params.preferredDisplayModeId = desiredModeId
                params.preferredRefreshRate = desiredHz
                activity.window.attributes = params
            }
        }

        return targetMode?.refreshRate ?: currentRefresh
    }

    fun applyThreadPriorityBoost(enable: Boolean) {
        runCatching {
            Process.setThreadPriority(
                if (enable) Process.THREAD_PRIORITY_DISPLAY else Process.THREAD_PRIORITY_DEFAULT
            )
        }
    }

    suspend fun readFullTelemetry(
        currentLiveFps: Int,
        jankCount: Int,
        lastFreedMb: Long,
        lastPingMs: Int?
    ): DeviceTelemetry = withContext(Dispatchers.IO) {
        val (totalMb, availMb, usedPct) = readMemoryInfo()
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)

        val display = readDefaultDisplay()
        val currentHz = display?.refreshRate ?: 60f
        val modeHzList = display?.supportedModes
            ?.map { it.refreshRate }
            ?.distinct()
            ?.sortedDescending()
            .orEmpty()
            .ifEmpty { listOf(currentHz) }
        val maxHz = modeHzList.firstOrNull() ?: currentHz

        val (netLabel, isWifi, downKbps) = readNetworkInfo()
        val (battPct, battTemp, charging) = readBatteryInfo()
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val isPowerSave = powerManager?.isPowerSaveMode ?: false
        val thermalLabel = readThermalStatus(powerManager)

        val animatorScale = runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)

        val dm = context.resources.displayMetrics
        val cpuArch = Build.SUPPORTED_ABIS.firstOrNull()?.uppercase() ?: "ARM64"
        val freqs = readCpuFrequenciesMhz()

        DeviceTelemetry(
            totalRamMb = totalMb,
            availableRamMb = availMb,
            usedRamPercent = usedPct,
            isLowMemory = memInfo.lowMemory,
            lastFreedRamMb = lastFreedMb,
            liveFps = currentLiveFps,
            jankCount = jankCount,
            currentRefreshHz = currentHz,
            maxSupportedHz = maxHz,
            supportedModesHz = modeHzList,
            pingMs = lastPingMs,
            networkLabel = netLabel,
            isWifiConnected = isWifi,
            downloadBandwidthKbps = downKbps,
            cpuCores = Runtime.getRuntime().availableProcessors(),
            cpuArch = cpuArch,
            cpuFreqsMhz = freqs,
            batteryPercent = battPct,
            batteryTempC = battTemp,
            isCharging = charging,
            isPowerSaveMode = isPowerSave,
            animatorScale = animatorScale,
            thermalStatusLabel = thermalLabel,
            screenWidthPx = dm.widthPixels,
            screenHeightPx = dm.heightPixels,
            screenDensityDpi = dm.densityDpi,
            isWifiLowLatencyLocked = wifiLock?.isHeld == true
        )
    }

    private fun readDefaultDisplay(): Display? {
        val dm = context.getSystemService(DisplayManager::class.java)
        return dm?.getDisplay(Display.DEFAULT_DISPLAY)
    }

    private fun readNetworkInfo(): Triple<String, Boolean, Int> {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return Triple("Desconhecida", false, 0)
        val network = cm.activeNetwork ?: return Triple("Offline", false, 0)
        val caps = cm.getNetworkCapabilities(network) ?: return Triple("Sem sinal", false, 0)
        val isWifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        val label = when {
            isWifi -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Dados Móveis"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Conectado"
        }
        return Triple(label, isWifi, caps.linkDownstreamBandwidthKbps)
    }

    private fun readBatteryInfo(): Triple<Int, Float, Boolean> {
        val intent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull() ?: return Triple(100, 0f, false)

        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        val pct = if (level >= 0 && scale > 0) ((level * 100f) / scale).roundToInt() else 100
        val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        return Triple(pct.coerceIn(0, 100), tempTenths / 10f, charging)
    }

    private fun readThermalStatus(pm: PowerManager?): String {
        if (pm == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return "Estável"
        return when (pm.currentThermalStatus) {
            PowerManager.THERMAL_STATUS_NONE -> "Frio / Ideal"
            PowerManager.THERMAL_STATUS_LIGHT -> "Leve"
            PowerManager.THERMAL_STATUS_MODERATE -> "Moderado"
            PowerManager.THERMAL_STATUS_SEVERE -> "Quente"
            PowerManager.THERMAL_STATUS_CRITICAL,
            PowerManager.THERMAL_STATUS_EMERGENCY,
            PowerManager.THERMAL_STATUS_SHUTDOWN -> "Crítico"
            else -> "Estável"
        }
    }

    private fun readCpuFrequenciesMhz(): List<Int> {
        val coreCount = Runtime.getRuntime().availableProcessors().coerceAtMost(8)
        val result = mutableListOf<Int>()
        for (i in 0 until coreCount) {
            val cur = runCatching {
                File("/sys/devices/system/cpu/cpu$i/cpufreq/scaling_cur_freq")
                    .takeIf { it.exists() && it.canRead() }
                    ?.readText()
                    ?.trim()
                    ?.toLongOrNull()
                    ?.div(1000L)
                    ?.toInt()
            }.getOrNull()
            if (cur != null && cur > 0) result.add(cur)
        }
        return result
    }

    suspend fun loadInstalledLaunchableApps(): List<InstalledGameInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val myPkg = context.packageName
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolvedList = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(launcherIntent, 0)
            }
        }.getOrDefault(emptyList())

        val seen = mutableSetOf<String>()
        val items = mutableListOf<InstalledGameInfo>()

        for (info in resolvedList) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg == myPkg || !seen.add(pkg)) continue
            val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg)
            val appInfo = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getApplicationInfo(pkg, 0)
                }
            }.getOrNull()

            val isGameCategory = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appInfo != null) {
                appInfo.category == ApplicationInfo.CATEGORY_GAME
            } else {
                false
            }
            val labelLower = label.lowercase()
            val pkgLower = pkg.lowercase()
            val matchesKeyword = knownGameKeywords.any { kw ->
                labelLower.contains(kw) || pkgLower.contains(kw)
            }

            val iconBitmap = runCatching {
                drawableToCompactBitmap(info.loadIcon(pm), 96)
            }.getOrNull()

            items.add(
                InstalledGameInfo(
                    packageName = pkg,
                    appName = label,
                    isDetectedGame = isGameCategory || matchesKeyword,
                    versionName = "",
                    iconBitmap = iconBitmap
                )
            )
        }

        items.sortedWith(
            compareByDescending<InstalledGameInfo> { it.isDetectedGame }
                .thenBy { it.appName.lowercase() }
        )
    }

    private fun drawableToCompactBitmap(drawable: Drawable, targetSizePx: Int): Bitmap {
        val bmp = Bitmap.createBitmap(targetSizePx, targetSizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, targetSizePx, targetSizePx)
        drawable.draw(canvas)
        return bmp
    }

    fun launchPackage(packageName: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun vibrateConfirm(isTurningOn: Boolean) {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return
            if (!vibrator.hasVibrator()) return
            val duration = if (isTurningOn) 38L else 20L
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amp = if (isTurningOn) 180 else 95
                vibrator.vibrate(VibrationEffect.createOneShot(duration, amp))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(duration)
            }
        }
    }

    fun openSystemSettings(action: String) {
        runCatching {
            val intent = Intent(action).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }

    fun openAppDetailsForGame(packageName: String) {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
