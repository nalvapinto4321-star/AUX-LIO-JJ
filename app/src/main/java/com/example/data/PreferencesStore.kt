package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.auxilioDataStore: DataStore<Preferences> by preferencesDataStore(name = "auxilio_jj_prefs")

class PreferencesStore(private val context: Context) {

    private object Keys {
        fun moduleKey(id: OptimizationModuleId) = booleanPreferencesKey("mod_${id.name}")
        val pinnedGames = stringSetPreferencesKey("pinned_pro_games")
        val calAvgLatency = floatPreferencesKey("cal_avg_latency")
        val calMinLatency = floatPreferencesKey("cal_min_latency")
        val calPrecision = intPreferencesKey("cal_precision")
        val calTimestamp = longPreferencesKey("cal_timestamp")
        val calTargetsHit = intPreferencesKey("cal_targets_hit")
    }

    val enabledModulesFlow: Flow<Map<OptimizationModuleId, Boolean>> =
        context.auxilioDataStore.data.map { prefs ->
            OptimizationModuleId.entries.associateWith { id ->
                prefs[Keys.moduleKey(id)] ?: false
            }
        }

    val pinnedGamesFlow: Flow<Set<String>> =
        context.auxilioDataStore.data.map { prefs ->
            prefs[Keys.pinnedGames] ?: emptySet()
        }

    val calibrationFlow: Flow<CalibrationMetrics> =
        context.auxilioDataStore.data.map { prefs ->
            CalibrationMetrics(
                avgTouchLatencyMs = prefs[Keys.calAvgLatency] ?: 0f,
                minTouchLatencyMs = prefs[Keys.calMinLatency] ?: 0f,
                precisionScore = prefs[Keys.calPrecision] ?: 0,
                targetsHit = prefs[Keys.calTargetsHit] ?: 0,
                lastCalibratedAt = prefs[Keys.calTimestamp] ?: 0L
            )
        }

    suspend fun setModuleEnabled(id: OptimizationModuleId, enabled: Boolean) {
        context.auxilioDataStore.edit { prefs ->
            prefs[Keys.moduleKey(id)] = enabled
        }
    }

    suspend fun setAllModules(enabled: Boolean) {
        context.auxilioDataStore.edit { prefs ->
            OptimizationModuleId.entries.forEach { id ->
                prefs[Keys.moduleKey(id)] = enabled
            }
        }
    }

    suspend fun togglePinnedGame(packageName: String) {
        context.auxilioDataStore.edit { prefs ->
            val current = prefs[Keys.pinnedGames] ?: emptySet()
            prefs[Keys.pinnedGames] = if (packageName in current) {
                current - packageName
            } else {
                current + packageName
            }
        }
    }

    suspend fun saveCalibration(metrics: CalibrationMetrics) {
        context.auxilioDataStore.edit { prefs ->
            prefs[Keys.calAvgLatency] = metrics.avgTouchLatencyMs
            prefs[Keys.calMinLatency] = metrics.minTouchLatencyMs
            prefs[Keys.calPrecision] = metrics.precisionScore
            prefs[Keys.calTargetsHit] = metrics.targetsHit
            prefs[Keys.calTimestamp] = metrics.lastCalibratedAt
        }
    }
}
