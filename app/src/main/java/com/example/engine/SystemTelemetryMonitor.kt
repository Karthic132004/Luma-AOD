package com.example.engine

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import com.example.data.BatteryTelemetry
import com.example.data.LumaRuntimeState

/**
 * Monitors real Android hardware telemetry:
 * 1. Battery percentage, charging state, voltage, and real battery temperature (°C) via ACTION_BATTERY_CHANGED.
 * 2. Real OS thermal headroom status via PowerManager.addThermalStatusListener (API 29+).
 */
class SystemTelemetryMonitor(context: Context) {

    private val appContext = context.applicationContext
    private val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as PowerManager
    private var isRegistered = false
    private var latestOsThermalCode: Int = 0
    private var latestBatteryTempC: Float = 31.2f

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent == null) return
            processBatteryIntent(intent)
        }
    }

    private var thermalListener: Any? = null

    fun start() {
        if (isRegistered) return
        isRegistered = true

        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val stickyIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            appContext.registerReceiver(batteryReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            appContext.registerReceiver(batteryReceiver, filter)
        }
        stickyIntent?.let { processBatteryIntent(it) }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            latestOsThermalCode = powerManager.currentThermalStatus
            val listener = PowerManager.OnThermalStatusChangedListener { status ->
                latestOsThermalCode = status
                publishThermal()
            }
            thermalListener = listener
            runCatching { powerManager.addThermalStatusListener(listener) }
        }
        publishThermal()
    }

    fun stop() {
        if (!isRegistered) return
        isRegistered = false
        runCatching { appContext.unregisterReceiver(batteryReceiver) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val listener = thermalListener as? PowerManager.OnThermalStatusChangedListener
            if (listener != null) {
                runCatching { powerManager.removeThermalStatusListener(listener) }
            }
            thermalListener = null
        }
    }

    private fun processBatteryIntent(intent: Intent) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val percentage = if (level >= 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 82

        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        // Android reports temperature in tenths of a degree Celsius (e.g., 325 = 32.5°C)
        val rawTemp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 312)
        val tempCelsius = (rawTemp / 10f).coerceIn(10f, 80f)
        val voltageMv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 4120)

        latestBatteryTempC = tempCelsius

        LumaRuntimeState.updateBattery(
            BatteryTelemetry(
                percentage = percentage,
                isCharging = isCharging,
                temperatureCelsius = tempCelsius,
                voltageMv = voltageMv
            )
        )
        publishThermal()
    }

    private fun publishThermal() {
        LumaRuntimeState.updateThermalReading(
            tempCelsius = latestBatteryTempC,
            osThermalStatusCode = latestOsThermalCode,
            osThermalStatusName = mapThermalStatusName(latestOsThermalCode)
        )
    }

    companion object {
        fun mapThermalStatusName(code: Int): String {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                when (code) {
                    PowerManager.THERMAL_STATUS_NONE -> "Nominal"
                    PowerManager.THERMAL_STATUS_LIGHT -> "Light"
                    PowerManager.THERMAL_STATUS_MODERATE -> "Moderate"
                    PowerManager.THERMAL_STATUS_SEVERE -> "Severe"
                    PowerManager.THERMAL_STATUS_CRITICAL -> "Critical"
                    PowerManager.THERMAL_STATUS_EMERGENCY -> "Emergency"
                    PowerManager.THERMAL_STATUS_SHUTDOWN -> "Shutdown"
                    else -> "Nominal"
                }
            } else {
                "Sensor Active"
            }
        }
    }
}
