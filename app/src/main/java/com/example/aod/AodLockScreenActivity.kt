package com.example.aod

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.data.AodPreferencesRepository
import com.example.data.LumaRuntimeState
import com.example.engine.PixelShiftEngine
import com.example.engine.SystemTelemetryMonitor
import com.example.ui.theme.LumaAodTheme
import kotlinx.coroutines.launch

/**
 * Dedicated full-screen OLED Always On Display Lock Screen Activity.
 * - Renders over the lock screen via showWhenLocked + turnScreenOn.
 * - Hides system bars for pure edge-to-edge #000000 AMOLED immersion.
 * - Supports Double-Tap to Wake, Hardware Volume Button Wake, and Instant Thermal Kill.
 */
class AodLockScreenActivity : ComponentActivity() {

    private lateinit var telemetryMonitor: SystemTelemetryMonitor
    private lateinit var repository: AodPreferencesRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // Apply low OLED brightness hint during AOD session
        val lp = window.attributes
        lp.screenBrightness = (1.05f - LumaRuntimeState.settings.value.dimmingOpacity).coerceIn(0.06f, 0.35f)
        window.attributes = lp

        hideSystemBars()

        repository = AodPreferencesRepository(applicationContext)
        telemetryMonitor = SystemTelemetryMonitor(applicationContext)
        telemetryMonitor.start()
        PixelShiftEngine.start(lifecycleScope)

        setContent {
            LumaAodTheme {
                val settings by LumaRuntimeState.settings.collectAsStateWithLifecycle()
                val pixelShift by LumaRuntimeState.pixelShift.collectAsStateWithLifecycle()
                val battery by LumaRuntimeState.battery.collectAsStateWithLifecycle()
                val thermal by LumaRuntimeState.thermal.collectAsStateWithLifecycle()
                val notifications by LumaRuntimeState.sanitizedNotifications.collectAsStateWithLifecycle()

                AodCanvas(
                    settings = settings,
                    pixelShift = pixelShift,
                    battery = battery,
                    thermal = thermal,
                    notifications = notifications,
                    modifier = Modifier.fillMaxSize(),
                    isMiniaturePreview = false,
                    isSystemOverlay = false,
                    onDoubleTapWake = { wakeAndFinish() },
                    onInstantKillAod = { killAodAndFinish() }
                )
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val hardwareWakeEnabled = LumaRuntimeState.settings.value.hardwareButtonWake
        if (hardwareWakeEnabled &&
            (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN)
        ) {
            wakeAndFinish()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onDestroy() {
        telemetryMonitor.stop()
        super.onDestroy()
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    private fun wakeAndFinish() {
        val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && keyguardManager?.isKeyguardLocked == true) {
            keyguardManager.requestDismissKeyguard(this, null)
        }
        finish()
    }

    private fun killAodAndFinish() {
        lifecycleScope.launch {
            repository.setMasterEnabled(false)
            LumaRuntimeState.setThermalSuspendedManual(true)
        }
        finish()
    }
}
