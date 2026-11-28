package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PixelShiftState
import com.example.data.ThermalLevel
import com.example.data.ThermalState
import com.example.engine.PixelShiftEngine
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LumaCyan
import com.example.ui.theme.LumaCyanContainer
import com.example.ui.theme.LumaMuted
import com.example.ui.theme.LumaSilver
import com.example.ui.theme.ObsidianSurface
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
fun ObsidianCard(
    modifier: Modifier = Modifier,
    borderColor: Color = HairlineBorder,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val surfaceBrush = Brush.verticalGradient(
        colors = listOf(ObsidianSurfaceElevated.copy(alpha = 0.72f), ObsidianSurface)
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(surfaceBrush)
            .border(1.dp, borderColor, RoundedCornerShape(22.dp))
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun SectionHeader(
    eyebrow: String,
    title: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = eyebrow.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = LumaCyan,
            letterSpacing = 1.4.sp
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = LumaSilver
        )
    }
}

@Composable
fun ThermalWarningBanner(
    thermal: ThermalState,
    isAodActive: Boolean,
    onInstantToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = thermal.isOverThreshold,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier
    ) {
        val isCritical = thermal.level == ThermalLevel.CRITICAL
        val accent = if (isCritical) ThermalCrimson else ThermalAmber
        val bg = if (isCritical) ThermalCrimsonContainer else ThermalAmberContainer

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(bg)
                .border(1.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                .padding(16.dp)
                .testTag("thermal_warning_banner")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = "Thermal warning alert",
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.thermal_warning_banner_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        text = "${String.format(Locale.US, "%.1f", thermal.currentTempCelsius)}°C · OS Status: ${thermal.osThermalStatusName}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = accent
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.thermal_warning_banner_desc),
                style = MaterialTheme.typography.bodySmall,
                color = LumaSilver.copy(alpha = 0.85f)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onInstantToggle,
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = PureOledBlack
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("thermal_instant_toggle_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PowerSettingsNew,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isAodActive) {
                        stringResource(R.string.thermal_instant_off)
                    } else {
                        stringResource(R.string.thermal_instant_on)
                    },
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun LumaSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    iconTint: Color = LumaCyan
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconTint.copy(alpha = 0.12f))
                .border(1.dp, iconTint.copy(alpha = 0.25f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = LumaSilver
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = LumaMuted
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = PureOledBlack,
                checkedTrackColor = LumaCyan,
                uncheckedThumbColor = LumaMuted,
                uncheckedTrackColor = ObsidianSurfaceElevated,
                uncheckedBorderColor = HairlineBorder
            ),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag(testTag)
        )
    }
}

@Composable
fun PermissionReadinessRow(
    icon: ImageVector,
    title: String,
    description: String,
    isGranted: Boolean,
    onGrantClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val statusColor = if (isGranted) ShieldEmerald else ThermalAmber
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(statusColor.copy(alpha = 0.12f))
                .border(1.dp, statusColor.copy(alpha = 0.3f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = statusColor,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = LumaSilver
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = LumaMuted
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        if (isGranted) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(ShieldEmeraldContainer)
                    .border(1.dp, ShieldEmerald.copy(alpha = 0.4f), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Permission granted",
                    tint = ShieldEmerald,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.perm_granted),
                    style = MaterialTheme.typography.labelSmall,
                    color = ShieldEmerald
                )
            }
        } else {
            OutlinedButton(
                onClick = onGrantClick,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag(testTag)
            ) {
                Text(
                    text = stringResource(R.string.perm_grant_action),
                    style = MaterialTheme.typography.labelLarge,
                    color = LumaCyan
                )
            }
        }
    }
}

/**
 * Custom Canvas 2D Visualizer showing the 16-point anti-burn-in drift matrix
 * and the currently active illuminated subpixel coordinate.
 */
@Composable
fun PixelShiftMatrixCanvas(
    pixelShift: PixelShiftState,
    modifier: Modifier = Modifier
) {
    val points = PixelShiftEngine.shiftMatrix

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(172.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(PureOledBlack)
            .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val scaleX = (size.width * 0.36f) / 14f
        val scaleY = (size.height * 0.36f) / 18f

        // Precision coordinate crosshair grid
        val gridDash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
        drawLine(
            color = HairlineBorder,
            start = Offset(0f, cy),
            end = Offset(size.width, cy),
            strokeWidth = 1.dp.toPx(),
            pathEffect = gridDash
        )
        drawLine(
            color = HairlineBorder,
            start = Offset(cx, 0f),
            end = Offset(cx, size.height),
            strokeWidth = 1.dp.toPx(),
            pathEffect = gridDash
        )

        // Concentric safe-zone rings
        drawCircle(
            color = HairlineBorder.copy(alpha = 0.5f),
            radius = size.minDimension * 0.24f,
            center = Offset(cx, cy),
            style = Stroke(width = 1.dp.toPx())
        )
        drawCircle(
            color = HairlineBorder.copy(alpha = 0.35f),
            radius = size.minDimension * 0.42f,
            center = Offset(cx, cy),
            style = Stroke(width = 1.dp.toPx())
        )

        // Orbital trajectory path connecting the 16 shift nodes
        val trajectoryPath = Path()
        points.forEachIndexed { idx, pt ->
            val px = cx + pt.xDp * scaleX
            val py = cy + pt.yDp * scaleY
            if (idx == 0) trajectoryPath.moveTo(px, py) else trajectoryPath.lineTo(px, py)
        }
        trajectoryPath.close()

        drawPath(
            path = trajectoryPath,
            color = LumaCyan.copy(alpha = 0.22f),
            style = Stroke(width = 1.5.dp.toPx(), join = StrokeJoin.Round)
        )

        // Draw all 16 coordinate nodes
        points.forEachIndexed { idx, pt ->
            val px = cx + pt.xDp * scaleX
            val py = cy + pt.yDp * scaleY
            val isActive = idx == pixelShift.stepIndex
            if (isActive) {
                // Soft photonic halo around current coordinate
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(LumaCyan.copy(alpha = 0.45f), Color.Transparent),
                        center = Offset(px, py),
                        radius = 18.dp.toPx()
                    ),
                    radius = 18.dp.toPx(),
                    center = Offset(px, py)
                )
                drawCircle(
                    color = LumaCyan,
                    radius = 5.5.dp.toPx(),
                    center = Offset(px, py)
                )
                drawCircle(
                    color = Color.White,
                    radius = 2.5.dp.toPx(),
                    center = Offset(px, py)
                )
            } else {
                drawCircle(
                    color = LumaMuted.copy(alpha = 0.45f),
                    radius = 2.5.dp.toPx(),
                    center = Offset(px, py)
                )
            }
        }
    }
}

/**
 * Custom Canvas real-time thermal telemetry sparkline with configurable safety cutoff line.
 */
@Composable
fun ThermalSparklineCanvas(
    historyCelsius: List<Float>,
    thresholdCelsius: Float,
    modifier: Modifier = Modifier
) {
    val samples = if (historyCelsius.size >= 2) historyCelsius else listOf(30f, 31f)
    val minTemp = minOf(samples.minOrNull() ?: 25f, thresholdCelsius - 6f) - 2f
    val maxTemp = maxOf(samples.maxOrNull() ?: 45f, thresholdCelsius + 3f) + 2f
    val range = (maxTemp - minTemp).coerceAtLeast(6f)

    val latest = samples.last()
    val strokeColor = when {
        latest >= thresholdCelsius + 2.5f -> ThermalCrimson
        latest >= thresholdCelsius -> ThermalAmber
        else -> LumaCyan
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(132.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(PureOledBlack)
            .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
    ) {
        val padH = 14.dp.toPx()
        val padV = 16.dp.toPx()
        val usableW = size.width - padH * 2f
        val usableH = size.height - padV * 2f

        fun yFor(temp: Float): Float {
            val ratio = ((temp - minTemp) / range).coerceIn(0f, 1f)
            return padV + usableH * (1f - ratio)
        }

        // Threshold safety cutoff horizontal dashed line
        val thresholdY = yFor(thresholdCelsius)
        drawLine(
            color = ThermalAmber.copy(alpha = 0.7f),
            start = Offset(padH, thresholdY),
            end = Offset(size.width - padH, thresholdY),
            strokeWidth = 1.25.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
        )

        // Build temperature polyline & subtle vertical fill gradient
        val linePath = Path()
        val fillPath = Path()
        val stepX = usableW / (samples.size - 1).coerceAtLeast(1)

        samples.forEachIndexed { idx, temp ->
            val x = padH + idx * stepX
            val y = yFor(temp)
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height - padV)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            if (idx == samples.lastIndex) {
                fillPath.lineTo(x, size.height - padV)
                fillPath.close()
            }
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(strokeColor.copy(alpha = 0.25f), Color.Transparent),
                startY = padV,
                endY = size.height - padV
            )
        )
        drawPath(
            path = linePath,
            color = strokeColor,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Highlight latest real-time sample point
        val lastX = padH + (samples.size - 1) * stepX
        val lastY = yFor(latest)
        drawCircle(
            color = strokeColor.copy(alpha = 0.28f),
            radius = 9.dp.toPx(),
            center = Offset(lastX, lastY)
        )
        drawCircle(
            color = strokeColor,
            radius = 4.dp.toPx(),
            center = Offset(lastX, lastY)
        )
    }
}

@Composable
fun TelemetryStatChip(
    label: String,
    value: String,
    accentColor: Color = LumaCyan,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(PureOledBlack.copy(alpha = 0.7f))
            .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = LumaMuted,
            letterSpacing = 0.8.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            color = accentColor
        )
    }
}

@Composable
fun StatusPillBadge(
    text: String,
    color: Color,
    containerColor: Color = LumaCyanContainer,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(containerColor)
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.SemiBold
        )
    }
}
