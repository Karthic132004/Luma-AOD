package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesomeMotion
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AodSettings
import com.example.data.BatteryTelemetry
import com.example.data.PixelShiftState
import com.example.data.ThermalLevel
import com.example.data.ThermalState
import com.example.engine.PixelShiftEngine
import com.example.ui.components.LumaSwitchRow
import com.example.ui.components.ObsidianCard
import com.example.ui.components.PixelShiftMatrixCanvas
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.TelemetryStatChip
import com.example.ui.components.ThermalSparklineCanvas
import com.example.ui.components.ThermalWarningBanner
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LumaCyan
import com.example.ui.theme.LumaCyanContainer
import com.example.ui.theme.LumaMuted
import com.example.ui.theme.LumaSilver
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.PureOledBlack
import com.example.ui.theme.ShieldEmerald
import com.example.ui.theme.ShieldEmeraldContainer
import com.example.ui.theme.ThermalAmber
import com.example.ui.theme.ThermalAmberContainer
import com.example.ui.theme.ThermalCrimson
import com.example.ui.theme.ThermalCrimsonContainer
import java.util.Locale

@Composable
fun SafetyScreen(
    settings: AodSettings,
    thermal: ThermalState,
    battery: BatteryTelemetry,
    pixelShift: PixelShiftState,
    onThermalThresholdChange: (Float) -> Unit,
    onToggleAutoSuspend: (Boolean) -> Unit,
    onInstantThermalToggle: () -> Unit,
    onTriggerShiftNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isAodEffectiveActive = settings.masterEnabled && !thermal.isAodThermalSuspended

    val (levelColor, levelBg) = when (thermal.level) {
        ThermalLevel.OPTIMAL -> ShieldEmerald to ShieldEmeraldContainer
        ThermalLevel.ELEVATED -> LumaCyan to LumaCyanContainer
        ThermalLevel.WARNING -> ThermalAmber to ThermalAmberContainer
        ThermalLevel.CRITICAL -> ThermalCrimson to ThermalCrimsonContainer
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Real-Time Thermal Warning Alert Banner
        item {
            ThermalWarningBanner(
                thermal = thermal,
                isAodActive = isAodEffectiveActive,
                onInstantToggle = onInstantThermalToggle
            )
        }

        // Real-Time Hardware Thermal Guard Card
        item {
            ObsidianCard(
                borderColor = if (thermal.isOverThreshold) levelColor.copy(alpha = 0.65f) else HairlineBorder
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    SectionHeader(
                        eyebrow = "REAL-TIME HARDWARE SENSOR",
                        title = stringResource(R.string.thermal_guard_title),
                        modifier = Modifier.weight(1f)
                    )
                    StatusPillBadge(
                        text = thermal.level.label.uppercase(),
                        color = levelColor,
                        containerColor = levelBg
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Big Tabular Temperature Hero Readout
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = String.format(Locale.US, "%.1f", thermal.currentTempCelsius),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 46.sp,
                            lineHeight = 48.sp,
                            color = levelColor
                        )
                        Text(
                            text = "°C",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 20.sp,
                            color = LumaMuted,
                            modifier = Modifier.padding(bottom = 8.dp, start = 4.dp)
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "OS THERMAL HEADROOM",
                            style = MaterialTheme.typography.labelSmall,
                            color = LumaMuted
                        )
                        Text(
                            text = thermal.osThermalStatusName.uppercase(),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = LumaSilver
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Live Rolling Sparkline Canvas with Cutoff Reference Line
                ThermalSparklineCanvas(
                    historyCelsius = thermal.historyCelsius,
                    thresholdCelsius = settings.thermalThresholdCelsius
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TelemetryStatChip(
                        label = "Cutoff Limit",
                        value = "${String.format(Locale.US, "%.1f", settings.thermalThresholdCelsius)}°C",
                        accentColor = ThermalAmber,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryStatChip(
                        label = "Cell Voltage",
                        value = "${String.format(Locale.US, "%.2f", battery.voltageMv / 1000f)}V",
                        accentColor = LumaSilver,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryStatChip(
                        label = "Charge",
                        value = "${battery.percentage}%",
                        accentColor = ShieldEmerald,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Adjustable Thermal Cutoff Threshold Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Thermostat,
                            contentDescription = null,
                            tint = ThermalAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.thermal_threshold_label),
                            style = MaterialTheme.typography.titleMedium,
                            color = LumaSilver
                        )
                    }
                    Text(
                        text = "${String.format(Locale.US, "%.1f", settings.thermalThresholdCelsius)}°C",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ThermalAmber
                    )
                }
                Slider(
                    value = settings.thermalThresholdCelsius,
                    onValueChange = onThermalThresholdChange,
                    valueRange = 36.0f..46.0f,
                    steps = 19,
                    colors = SliderDefaults.colors(
                        thumbColor = ThermalAmber,
                        activeTrackColor = ThermalAmber,
                        inactiveTrackColor = ObsidianSurfaceElevated
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("thermal_threshold_slider")
                )

                LumaSwitchRow(
                    icon = Icons.Rounded.Shield,
                    title = stringResource(R.string.thermal_auto_suspend_title),
                    subtitle = stringResource(R.string.thermal_auto_suspend_desc),
                    checked = settings.autoSuspendOnOverheat,
                    onCheckedChange = onToggleAutoSuspend,
                    iconTint = ThermalAmber,
                    testTag = "switch_auto_suspend_thermal"
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Instant On/Off Longevity Toggle
                Button(
                    onClick = onInstantThermalToggle,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isAodEffectiveActive) ThermalCrimsonContainer else LumaCyanContainer,
                        contentColor = if (isAodEffectiveActive) ThermalCrimson else LumaCyan
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 13.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("safety_instant_power_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isAodEffectiveActive) {
                            "Instant Off · Preserve Panel Now"
                        } else {
                            "Instant On · Arm Luma AOD"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // 60-Second Anti-Burn-In Pixel-Shift Visualizer Card
        item {
            ObsidianCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SectionHeader(
                        eyebrow = "AMOLED SUBPIXEL PROTECTION",
                        title = stringResource(R.string.burn_in_title),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = onTriggerShiftNow,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("safety_trigger_shift_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesomeMotion,
                            contentDescription = "Advance pixel shift",
                            tint = LumaCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.shift_trigger_now),
                            style = MaterialTheme.typography.labelMedium,
                            color = LumaCyan
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.burn_in_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = LumaMuted
                )

                Spacer(modifier = Modifier.height(14.dp))

                PixelShiftMatrixCanvas(pixelShift = pixelShift)

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TelemetryStatChip(
                        label = "Next Shift",
                        value = "${pixelShift.secondsUntilNextShift}s",
                        accentColor = LumaCyan,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryStatChip(
                        label = "Offset Δx,Δy",
                        value = "${pixelShift.offsetXdp.toInt()},${pixelShift.offsetYdp.toInt()}dp",
                        accentColor = LumaSilver,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryStatChip(
                        label = "Matrix Node",
                        value = "${pixelShift.stepIndex + 1}/${PixelShiftEngine.shiftMatrix.size}",
                        accentColor = ShieldEmerald,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
