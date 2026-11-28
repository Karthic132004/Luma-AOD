package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DisplaySettings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.LumaTab
import com.example.ui.screens.ControlsScreen
import com.example.ui.screens.SafetyScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.HairlineBorderSubtle
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LumaCyan
import com.example.ui.theme.LumaCyanContainer
import com.example.ui.theme.LumaMuted
import com.example.ui.theme.LumaSilver
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ThermalAmber
import java.util.Locale

private data class NavDestination(
    val tab: LumaTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val lumaDestinations = listOf(
    NavDestination(
        tab = LumaTab.STUDIO,
        labelRes = R.string.nav_studio,
        selectedIcon = Icons.Rounded.DisplaySettings,
        unselectedIcon = Icons.Outlined.DisplaySettings,
        testTag = "nav_tab_studio"
    ),
    NavDestination(
        tab = LumaTab.CONTROLS,
        labelRes = R.string.nav_controls,
        selectedIcon = Icons.Rounded.Tune,
        unselectedIcon = Icons.Outlined.Tune,
        testTag = "nav_tab_controls"
    ),
    NavDestination(
        tab = LumaTab.SAFETY,
        labelRes = R.string.nav_safety,
        selectedIcon = Icons.Rounded.Shield,
        unselectedIcon = Icons.Outlined.Shield,
        testTag = "nav_tab_safety"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LumaApp(
    viewModel: LumaViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val pixelShift by viewModel.pixelShift.collectAsStateWithLifecycle()
    val battery by viewModel.battery.collectAsStateWithLifecycle()
    val thermal by viewModel.thermal.collectAsStateWithLifecycle()
    val notifications by viewModel.sanitizedNotifications.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(LumaTab.STUDIO) }

    // Return to Studio tab on system Back when on a secondary destination
    BackHandler(enabled = currentTab != LumaTab.STUDIO) {
        currentTab = LumaTab.STUDIO
    }

    // Re-check overlay & notification permissions whenever user returns from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Zero-permission Android Photo Picker for custom lock screen mirror wallpaper
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.setCustomWallpaperUri(uri)
        }
    }

    // Runtime POST_NOTIFICATIONS launcher for Android 13+
    val postNotificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissions()
    }

    val launchOverlaySettings = {
        runCatching { context.startActivity(viewModel.createOverlayPermissionIntent()) }
        Unit
    }
    val launchNotificationListenerSettings = {
        runCatching { context.startActivity(viewModel.createNotificationListenerSettingsIntent()) }
        Unit
    }
    val requestPostNotifications = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            postNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        val useNavigationRail = maxWidth >= 600.dp

        val topBar: @Composable () -> Unit = {
            Column {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.DarkMode,
                                contentDescription = "Luma AOD logo",
                                tint = LumaCyan,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = LumaSilver
                            )
                        }
                    },
                    actions = {
                        Text(
                            text = "${String.format(Locale.US, "%.1f", thermal.currentTempCelsius)}°C",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = if (thermal.isOverThreshold) ThermalAmber else LumaMuted,
                            modifier = Modifier.padding(end = 18.dp)
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = ObsidianBg,
                        titleContentColor = LumaSilver
                    ),
                    windowInsets = WindowInsets.statusBars
                )
                HorizontalDivider(color = HairlineBorderSubtle)
            }
        }

        val screenContent: @Composable (Modifier) -> Unit = { contentMod ->
            Box(
                modifier = contentMod.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)
                ) {
                    when (currentTab) {
                        LumaTab.STUDIO -> StudioScreen(
                            settings = settings,
                            pixelShift = pixelShift,
                            battery = battery,
                            thermal = thermal,
                            notifications = notifications,
                            permissions = permissions,
                            onToggleMaster = viewModel::setMasterEnabled,
                            onInstantThermalToggle = viewModel::instantThermalToggle,
                            onDimmingOpacityChange = viewModel::setDimmingOpacity,
                            onClockLuminanceChange = viewModel::setClockLuminance,
                            onSelectClockStyle = viewModel::setClockStyle,
                            onTriggerShiftNow = viewModel::triggerImmediatePixelShift,
                            onLaunchFullScreenLockMode = viewModel::launchFullScreenLockMode,
                            onRequestOverlayPermission = launchOverlaySettings
                        )

                        LumaTab.CONTROLS -> ControlsScreen(
                            settings = settings,
                            permissions = permissions,
                            notifications = notifications,
                            onGrantOverlayPermission = launchOverlaySettings,
                            onGrantNotificationAccess = launchNotificationListenerSettings,
                            onRequestPostNotifications = requestPostNotifications,
                            onToggleTouchPassThrough = viewModel::setTouchPassThrough,
                            onToggleDoubleTapWake = viewModel::setDoubleTapToWake,
                            onToggleHardwareWake = viewModel::setHardwareButtonWake,
                            onToggleMirrorWallpaper = viewModel::setMirrorWallpaper,
                            onPickCustomWallpaper = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onResetCustomWallpaper = { viewModel.setCustomWallpaperUri(null) },
                            onToggle24HourFormat = viewModel::setUse24HourFormat,
                            onToggleShowBattery = viewModel::setShowBatteryPercentage,
                            onToggleShowNotifications = viewModel::setShowPrivacyNotifications
                        )

                        LumaTab.SAFETY -> SafetyScreen(
                            settings = settings,
                            thermal = thermal,
                            battery = battery,
                            pixelShift = pixelShift,
                            onThermalThresholdChange = viewModel::setThermalThresholdCelsius,
                            onToggleAutoSuspend = viewModel::setAutoSuspendOnOverheat,
                            onInstantThermalToggle = viewModel::instantThermalToggle,
                            onTriggerShiftNow = viewModel::triggerImmediatePixelShift
                        )
                    }
                }
            }
        }

        if (useNavigationRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = ObsidianSurface,
                    modifier = Modifier
                        .fillMaxHeight()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    lumaDestinations.forEach { dest ->
                        val selected = currentTab == dest.tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { currentTab = dest.tab },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = stringResource(dest.labelRes)
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(dest.labelRes),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = LumaCyan,
                                selectedTextColor = LumaCyan,
                                indicatorColor = LumaCyanContainer,
                                unselectedIconColor = LumaMuted,
                                unselectedTextColor = LumaMuted
                            ),
                            modifier = Modifier.testTag(dest.testTag)
                        )
                    }
                }
                Scaffold(
                    containerColor = ObsidianBg,
                    topBar = topBar,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    modifier = Modifier.weight(1f)
                ) { innerPadding ->
                    screenContent(Modifier.padding(innerPadding))
                }
            }
        } else {
            Scaffold(
                containerColor = ObsidianBg,
                topBar = topBar,
                bottomBar = {
                    Column {
                        HorizontalDivider(color = HairlineBorderSubtle)
                        NavigationBar(
                            containerColor = ObsidianSurface,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            lumaDestinations.forEach { dest ->
                                val selected = currentTab == dest.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = dest.tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(dest.labelRes),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = LumaCyan,
                                        selectedTextColor = LumaCyan,
                                        indicatorColor = LumaCyanContainer,
                                        unselectedIconColor = LumaMuted,
                                        unselectedTextColor = LumaMuted
                                    ),
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                },
                contentWindowInsets = WindowInsets(0, 0, 0, 0)
            ) { innerPadding ->
                screenContent(Modifier.padding(innerPadding))
            }
        }
    }
}
