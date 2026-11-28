package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesomeMotion
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AodSettings
import com.example.data.BatteryTelemetry
import com.example.data.ClockStyle
import com.example.data.PermissionStatus
import com.example.data.PixelShiftState
import com.example.data.SanitizedAppNotification
import com.example.data.ThermalState
import com.example.aod.AodCanvas
import com.example.ui.components.ObsidianCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.TelemetryStatChip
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
fun StudioScreen(
    settings: AodSettings,
    pixelShift: PixelShiftState,
    battery: BatteryTelemetry,
    thermal: ThermalState,
    notifications: List<SanitizedAppNotification>,
    permissions: PermissionStatus,
    onToggleMaster: (Boolean) -> Unit,
    onInstantThermalToggle: () -> Unit,
    onDimmingOpacityChange: (Float) -> Unit,
    onClockLuminanceChange: (Float) -> Unit,
    onSelectClockStyle: (ClockStyle) -> Unit,
    onTriggerShiftNow: () -> Unit,
    onLaunchFullScreenLockMode: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isEffectiveActive = settings.masterEnabled && !thermal.isAodThermalSuspended

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Real-Time Thermal Warning Banner when threshold exceeded
        item {
            ThermalWarningBanner(
                thermal = thermal,
                isAodActive = isEffectiveActive,
                onInstantToggle = onInstantThermalToggle
            )
        }

        // Master Luma AOD Power & Overlay Hero Card
        item {
            ObsidianCard(
                borderColor = when {
                    thermal.isAodThermalSuspended -> ThermalCrimson.copy(alpha = 0.6f)
                    isEffectiveActive -> LumaCyan.copy(alpha = 0.45f)
                    else -> HairlineBorder
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        val (statusText, statusColor, statusBg) = when {
                            thermal.isAodThermalSuspended -> Triple(
                                stringResource(R.string.aod_status_thermal_suspended),
                                ThermalCrimson,
                                ThermalCrimsonContainer
                            )
                            isEffectiveActive -> Triple(
                                stringResource(R.string.aod_status_active),
                                ShieldEmerald,
                                ShieldEmeraldContainer
                            )
                            else -> Triple(
                                stringResource(R.string.aod_status_standby),
                                LumaMuted,
                                ObsidianSurfaceElevated
                            )
                        }
                        StatusPillBadge(
                            text = statusText,
                            color = statusColor,
                            containerColor = statusBg
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.aod_toggle_master),
                            style = MaterialTheme.typography.headlineMedium,
                            color = LumaSilver
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (permissions.canDrawOverlays) {
                                "Lock-screen overlay armed with 60s burn-in shift"
                            } else {
                                "Grant overlay permission to arm automatic lock-screen dimming"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = LumaMuted
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = settings.masterEnabled,
                        onCheckedChange = { wantEnabled ->
                            if (wantEnabled && !permissions.canDrawOverlays) {
                                onRequestOverlayPermission()
                            }
                            onToggleMaster(wantEnabled)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = PureOledBlack,
                            checkedTrackColor = LumaCyan,
                            uncheckedThumbColor = LumaMuted,
                            uncheckedTrackColor = ObsidianSurfaceElevated,
                            uncheckedBorderColor = HairlineBorder
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("master_aod_switch")
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onLaunchFullScreenLockMode,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LumaCyan,
                        contentColor = PureOledBlack
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp, horizontal = 18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("launch_aod_preview_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Fullscreen,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.aod_launch_preview),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Interactive Lock Screen Mirror Live Preview Canvas
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SectionHeader(
                        eyebrow = "LIVE OLED SIMULATION",
                        title = "Lock Screen Mirror",
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = onTriggerShiftNow,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("trigger_shift_now_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesomeMotion,
                            contentDescription = "Test pixel shift",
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

                Spacer(modifier = Modifier.height(14.dp))

                // Smartphone Bezel Frame around Real-Time AodCanvas
                Box(
                    modifier = Modifier
                        .widthIn(max = 264.dp)
                        .fillMaxWidth(0.76f)
                        .aspectRatio(9f / 16.5f)
                        .clip(RoundedCornerShape(34.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF2B3242), Color(0xFF10131A), Color(0xFF232938))
                            )
                        )
                        .padding(3.5.dp)
                        .clip(RoundedCornerShape(31.dp))
                        .background(PureOledBlack)
                        .testTag("live_aod_preview_frame")
                ) {
                    AodCanvas(
                        settings = settings,
                        pixelShift = pixelShift,
                        battery = battery,
                        thermal = thermal,
                        notifications = notifications,
                        modifier = Modifier.fillMaxSize(),
                        isMiniaturePreview = true,
                        isSystemOverlay = false
                    )

                    // Subtle camera punch-hole hardware detail at top center
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 10.dp)
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0C0E14))
                            .border(0.75.dp, Color(0xFF242A36), CircleShape)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 3-Column Live Telemetry Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TelemetryStatChip(
                        label = "OLED Saved",
                        value = "${settings.estimatedOledSavingsPercent}%",
                        accentColor = ShieldEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryStatChip(
                        label = "Pixel Shift",
                        value = "${pixelShift.offsetXdp.toInt()},${pixelShift.offsetYdp.toInt()}dp",
                        accentColor = LumaCyan,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryStatChip(
                        label = "Thermal",
                        value = "${String.format(Locale.US, "%.1f", thermal.currentTempCelsius)}°C",
                        accentColor = if (thermal.isOverThreshold) ThermalAmber else LumaSilver,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Dimming Veil & Luminance Precision Sliders
        item {
            ObsidianCard {
                SectionHeader(
                    eyebrow = "PHOTONIC CALIBRATION",
                    title = "Dimming & Monochrome Output"
                )
                Spacer(modifier = Modifier.height(16.dp))

                // #000000 Dimming Veil Opacity
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Layers,
                            contentDescription = null,
                            tint = LumaCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.dimming_opacity_label),
                            style = MaterialTheme.typography.titleMedium,
                            color = LumaSilver
                        )
                    }
                    Text(
                        text = "#000000 · ${(settings.dimmingOpacity * 100).toInt()}%",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        color = LumaCyan
                    )
                }
                Slider(
                    value = settings.dimmingOpacity,
                    onValueChange = onDimmingOpacityChange,
                    valueRange = 0.45f..1.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = LumaCyan,
                        activeTrackColor = LumaCyan,
                        inactiveTrackColor = ObsidianSurfaceElevated
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dimming_opacity_slider")
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Monochrome Clock Luminance
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Brightness6,
                            contentDescription = null,
                            tint = LumaSilver,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.luminance_label),
                            style = MaterialTheme.typography.titleMedium,
                            color = LumaSilver
                        )
                    }
                    Text(
                        text = "${(settings.clockLuminance * 100).toInt()}%",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        color = LumaSilver
                    )
                }
                Slider(
                    value = settings.clockLuminance,
                    onValueChange = onClockLuminanceChange,
                    valueRange = 0.30f..1.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = LumaSilver,
                        activeTrackColor = LumaSilver,
                        inactiveTrackColor = ObsidianSurfaceElevated
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("clock_luminance_slider")
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Clock Typography Style Selector
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Contrast,
                        contentDescription = null,
                        tint = LumaCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Monochrome Clock Face",
                        style = MaterialTheme.typography.titleMedium,
                        color = LumaSilver
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ClockStyle.entries.forEach { style ->
                        val selected = settings.clockStyle == style
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) LumaCyanContainer else PureOledBlack)
                                .border(
                                    width = 1.dp,
                                    color = if (selected) LumaCyan else HairlineBorder,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { onSelectClockStyle(style) }
                                .padding(horizontal = 10.dp, vertical = 12.dp)
                                .testTag("clock_style_${style.name.lowercase()}"),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = style.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) LumaCyan else LumaSilver,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = style.tagline,
                                style = MaterialTheme.typography.labelSmall,
                                color = LumaMuted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
