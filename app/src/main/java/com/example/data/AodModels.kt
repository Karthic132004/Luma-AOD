package com.example.data

import android.graphics.Bitmap

enum class LumaTab {
    STUDIO,
    CONTROLS,
    SAFETY
}

enum class ClockStyle(val displayName: String, val tagline: String) {
    MINIMAL_PRECISION("Precision", "Ultra-thin geometric"),
    STACKED_SWISS("Stacked", "Vertical Swiss numeral"),
    HORIZON_MONO("Horizon", "Tabular monospace")
}

enum class ThermalLevel(val label: String) {
    OPTIMAL("Optimal"),
    ELEVATED("Elevated"),
    WARNING("Threshold Breached"),
    CRITICAL("Critical Cutoff")
}

data class AodSettings(
    val masterEnabled: Boolean = false,
    val dimmingOpacity: Float = 0.86f,
    val clockLuminance: Float = 0.85f,
    val clockStyle: ClockStyle = ClockStyle.MINIMAL_PRECISION,
    val use24HourFormat: Boolean = true,
    val mirrorWallpaper: Boolean = true,
    val customWallpaperUri: String? = null,
    val touchPassThroughEnabled: Boolean = true,
    val doubleTapToWake: Boolean = true,
    val hardwareButtonWake: Boolean = true,
    val showBatteryPercentage: Boolean = true,
    val showPrivacyNotifications: Boolean = true,
    val thermalThresholdCelsius: Float = 41.0f,
    val autoSuspendOnOverheat: Boolean = true,
    val pixelShiftIntervalSeconds: Int = 60
) {
    /**
     * Estimates effective AMOLED pixel-off power savings from #000000 dimming opacity
     * and monochrome low-duty-cycle element rendering.
     */
    val estimatedOledSavingsPercent: Int
        get() {
            val baseBlackRatio = if (mirrorWallpaper) {
                (dimmingOpacity * 0.92f).coerceIn(0.45f, 0.96f)
            } else {
                0.96f
            }
            val elementDrawPenalty = clockLuminance * 0.06f
            return ((baseBlackRatio - elementDrawPenalty) * 100f).toInt().coerceIn(50, 97)
        }
}

data class PixelShiftState(
    val stepIndex: Int = 0,
    val offsetXdp: Float = 0f,
    val offsetYdp: Float = 0f,
    val secondsUntilNextShift: Int = 60,
    val totalShiftsCompleted: Int = 0
)

data class BatteryTelemetry(
    val percentage: Int = 82,
    val isCharging: Boolean = false,
    val temperatureCelsius: Float = 31.2f,
    val voltageMv: Int = 4120
)

data class ThermalState(
    val currentTempCelsius: Float = 31.2f,
    val osThermalStatusName: String = "Nominal",
    val osThermalStatusCode: Int = 0,
    val level: ThermalLevel = ThermalLevel.OPTIMAL,
    val isOverThreshold: Boolean = false,
    val isAodThermalSuspended: Boolean = false,
    val historyCelsius: List<Float> = listOf(30.6f, 30.8f, 31.0f, 31.1f, 31.2f)
)

/**
 * Strictly sanitized notification model:
 * Contains ONLY the application package, resolved app display name, and app icon.
 * Message titles, bodies, senders, and extras are intentionally excluded by architecture.
 */
data class SanitizedAppNotification(
    val packageName: String,
    val appName: String,
    val iconBitmap: Bitmap?,
    val count: Int = 1,
    val lastUpdatedMs: Long = System.currentTimeMillis()
)

data class PermissionStatus(
    val canDrawOverlays: Boolean = false,
    val hasNotificationListenerAccess: Boolean = false,
    val hasPostNotificationsPermission: Boolean = true
)
