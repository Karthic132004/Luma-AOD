package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.lumaDataStore: DataStore<Preferences> by preferencesDataStore(name = "luma_aod_settings")

class AodPreferencesRepository(private val context: Context) {

    private object Keys {
        val MASTER_ENABLED = booleanPreferencesKey("master_enabled")
        val DIMMING_OPACITY = floatPreferencesKey("dimming_opacity")
        val CLOCK_LUMINANCE = floatPreferencesKey("clock_luminance")
        val CLOCK_STYLE = stringPreferencesKey("clock_style")
        val USE_24_HOUR = booleanPreferencesKey("use_24_hour")
        val MIRROR_WALLPAPER = booleanPreferencesKey("mirror_wallpaper")
        val CUSTOM_WALLPAPER_URI = stringPreferencesKey("custom_wallpaper_uri")
        val TOUCH_PASSTHROUGH = booleanPreferencesKey("touch_passthrough")
        val DOUBLE_TAP_WAKE = booleanPreferencesKey("double_tap_wake")
        val HARDWARE_BUTTON_WAKE = booleanPreferencesKey("hardware_button_wake")
        val SHOW_BATTERY = booleanPreferencesKey("show_battery")
        val SHOW_PRIVACY_NOTIFS = booleanPreferencesKey("show_privacy_notifs")
        val THERMAL_THRESHOLD_C = floatPreferencesKey("thermal_threshold_c")
        val AUTO_SUSPEND_OVERHEAT = booleanPreferencesKey("auto_suspend_overheat")
        val SHIFT_INTERVAL_SEC = intPreferencesKey("shift_interval_sec")
    }

    val settingsFlow: Flow<AodSettings> = context.lumaDataStore.data.map { prefs ->
        val styleName = prefs[Keys.CLOCK_STYLE] ?: ClockStyle.MINIMAL_PRECISION.name
        val style = runCatching { ClockStyle.valueOf(styleName) }.getOrDefault(ClockStyle.MINIMAL_PRECISION)

        AodSettings(
            masterEnabled = prefs[Keys.MASTER_ENABLED] ?: false,
            dimmingOpacity = (prefs[Keys.DIMMING_OPACITY] ?: 0.86f).coerceIn(0.45f, 1.0f),
            clockLuminance = (prefs[Keys.CLOCK_LUMINANCE] ?: 0.85f).coerceIn(0.30f, 1.0f),
            clockStyle = style,
            use24HourFormat = prefs[Keys.USE_24_HOUR] ?: true,
            mirrorWallpaper = prefs[Keys.MIRROR_WALLPAPER] ?: true,
            customWallpaperUri = prefs[Keys.CUSTOM_WALLPAPER_URI]?.takeIf { it.isNotBlank() },
            touchPassThroughEnabled = prefs[Keys.TOUCH_PASSTHROUGH] ?: true,
            doubleTapToWake = prefs[Keys.DOUBLE_TAP_WAKE] ?: true,
            hardwareButtonWake = prefs[Keys.HARDWARE_BUTTON_WAKE] ?: true,
            showBatteryPercentage = prefs[Keys.SHOW_BATTERY] ?: true,
            showPrivacyNotifications = prefs[Keys.SHOW_PRIVACY_NOTIFS] ?: true,
            thermalThresholdCelsius = (prefs[Keys.THERMAL_THRESHOLD_C] ?: 41.0f).coerceIn(36.0f, 46.0f),
            autoSuspendOnOverheat = prefs[Keys.AUTO_SUSPEND_OVERHEAT] ?: true,
            pixelShiftIntervalSeconds = (prefs[Keys.SHIFT_INTERVAL_SEC] ?: 60).coerceIn(30, 120)
        )
    }

    suspend fun setMasterEnabled(enabled: Boolean) {
        context.lumaDataStore.edit { it[Keys.MASTER_ENABLED] = enabled }
    }

    suspend fun setDimmingOpacity(opacity: Float) {
        context.lumaDataStore.edit { it[Keys.DIMMING_OPACITY] = opacity.coerceIn(0.45f, 1.0f) }
    }

    suspend fun setClockLuminance(luminance: Float) {
        context.lumaDataStore.edit { it[Keys.CLOCK_LUMINANCE] = luminance.coerceIn(0.30f, 1.0f) }
    }

    suspend fun setClockStyle(style: ClockStyle) {
        context.lumaDataStore.edit { it[Keys.CLOCK_STYLE] = style.name }
    }

    suspend fun setUse24HourFormat(use24h: Boolean) {
        context.lumaDataStore.edit { it[Keys.USE_24_HOUR] = use24h }
    }

    suspend fun setMirrorWallpaper(mirror: Boolean) {
        context.lumaDataStore.edit { it[Keys.MIRROR_WALLPAPER] = mirror }
    }

    suspend fun setCustomWallpaperUri(uri: String?) {
        context.lumaDataStore.edit { prefs ->
            if (uri.isNullOrBlank()) {
                prefs.remove(Keys.CUSTOM_WALLPAPER_URI)
            } else {
                prefs[Keys.CUSTOM_WALLPAPER_URI] = uri
            }
        }
    }

    suspend fun setTouchPassThrough(enabled: Boolean) {
        context.lumaDataStore.edit { it[Keys.TOUCH_PASSTHROUGH] = enabled }
    }

    suspend fun setDoubleTapToWake(enabled: Boolean) {
        context.lumaDataStore.edit { it[Keys.DOUBLE_TAP_WAKE] = enabled }
    }

    suspend fun setHardwareButtonWake(enabled: Boolean) {
        context.lumaDataStore.edit { it[Keys.HARDWARE_BUTTON_WAKE] = enabled }
    }

    suspend fun setShowBatteryPercentage(show: Boolean) {
        context.lumaDataStore.edit { it[Keys.SHOW_BATTERY] = show }
    }

    suspend fun setShowPrivacyNotifications(show: Boolean) {
        context.lumaDataStore.edit { it[Keys.SHOW_PRIVACY_NOTIFS] = show }
    }

    suspend fun setThermalThresholdCelsius(celsius: Float) {
        context.lumaDataStore.edit { it[Keys.THERMAL_THRESHOLD_C] = celsius.coerceIn(36.0f, 46.0f) }
    }

    suspend fun setAutoSuspendOnOverheat(enabled: Boolean) {
        context.lumaDataStore.edit { it[Keys.AUTO_SUSPEND_OVERHEAT] = enabled }
    }
}
