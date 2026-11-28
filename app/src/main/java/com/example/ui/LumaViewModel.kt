package com.example.ui

import android.Manifest
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.aod.AodLockScreenActivity
import com.example.data.AodPreferencesRepository
import com.example.data.AodSettings
import com.example.data.BatteryTelemetry
import com.example.data.ClockStyle
import com.example.data.LumaRuntimeState
import com.example.data.PermissionStatus
import com.example.data.PixelShiftState
import com.example.data.SanitizedAppNotification
import com.example.data.ThermalState
import com.example.engine.PixelShiftEngine
import com.example.engine.SystemTelemetryMonitor
import com.example.service.AodOverlayService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class LumaViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = AodPreferencesRepository(appContext)
    private val telemetryMonitor = SystemTelemetryMonitor(appContext)

    val settings: StateFlow<AodSettings> = LumaRuntimeState.settings
    val pixelShift: StateFlow<PixelShiftState> = LumaRuntimeState.pixelShift
    val battery: StateFlow<BatteryTelemetry> = LumaRuntimeState.battery
    val thermal: StateFlow<ThermalState> = LumaRuntimeState.thermal
    val sanitizedNotifications: StateFlow<List<SanitizedAppNotification>> =
        LumaRuntimeState.sanitizedNotifications
    val isServiceRunning: StateFlow<Boolean> = LumaRuntimeState.isServiceRunning

    private val _permissions = MutableStateFlow(PermissionStatus())
    val permissions: StateFlow<PermissionStatus> = _permissions.asStateFlow()

    init {
        telemetryMonitor.start()
        PixelShiftEngine.start(viewModelScope)
        refreshPermissions()

        viewModelScope.launch {
            repository.settingsFlow.collect { saved ->
                LumaRuntimeState.updateSettings(saved)
                syncOverlayServiceState(saved)
            }
        }
    }

    fun refreshPermissions() {
        val canDrawOverlays = Settings.canDrawOverlays(appContext)
        val enabledListeners = NotificationManagerCompat.getEnabledListenerPackages(appContext)
        val hasNotifAccess = enabledListeners.contains(appContext.packageName)
        val hasPostNotif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        _permissions.value = PermissionStatus(
            canDrawOverlays = canDrawOverlays,
            hasNotificationListenerAccess = hasNotifAccess,
            hasPostNotificationsPermission = hasPostNotif
        )
    }

    fun setMasterEnabled(enabled: Boolean) {
        viewModelScope.launch {
            if (enabled) {
                LumaRuntimeState.setThermalSuspendedManual(false)
            }
            repository.setMasterEnabled(enabled)
        }
    }

    fun instantThermalToggle() {
        val currentlyActive = settings.value.masterEnabled && !thermal.value.isAodThermalSuspended
        viewModelScope.launch {
            if (currentlyActive) {
                repository.setMasterEnabled(false)
                LumaRuntimeState.setThermalSuspendedManual(true)
                AodOverlayService.stopService(appContext)
            } else {
                LumaRuntimeState.setThermalSuspendedManual(false)
                repository.setMasterEnabled(true)
            }
        }
    }

    fun setDimmingOpacity(opacity: Float) {
        viewModelScope.launch { repository.setDimmingOpacity(opacity) }
    }

    fun setClockLuminance(luminance: Float) {
        viewModelScope.launch { repository.setClockLuminance(luminance) }
    }

    fun setClockStyle(style: ClockStyle) {
        viewModelScope.launch { repository.setClockStyle(style) }
    }

    fun setUse24HourFormat(use24h: Boolean) {
        viewModelScope.launch { repository.setUse24HourFormat(use24h) }
    }

    fun setMirrorWallpaper(mirror: Boolean) {
        viewModelScope.launch { repository.setMirrorWallpaper(mirror) }
    }

    fun setCustomWallpaperUri(uri: Uri?) {
        if (uri != null) {
            runCatching {
                appContext.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
        viewModelScope.launch { repository.setCustomWallpaperUri(uri?.toString()) }
    }

    fun setTouchPassThrough(enabled: Boolean) {
        viewModelScope.launch { repository.setTouchPassThrough(enabled) }
    }

    fun setDoubleTapToWake(enabled: Boolean) {
        viewModelScope.launch { repository.setDoubleTapToWake(enabled) }
    }

    fun setHardwareButtonWake(enabled: Boolean) {
        viewModelScope.launch { repository.setHardwareButtonWake(enabled) }
    }

    fun setShowBatteryPercentage(show: Boolean) {
        viewModelScope.launch { repository.setShowBatteryPercentage(show) }
    }

    fun setShowPrivacyNotifications(show: Boolean) {
        viewModelScope.launch { repository.setShowPrivacyNotifications(show) }
    }

    fun setThermalThresholdCelsius(celsius: Float) {
        viewModelScope.launch { repository.setThermalThresholdCelsius(celsius) }
    }

    fun setAutoSuspendOnOverheat(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoSuspendOnOverheat(enabled) }
    }

    fun triggerImmediatePixelShift() {
        PixelShiftEngine.triggerImmediateShift()
    }

    fun launchFullScreenLockMode() {
        val intent = Intent(appContext, AodLockScreenActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        appContext.startActivity(intent)
    }

    fun createOverlayPermissionIntent(): Intent {
        return Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${appContext.packageName}")
        )
    }

    fun createNotificationListenerSettingsIntent(): Intent {
        return Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
    }

    private fun syncOverlayServiceState(currentSettings: AodSettings) {
        val shouldRun = currentSettings.masterEnabled && Settings.canDrawOverlays(appContext)
        if (shouldRun && !LumaRuntimeState.isServiceRunning.value) {
            runCatching { AodOverlayService.startService(appContext) }
        } else if (!currentSettings.masterEnabled && LumaRuntimeState.isServiceRunning.value) {
            runCatching { AodOverlayService.stopService(appContext) }
        }
    }

    override fun onCleared() {
        telemetryMonitor.stop()
        super.onCleared()
    }
}
