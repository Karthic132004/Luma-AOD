package com.example.engine

import com.example.data.LumaRuntimeState
import com.example.data.PixelShiftState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Anti-burn-in pixel-shifting engine.
 * Moves all illuminated monochrome AOD elements across a 16-point geometric drift matrix
 * every 60 seconds so no OLED subpixel remains continuously energized at the same coordinate.
 */
object PixelShiftEngine {

    data class ShiftPoint(val xDp: Float, val yDp: Float)

    /**
     * 16-point non-repeating Lissajous / orbital drift pattern (in dp)
     * kept subtle enough to feel optically calm while distributing subpixel wear evenly.
     */
    val shiftMatrix: List<ShiftPoint> = listOf(
        ShiftPoint(0f, 0f),
        ShiftPoint(6f, -10f),
        ShiftPoint(12f, -4f),
        ShiftPoint(9f, 8f),
        ShiftPoint(3f, 16f),
        ShiftPoint(-5f, 14f),
        ShiftPoint(-11f, 6f),
        ShiftPoint(-12f, -6f),
        ShiftPoint(-7f, -16f),
        ShiftPoint(2f, -18f),
        ShiftPoint(10f, -12f),
        ShiftPoint(13f, 2f),
        ShiftPoint(6f, 12f),
        ShiftPoint(-3f, 18f),
        ShiftPoint(-10f, 10f),
        ShiftPoint(-8f, -4f)
    )

    private var tickerJob: Job? = null
    private var stepIndex = 0
    private var totalShifts = 0
    private var secondsRemaining = 60

    fun start(scope: CoroutineScope) {
        if (tickerJob?.isActive == true) return
        val interval = LumaRuntimeState.settings.value.pixelShiftIntervalSeconds
        secondsRemaining = interval
        emitCurrentState()

        tickerJob = scope.launch {
            while (isActive) {
                delay(1000L)
                val targetInterval = LumaRuntimeState.settings.value.pixelShiftIntervalSeconds
                secondsRemaining -= 1
                if (secondsRemaining <= 0) {
                    advanceStep(targetInterval)
                } else {
                    emitCurrentState()
                }
            }
        }
    }

    fun triggerImmediateShift() {
        val targetInterval = LumaRuntimeState.settings.value.pixelShiftIntervalSeconds
        advanceStep(targetInterval)
    }

    fun stop() {
        tickerJob?.cancel()
        tickerJob = null
    }

    private fun advanceStep(nextIntervalSeconds: Int) {
        stepIndex = (stepIndex + 1) % shiftMatrix.size
        totalShifts += 1
        secondsRemaining = nextIntervalSeconds
        emitCurrentState()
    }

    private fun emitCurrentState() {
        val point = shiftMatrix[stepIndex]
        LumaRuntimeState.updatePixelShift(
            PixelShiftState(
                stepIndex = stepIndex,
                offsetXdp = point.xDp,
                offsetYdp = point.yDp,
                secondsUntilNextShift = secondsRemaining,
                totalShiftsCompleted = totalShifts
            )
        )
    }
}
