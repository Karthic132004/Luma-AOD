package com.example.service

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.R
import com.example.aod.AodCanvas
import com.example.data.AodPreferencesRepository
import com.example.data.LumaRuntimeState
import com.example.engine.PixelShiftEngine
import com.example.engine.SystemTelemetryMonitor
import com.example.ui.theme.LumaAodTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Foreground System Overlay Service for Luma AOD.
 * - Monitors ACTION_SCREEN_OFF, ACTION_SCREEN_ON, and ACTION_USER_PRESENT.
 * - Attaches a transparent-pass-through or double-tap-interactive Compose overlay via WindowManager
 *   with adjustable #000000 dimming veil, monochrome clock/date/battery, 60-second pixel-shifting,
 *   and strictly sanitized app-only notification badges.
 * - Dynamically enforces FLAG_NOT_TOUCHABLE when Touch Pass-Through is enabled so unlock gestures
 *   pass straight through to the underlying Android lock screen.
 * - Immediately suspends the overlay if real-time thermal telemetry exceeds the user threshold.
 */
class AodOverlayService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager
    private lateinit var keyguardManager: KeyguardManager
    private lateinit var repository: AodPreferencesRepository
    private lateinit var telemetryMonitor: SystemTelemetryMonitor

    private var overlayView: ComposeView? = null
    private var overlayLifecycleOwner: OverlayLifecycleOwner? = null
    private var overlayParams: WindowManager.LayoutParams? = null
    private var screenReceiverRegistered = false

    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    val settings = LumaRuntimeState.settings.value
                    val thermal = LumaRuntimeState.thermal.value
                    if (settings.masterEnabled && !thermal.isAodThermalSuspended) {
                        attachOverlayIfPermitted()
                    }
                }
                Intent.ACTION_SCREEN_ON -> {
                    val settings = LumaRuntimeState.settings.value
                    val thermal = LumaRuntimeState.thermal.value
                    if (settings.masterEnabled && keyguardManager.isKeyguardLocked && !thermal.isAodThermalSuspended) {
                        attachOverlayIfPermitted()
                    }
                }
                Intent.ACTION_USER_PRESENT -> {
                    detachOverlay()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        repository = AodPreferencesRepository(applicationContext)
        telemetryMonitor = SystemTelemetryMonitor(applicationContext)

        ensureNotificationChannel()
        startForegroundCompat(isThermalSuspended = false)

        telemetryMonitor.start()
        PixelShiftEngine.start(serviceScope)
        registerScreenStateReceiver()
        LumaRuntimeState.setServiceRunning(true)

        // Observe settings + thermal suspension state continuously
        serviceScope.launch {
            repository.settingsFlow.collect { settings ->
                LumaRuntimeState.updateSettings(settings)
                updateOverlayTouchFlags(settings.touchPassThroughEnabled)
                if (!settings.masterEnabled) {
                    detachOverlay()
                    stopSelf()
                }
            }
        }

        serviceScope.launch {
            combine(
                LumaRuntimeState.settings,
                LumaRuntimeState.thermal
            ) { settings, thermal -> settings to thermal }
                .collect { (settings, thermal) ->
                    if (thermal.isAodThermalSuspended && settings.autoSuspendOnOverheat) {
                        detachOverlay()
                        updateForegroundNotification(isThermalSuspended = true)
                    } else {
                        updateForegroundNotification(isThermalSuspended = false)
                    }
                }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                detachOverlay()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_SHOW_OVERLAY_NOW -> {
                if (!LumaRuntimeState.thermal.value.isAodThermalSuspended) {
                    attachOverlayIfPermitted()
                }
            }
            ACTION_HIDE_OVERLAY -> {
                detachOverlay()
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        detachOverlay()
        unregisterScreenStateReceiver()
        telemetryMonitor.stop()
        LumaRuntimeState.setServiceRunning(false)
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun registerScreenStateReceiver() {
        if (screenReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(screenStateReceiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            registerReceiver(screenStateReceiver, filter)
        }
        screenReceiverRegistered = true
    }

    private fun unregisterScreenStateReceiver() {
        if (!screenReceiverRegistered) return
        runCatching { unregisterReceiver(screenStateReceiver) }
        screenReceiverRegistered = false
    }

    private fun attachOverlayIfPermitted() {
        if (overlayView != null) return
        if (!Settings.canDrawOverlays(this)) return

        val settings = LumaRuntimeState.settings.value
        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_SYSTEM_ALERT
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            layoutType,
            computeOverlayFlags(settings.touchPassThroughEnabled),
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        val lifecycleOwner = OverlayLifecycleOwner().apply { onCreate() }
        val composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeViewModelStoreOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            setContent {
                LumaAodTheme {
                    val liveSettings by LumaRuntimeState.settings.collectAsStateWithLifecycle()
                    val liveShift by LumaRuntimeState.pixelShift.collectAsStateWithLifecycle()
                    val liveBattery by LumaRuntimeState.battery.collectAsStateWithLifecycle()
                    val liveThermal by LumaRuntimeState.thermal.collectAsStateWithLifecycle()
                    val liveNotifs by LumaRuntimeState.sanitizedNotifications.collectAsStateWithLifecycle()

                    AodCanvas(
                        settings = liveSettings,
                        pixelShift = liveShift,
                        battery = liveBattery,
                        thermal = liveThermal,
                        notifications = liveNotifs,
                        modifier = Modifier.fillMaxSize(),
                        isMiniaturePreview = false,
                        isSystemOverlay = true,
                        onDoubleTapWake = { detachOverlay() },
                        onInstantKillAod = {
                            detachOverlay()
                            serviceScope.launch { repository.setMasterEnabled(false) }
                        }
                    )
                }
            }
        }

        runCatching {
            windowManager.addView(composeView, params)
            overlayView = composeView
            overlayParams = params
            overlayLifecycleOwner = lifecycleOwner
            LumaRuntimeState.setOverlayVisible(true)
        }.onFailure {
            lifecycleOwner.onDestroy()
        }
    }

    private fun updateOverlayTouchFlags(touchPassThrough: Boolean) {
        val view = overlayView ?: return
        val params = overlayParams ?: return
        val newFlags = computeOverlayFlags(touchPassThrough)
        if (params.flags != newFlags) {
            params.flags = newFlags
            runCatching { windowManager.updateViewLayout(view, params) }
        }
    }

    private fun computeOverlayFlags(touchPassThrough: Boolean): Int {
        var flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS

        if (touchPassThrough) {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }
        return flags
    }

    private fun detachOverlay() {
        val view = overlayView ?: return
        runCatching { windowManager.removeView(view) }
        overlayLifecycleOwner?.onDestroy()
        overlayLifecycleOwner = null
        overlayView = null
        overlayParams = null
        LumaRuntimeState.setOverlayVisible(false)
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.aod_notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.aod_notification_channel_desc)
                setShowBadge(false)
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    private fun startForegroundCompat(isThermalSuspended: Boolean) {
        val notification = buildServiceNotification(isThermalSuspended)
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
    }

    private fun updateForegroundNotification(isThermalSuspended: Boolean) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildServiceNotification(isThermalSuspended))
    }

    private fun buildServiceNotification(isThermalSuspended: Boolean): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, AodOverlayService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val title = if (isThermalSuspended) {
            getString(R.string.aod_notification_thermal_title)
        } else {
            getString(R.string.aod_notification_title)
        }
        val body = if (isThermalSuspended) {
            getString(R.string.aod_notification_thermal_body)
        } else {
            getString(R.string.aod_notification_body)
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(body)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openIntent)
            .addAction(0, getString(R.string.thermal_instant_off), stopIntent)
            .build()
    }

    private class OverlayLifecycleOwner :
        LifecycleOwner,
        ViewModelStoreOwner,
        SavedStateRegistryOwner {

        private val lifecycleRegistry = LifecycleRegistry(this)
        private val store = ViewModelStore()
        private val savedStateRegistryController = SavedStateRegistryController.create(this)

        override val lifecycle: Lifecycle get() = lifecycleRegistry
        override val viewModelStore: ViewModelStore get() = store
        override val savedStateRegistry: SavedStateRegistry
            get() = savedStateRegistryController.savedStateRegistry

        fun onCreate() {
            savedStateRegistryController.performAttach()
            savedStateRegistryController.performRestore(null)
            lifecycleRegistry.currentState = Lifecycle.State.CREATED
            lifecycleRegistry.currentState = Lifecycle.State.STARTED
            lifecycleRegistry.currentState = Lifecycle.State.RESUMED
        }

        fun onDestroy() {
            lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
            store.clear()
        }
    }

    companion object {
        private const val CHANNEL_ID = "luma_aod_overlay_channel"
        private const val NOTIFICATION_ID = 4109

        const val ACTION_START = "com.example.action.AOD_START"
        const val ACTION_STOP = "com.example.action.AOD_STOP"
        const val ACTION_SHOW_OVERLAY_NOW = "com.example.action.AOD_SHOW_NOW"
        const val ACTION_HIDE_OVERLAY = "com.example.action.AOD_HIDE"

        fun startService(context: Context) {
            val intent = Intent(context, AodOverlayService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopService(context: Context) {
            val intent = Intent(context, AodOverlayService::class.java).apply {
                action = ACTION_STOP
            }
            context.stopService(intent)
        }
    }
}
