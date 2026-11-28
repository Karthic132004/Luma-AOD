package com.example.aod

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AodSettings
import com.example.data.BatteryTelemetry
import com.example.data.ClockStyle
import com.example.data.PixelShiftState
import com.example.data.SanitizedAppNotification
import com.example.data.ThermalState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PureOledBlack
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.ThermalAmber
import com.example.ui.theme.ThermalCrimson
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AodCanvas(
    settings: AodSettings,
    pixelShift: PixelShiftState,
    battery: BatteryTelemetry,
    thermal: ThermalState,
    notifications: List<SanitizedAppNotification>,
    modifier: Modifier = Modifier,
    isMiniaturePreview: Boolean = false,
    isSystemOverlay: Boolean = false,
    onDoubleTapWake: (() -> Unit)? = null,
    onInstantKillAod: (() -> Unit)? = null
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val scale = if (isMiniaturePreview) 0.56f else 1.0f

    val animatedShiftX by animateDpAsState(
        targetValue = (pixelShift.offsetXdp * scale).dp,
        animationSpec = spring(stiffness = Spring.StiffnessVeryLow),
        label = "pixel_shift_x"
    )
    val animatedShiftY by animateDpAsState(
        targetValue = (pixelShift.offsetYdp * scale).dp,
        animationSpec = spring(stiffness = Spring.StiffnessVeryLow),
        label = "pixel_shift_y"
    )

    val monochromePrimary = Color.White.copy(alpha = settings.clockLuminance.coerceIn(0.30f, 1.0f))
    val monochromeSecondary = Color.White.copy(alpha = (settings.clockLuminance * 0.65f).coerceIn(0.22f, 0.80f))
    val monochromeSubtle = Color.White.copy(alpha = (settings.clockLuminance * 0.42f).coerceIn(0.16f, 0.55f))

    val dateNow = remember(nowMillis) { Date(nowMillis) }
    val hourPattern = if (settings.use24HourFormat) "HH" else "hh"
    val hoursText = remember(nowMillis, settings.use24HourFormat) {
        SimpleDateFormat(hourPattern, Locale.getDefault()).format(dateNow)
    }
    val minutesText = remember(nowMillis) {
        SimpleDateFormat("mm", Locale.getDefault()).format(dateNow)
    }
    val amPmText = remember(nowMillis, settings.use24HourFormat) {
        if (settings.use24HourFormat) "" else SimpleDateFormat("a", Locale.getDefault()).format(dateNow).uppercase()
    }
    val dateLine = remember(nowMillis) {
        SimpleDateFormat("EEE · MMM dd", Locale.getDefault()).format(dateNow).uppercase()
    }

    val grayscaleFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }

    val gestureModifier = if (!isMiniaturePreview && settings.doubleTapToWake && onDoubleTapWake != null) {
        Modifier.pointerInput(settings.doubleTapToWake) {
            detectTapGestures(
                onDoubleTap = { onDoubleTapWake() }
            )
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .background(if (isSystemOverlay) Color.Transparent else PureOledBlack)
            .then(gestureModifier)
    ) {
        // Layer 1: Mirrored Lock Screen Wallpaper (hidden in transparent system overlay so real lock screen shows beneath)
        if (!isSystemOverlay && settings.mirrorWallpaper) {
            if (!settings.customWallpaperUri.isNullOrBlank()) {
                AsyncImage(
                    model = settings.customWallpaperUri,
                    contentDescription = "Mirrored lock screen wallpaper",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.img_lockscreen_canvas_1795859736614),
                    contentDescription = "Mirrored lock screen wallpaper",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
        }

        // Layer 2: Deep #000000 Adjustable AMOLED Dimming Veil
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PureOledBlack.copy(alpha = settings.dimmingOpacity.coerceIn(0.45f, 1.0f)))
        )

        // Layer 3: Burn-In Protected Monochrome AOD Elements
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    horizontal = if (isMiniaturePreview) 16.dp else 28.dp,
                    vertical = if (isMiniaturePreview) 22.dp else 56.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Monochrome Status & Shift Container
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(x = animatedShiftX, y = animatedShiftY),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(if (isMiniaturePreview) 10.dp else 32.dp))

                // Date Row
                Text(
                    text = dateLine,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = if (isMiniaturePreview) 10.sp else 13.sp,
                    letterSpacing = 2.4.sp,
                    color = monochromeSecondary
                )

                Spacer(modifier = Modifier.height(if (isMiniaturePreview) 6.dp else 12.dp))

                // Monochrome Clock by Selected Style
                when (settings.clockStyle) {
                    ClockStyle.MINIMAL_PRECISION -> {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "$hoursText:$minutesText",
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Light,
                                fontSize = if (isMiniaturePreview) 44.sp else 82.sp,
                                lineHeight = if (isMiniaturePreview) 46.sp else 86.sp,
                                letterSpacing = (-2.5).sp,
                                color = monochromePrimary
                            )
                            if (amPmText.isNotEmpty()) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = amPmText,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = if (isMiniaturePreview) 10.sp else 16.sp,
                                    color = monochromeSecondary,
                                    modifier = Modifier.padding(bottom = if (isMiniaturePreview) 6.dp else 14.dp)
                                )
                            }
                        }
                    }

                    ClockStyle.STACKED_SWISS -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = hoursText,
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (isMiniaturePreview) 42.sp else 78.sp,
                                lineHeight = if (isMiniaturePreview) 40.sp else 72.sp,
                                letterSpacing = (-2).sp,
                                color = monochromePrimary
                            )
                            Text(
                                text = minutesText,
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Light,
                                fontSize = if (isMiniaturePreview) 42.sp else 78.sp,
                                lineHeight = if (isMiniaturePreview) 40.sp else 72.sp,
                                letterSpacing = (-2).sp,
                                color = monochromeSecondary
                            )
                        }
                    }

                    ClockStyle.HORIZON_MONO -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = hoursText,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = if (isMiniaturePreview) 36.sp else 64.sp,
                                letterSpacing = (-1).sp,
                                color = monochromePrimary
                            )
                            Text(
                                text = "·",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Light,
                                fontSize = if (isMiniaturePreview) 34.sp else 58.sp,
                                color = monochromeSubtle,
                                modifier = Modifier.padding(horizontal = if (isMiniaturePreview) 3.dp else 6.dp)
                            )
                            Text(
                                text = minutesText,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Light,
                                fontSize = if (isMiniaturePreview) 36.sp else 64.sp,
                                letterSpacing = (-1).sp,
                                color = monochromePrimary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(if (isMiniaturePreview) 10.dp else 18.dp))

                // Monochrome Battery Telemetry Pill
                if (settings.showBatteryPercentage) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .border(
                                width = 0.75.dp,
                                color = monochromeSubtle.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(50)
                            )
                            .padding(
                                horizontal = if (isMiniaturePreview) 10.dp else 14.dp,
                                vertical = if (isMiniaturePreview) 3.dp else 6.dp
                            )
                    ) {
                        Icon(
                            imageVector = if (battery.isCharging) {
                                Icons.Rounded.BatteryChargingFull
                            } else {
                                Icons.Rounded.BatteryStd
                            },
                            contentDescription = "Battery status",
                            tint = monochromePrimary,
                            modifier = Modifier.size(if (isMiniaturePreview) 12.dp else 16.dp)
                        )
                        Spacer(modifier = Modifier.width(if (isMiniaturePreview) 4.dp else 6.dp))
                        Text(
                            text = "${battery.percentage}%",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = if (isMiniaturePreview) 10.sp else 13.sp,
                            color = monochromePrimary
                        )
                        if (!isMiniaturePreview) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${String.format(Locale.US, "%.1f", thermal.currentTempCelsius)}°C",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 12.sp,
                                color = if (thermal.isOverThreshold) ThermalAmber else monochromeSubtle
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(if (isMiniaturePreview) 14.dp else 28.dp))

                // Strictly Sanitized Privacy Notification Badges (App Icon + App Name ONLY)
                if (settings.showPrivacyNotifications) {
                    if (notifications.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(
                                if (isMiniaturePreview) 6.dp else 10.dp,
                                Alignment.CenterHorizontally
                            ),
                            verticalArrangement = Arrangement.spacedBy(if (isMiniaturePreview) 6.dp else 8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            notifications.take(if (isMiniaturePreview) 3 else 5).forEach { notif ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(Color.White.copy(alpha = 0.06f))
                                        .border(
                                            width = 0.75.dp,
                                            color = monochromeSubtle.copy(alpha = 0.35f),
                                            shape = RoundedCornerShape(50)
                                        )
                                        .padding(
                                            horizontal = if (isMiniaturePreview) 8.dp else 12.dp,
                                            vertical = if (isMiniaturePreview) 4.dp else 6.dp
                                        )
                                ) {
                                    if (notif.iconBitmap != null) {
                                        Image(
                                            bitmap = notif.iconBitmap.asImageBitmap(),
                                            contentDescription = notif.appName,
                                            colorFilter = grayscaleFilter,
                                            modifier = Modifier
                                                .size(if (isMiniaturePreview) 12.dp else 16.dp)
                                                .clip(CircleShape)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.NotificationsNone,
                                            contentDescription = notif.appName,
                                            tint = monochromePrimary,
                                            modifier = Modifier.size(if (isMiniaturePreview) 12.dp else 16.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(if (isMiniaturePreview) 4.dp else 6.dp))
                                    Text(
                                        text = if (notif.count > 1) "${notif.appName} · ${notif.count}" else notif.appName,
                                        fontFamily = SpaceGroteskFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = if (isMiniaturePreview) 9.sp else 12.sp,
                                        color = monochromePrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    } else if (!isSystemOverlay) {
                        // Subtle privacy-locked empty indicator
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsNone,
                                contentDescription = "No active notifications",
                                tint = monochromeSubtle,
                                modifier = Modifier.size(if (isMiniaturePreview) 11.dp else 14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "PRIVACY SHIELD · APP NAMES ONLY",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = if (isMiniaturePreview) 8.sp else 10.sp,
                                letterSpacing = 0.8.sp,
                                color = monochromeSubtle
                            )
                        }
                    }
                }
            }

            // Bottom Shift Telemetry, Thermal Alert, & Unlock Hint
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(x = -animatedShiftX * 0.5f, y = -animatedShiftY * 0.5f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isMiniaturePreview) 6.dp else 12.dp)
            ) {
                // Real-Time Thermal Threshold Warning on AOD Surface
                if (thermal.isOverThreshold) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(ThermalCrimson.copy(alpha = 0.18f))
                            .border(1.dp, ThermalCrimson.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                            .then(
                                if (!isMiniaturePreview && onInstantKillAod != null) {
                                    Modifier.clickable { onInstantKillAod() }
                                } else {
                                    Modifier
                                }
                            )
                            .padding(
                                horizontal = if (isMiniaturePreview) 8.dp else 14.dp,
                                vertical = if (isMiniaturePreview) 4.dp else 10.dp
                            )
                            .testTag("aod_thermal_kill_banner")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = "Thermal warning",
                            tint = ThermalAmber,
                            modifier = Modifier.size(if (isMiniaturePreview) 12.dp else 18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isMiniaturePreview) {
                                "${String.format(Locale.US, "%.1f", thermal.currentTempCelsius)}°C THERMAL LIMIT"
                            } else {
                                "${String.format(Locale.US, "%.1f", thermal.currentTempCelsius)}°C · Tap to Turn Off AOD"
                            },
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = if (isMiniaturePreview) 8.sp else 12.sp,
                            color = Color.White
                        )
                        if (!isMiniaturePreview && onInstantKillAod != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Rounded.PowerSettingsNew,
                                contentDescription = "Disable AOD",
                                tint = ThermalCrimson,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Pass-Through / Wake Hint Footer
                if (!isSystemOverlay) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(bottom = if (isMiniaturePreview) 2.dp else 8.dp)
                    ) {
                        Icon(
                            imageVector = if (settings.touchPassThroughEnabled) {
                                Icons.Rounded.LockOpen
                            } else {
                                Icons.Rounded.TouchApp
                            },
                            contentDescription = "Unlock hint",
                            tint = monochromeSubtle,
                            modifier = Modifier.size(if (isMiniaturePreview) 11.dp else 15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        val hintText = when {
                            isMiniaturePreview -> "SHIFT (${pixelShift.offsetXdp.toInt()}, ${pixelShift.offsetYdp.toInt()}) · ${pixelShift.secondsUntilNextShift}S"
                            settings.doubleTapToWake -> "DOUBLE-TAP OR VOLUME KEY TO WAKE"
                            else -> "TOUCH PASS-THROUGH ACTIVE"
                        }
                        Text(
                            text = hintText,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = if (isMiniaturePreview) 8.sp else 11.sp,
                            letterSpacing = 1.sp,
                            color = monochromeSubtle
                        )
                    }
                }
            }
        }
    }
}
