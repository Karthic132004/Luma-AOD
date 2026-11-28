package com.example.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Shared in-process reactive runtime state coordinating the Foreground Overlay Service,
 * NotificationListenerService, full-screen Lock Screen AOD Activity, and ViewModel UI.
 */
object LumaRuntimeState {

    private val _settings = MutableStateFlow(AodSettings())
    val settings: StateFlow<AodSettings> = _settings.asStateFlow()

    private val _pixelShift = MutableStateFlow(PixelShiftState())
    val pixelShift: StateFlow<PixelShiftState> = _pixelShift.asStateFlow()

    private val _battery = MutableStateFlow(BatteryTelemetry())
    val battery: StateFlow<BatteryTelemetry> = _battery.asStateFlow()

    private val _thermal = MutableStateFlow(ThermalState())
    val thermal: StateFlow<ThermalState> = _thermal.asStateFlow()

    private val _sanitizedNotifications = MutableStateFlow<List<SanitizedAppNotification>>(emptyList())
    val sanitizedNotifications: StateFlow<List<SanitizedAppNotification>> = _sanitizedNotifications.asStateFlow()

    private val _isServiceRunning = MutableStateFlow(false)
    val isServiceRunning: StateFlow<Boolean> = _isServiceRunning.asStateFlow()

    private val _isOverlayCurrentlyVisible = MutableStateFlow(false)
    val isOverlayCurrentlyVisible: StateFlow<Boolean> = _isOverlayCurrentlyVisible.asStateFlow()

    private val _isNotificationListenerConnected = MutableStateFlow(false)
    val isNotificationListenerConnected: StateFlow<Boolean> = _isNotificationListenerConnected.asStateFlow()

    fun updateSettings(newSettings: AodSettings) {
        _settings.value = newSettings
        reEvaluateThermalState()
    }

    fun updatePixelShift(state: PixelShiftState) {
        _pixelShift.value = state
    }

    fun updateBattery(telemetry: BatteryTelemetry) {
        _battery.value = telemetry
    }

    fun updateThermalReading(
        tempCelsius: Float,
        osThermalStatusCode: Int,
        osThermalStatusName: String
    ) {
        val currentSettings = _settings.value
        val threshold = currentSettings.thermalThresholdCelsius
        val isOsSevere = osThermalStatusCode >= 2 // THERMAL_STATUS_MODERATE or higher
        val overThreshold = tempCelsius >= threshold || isOsSevere

        val level = when {
            tempCelsius >= threshold + 3.0f || osThermalStatusCode >= 3 -> ThermalLevel.CRITICAL
            overThreshold -> ThermalLevel.WARNING
            tempCelsius >= threshold - 3.0f || osThermalStatusCode == 1 -> ThermalLevel.ELEVATED
            else -> ThermalLevel.OPTIMAL
        }

        _thermal.update { current ->
            val updatedHistory = (current.historyCelsius + tempCelsius).takeLast(24)
            val shouldSuspend = overThreshold && currentSettings.autoSuspendOnOverheat
            current.copy(
                currentTempCelsius = tempCelsius,
                osThermalStatusCode = osThermalStatusCode,
                osThermalStatusName = osThermalStatusName,
                level = level,
                isOverThreshold = overThreshold,
                isAodThermalSuspended = if (shouldSuspend) true else if (!overThreshold) false else current.isAodThermalSuspended,
                historyCelsius = updatedHistory
            )
        }
    }

    fun reEvaluateThermalState() {
        val current = _thermal.value
        updateThermalReading(
            tempCelsius = current.currentTempCelsius,
            osThermalStatusCode = current.osThermalStatusCode,
            osThermalStatusName = current.osThermalStatusName
        )
    }

    fun setThermalSuspendedManual(suspended: Boolean) {
        _thermal.update { it.copy(isAodThermalSuspended = suspended) }
    }

    fun updateSanitizedNotifications(items: List<SanitizedAppNotification>) {
        _sanitizedNotifications.value = items
    }

    fun setServiceRunning(running: Boolean) {
        _isServiceRunning.value = running
    }

    fun setOverlayVisible(visible: Boolean) {
        _isOverlayCurrentlyVisible.value = visible
    }

    fun setNotificationListenerConnected(connected: Boolean) {
        _isNotificationListenerConnected.value = connected
    }
}
