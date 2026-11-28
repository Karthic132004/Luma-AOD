package com.example.ui.screens

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AodSettings
import com.example.data.PermissionStatus
import com.example.data.SanitizedAppNotification
import com.example.ui.components.LumaSwitchRow
import com.example.ui.components.ObsidianCard
import com.example.ui.components.PermissionReadinessRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPillBadge
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HairlineBorderSubtle
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LumaCyan
import com.example.ui.theme.LumaMuted
import com.example.ui.theme.LumaSilver
import com.example.ui.theme.PureOledBlack
import com.example.ui.theme.ShieldEmerald
import com.example.ui.theme.ShieldEmeraldContainer
import com.example.ui.theme.ThermalAmber

@Composable
fun ControlsScreen(
    settings: AodSettings,
    permissions: PermissionStatus,
    notifications: List<SanitizedAppNotification>,
    onGrantOverlayPermission: () -> Unit,
    onGrantNotificationAccess: () -> Unit,
    onRequestPostNotifications: () -> Unit,
    onToggleTouchPassThrough: (Boolean) -> Unit,
    onToggleDoubleTapWake: (Boolean) -> Unit,
    onToggleHardwareWake: (Boolean) -> Unit,
    onToggleMirrorWallpaper: (Boolean) -> Unit,
    onPickCustomWallpaper: () -> Unit,
    onResetCustomWallpaper: () -> Unit,
    onToggle24HourFormat: (Boolean) -> Unit,
    onToggleShowBattery: (Boolean) -> Unit,
    onToggleShowNotifications: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val grayscaleFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // System Overlay & Notification Permissions Readiness
        item {
            ObsidianCard {
                SectionHeader(
                    eyebrow = "ANDROID SYSTEM ACCESS",
                    title = "Overlay & Mirror Readiness"
                )
                Spacer(modifier = Modifier.height(10.dp))

                PermissionReadinessRow(
                    icon = Icons.Rounded.Layers,
                    title = stringResource(R.string.perm_overlay_title),
                    description = stringResource(R.string.perm_overlay_desc),
                    isGranted = permissions.canDrawOverlays,
                    onGrantClick = onGrantOverlayPermission,
                    testTag = "grant_overlay_permission_button"
                )
                HorizontalDivider(color = HairlineBorderSubtle, modifier = Modifier.padding(vertical = 4.dp))

                PermissionReadinessRow(
                    icon = Icons.Rounded.PrivacyTip,
                    title = stringResource(R.string.perm_notif_title),
                    description = stringResource(R.string.perm_notif_desc),
                    isGranted = permissions.hasNotificationListenerAccess,
                    onGrantClick = onGrantNotificationAccess,
                    testTag = "grant_notification_listener_button"
                )

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    HorizontalDivider(color = HairlineBorderSubtle, modifier = Modifier.padding(vertical = 4.dp))
                    PermissionReadinessRow(
                        icon = Icons.Rounded.NotificationsActive,
                        title = stringResource(R.string.perm_post_notif_title),
                        description = stringResource(R.string.perm_post_notif_desc),
                        isGranted = permissions.hasPostNotificationsPermission,
                        onGrantClick = onRequestPostNotifications,
                        testTag = "grant_post_notifications_button"
                    )
                }
            }
        }

        // Interaction & Unlock Controls
        item {
            ObsidianCard {
                SectionHeader(
                    eyebrow = "INTERACTION & WAKE",
                    title = "Touch Pass-Through & Triggers"
                )
                Spacer(modifier = Modifier.height(10.dp))

                LumaSwitchRow(
                    icon = Icons.Rounded.LockOpen,
                    title = stringResource(R.string.touch_passthrough_title),
                    subtitle = stringResource(R.string.touch_passthrough_desc),
                    checked = settings.touchPassThroughEnabled,
                    onCheckedChange = onToggleTouchPassThrough,
                    testTag = "switch_touch_passthrough"
                )
                HorizontalDivider(color = HairlineBorderSubtle, modifier = Modifier.padding(vertical = 4.dp))

                LumaSwitchRow(
                    icon = Icons.Rounded.TouchApp,
                    title = stringResource(R.string.double_tap_wake_title),
                    subtitle = stringResource(R.string.double_tap_wake_desc),
                    checked = settings.doubleTapToWake,
                    onCheckedChange = onToggleDoubleTapWake,
                    testTag = "switch_double_tap_wake"
                )
                HorizontalDivider(color = HairlineBorderSubtle, modifier = Modifier.padding(vertical = 4.dp))

                LumaSwitchRow(
                    icon = Icons.Rounded.VolumeUp,
                    title = stringResource(R.string.hardware_wake_title),
                    subtitle = stringResource(R.string.hardware_wake_desc),
                    checked = settings.hardwareButtonWake,
                    onCheckedChange = onToggleHardwareWake,
                    testTag = "switch_hardware_wake"
                )
            }
        }

        // Wallpaper Mirroring & Monochrome Element Toggles
        item {
            ObsidianCard {
                SectionHeader(
                    eyebrow = "LOCK SCREEN MIRRORING",
                    title = "Backdrop & Clock Elements"
                )
                Spacer(modifier = Modifier.height(10.dp))

                LumaSwitchRow(
                    icon = Icons.Rounded.Image,
                    title = stringResource(R.string.mirror_wallpaper_title),
                    subtitle = stringResource(R.string.mirror_wallpaper_desc),
                    checked = settings.mirrorWallpaper,
                    onCheckedChange = onToggleMirrorWallpaper,
                    testTag = "switch_mirror_wallpaper"
                )

                if (settings.mirrorWallpaper) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onPickCustomWallpaper,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("pick_custom_wallpaper_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Image,
                                contentDescription = null,
                                tint = LumaCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.choose_wallpaper_action),
                                style = MaterialTheme.typography.labelLarge,
                                color = LumaCyan
                            )
                        }
                        if (!settings.customWallpaperUri.isNullOrBlank()) {
                            TextButton(
                                onClick = onResetCustomWallpaper,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("reset_wallpaper_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.reset_wallpaper_action),
                                    color = LumaMuted
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = HairlineBorderSubtle, modifier = Modifier.padding(vertical = 8.dp))

                LumaSwitchRow(
                    icon = Icons.Rounded.Schedule,
                    title = stringResource(R.string.format_24h_title),
                    subtitle = stringResource(R.string.format_24h_desc),
                    checked = settings.use24HourFormat,
                    onCheckedChange = onToggle24HourFormat,
                    testTag = "switch_24h_format"
                )
                HorizontalDivider(color = HairlineBorderSubtle, modifier = Modifier.padding(vertical = 4.dp))

                LumaSwitchRow(
                    icon = Icons.Rounded.BatteryStd,
                    title = "Monochrome Battery Readout",
                    subtitle = "Show live battery percentage and charging indicator on AOD.",
                    checked = settings.showBatteryPercentage,
                    onCheckedChange = onToggleShowBattery,
                    testTag = "switch_show_battery"
                )
            }
        }

        // Strict Notification Privacy Vault Inspector
        item {
            ObsidianCard(
                borderColor = ShieldEmerald.copy(alpha = 0.35f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader(
                        eyebrow = "ZERO-CONTENT PRIVACY FILTER",
                        title = stringResource(R.string.privacy_lock_title),
                        modifier = Modifier.weight(1f)
                    )
                    StatusPillBadge(
                        text = "LOCKED",
                        color = ShieldEmerald,
                        containerColor = ShieldEmeraldContainer
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.privacy_lock_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = LumaMuted
                )

                Spacer(modifier = Modifier.height(10.dp))

                LumaSwitchRow(
                    icon = Icons.Rounded.NotificationsNone,
                    title = "Display App-Only Badges on AOD",
                    subtitle = "Show monochrome app icon and app name without text previews.",
                    checked = settings.showPrivacyNotifications,
                    onCheckedChange = onToggleShowNotifications,
                    iconTint = ShieldEmerald,
                    testTag = "switch_show_privacy_notifs"
                )

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(PureOledBlack)
                        .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp))
                        .padding(14.dp)
                ) {
                    if (!permissions.hasNotificationListenerAccess) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.PrivacyTip,
                                contentDescription = null,
                                tint = ThermalAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Grant Notification Access above to mirror active app badges with zero content exposure.",
                                style = MaterialTheme.typography.bodySmall,
                                color = LumaMuted
                            )
                        }
                    } else if (notifications.isEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsNone,
                                contentDescription = null,
                                tint = LumaMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "No active notifications right now. Incoming alerts will appear here as Icon + App Name only.",
                                style = MaterialTheme.typography.bodySmall,
                                color = LumaMuted
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "LIVE SANITIZED QUEUE (${notifications.size})",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                color = ShieldEmerald,
                                letterSpacing = 1.sp
                            )
                            notifications.forEach { item ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (item.iconBitmap != null) {
                                        Image(
                                            bitmap = item.iconBitmap.asImageBitmap(),
                                            contentDescription = item.appName,
                                            colorFilter = grayscaleFilter,
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.NotificationsNone,
                                            contentDescription = item.appName,
                                            tint = LumaSilver,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = item.appName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = LumaSilver,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "CONTENT STRIPPED",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 10.sp,
                                        color = LumaMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
