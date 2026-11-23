package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.audio.FloatingPlayerService
import com.example.storage.SettingsPreferencesManager
import com.example.model.LibraryCategory
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import com.example.R
import com.example.ui.components.ListenTogetherDialog
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import com.example.ui.components.SideNavigationDrawerContent
import kotlinx.coroutines.launch
import androidx.compose.runtime.remember
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import com.example.model.LocalAppThemePalette
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.EdgeLightingOverlay
import com.example.ui.components.LocalAppTextEditSettings
import com.example.ui.components.MiniPlayer
import com.example.ui.components.NaasirMusicLogo
import com.example.ui.components.RightEdgeSpeedometerVolumeGauge
import com.example.ui.components.Text
import com.example.ui.components.buildCustomTypography
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.ui.greenhive.GreenHiveBottomNavigationBar
import com.example.ui.greenhive.GreenHiveColorScheme
import com.example.ui.greenhive.GreenHiveColors
import com.example.ui.greenhive.GreenHiveLibraryScreen
import com.example.ui.greenhive.GreenHiveMiniPlayer
import com.example.ui.greenhive.GreenHiveNowPlayingScreen
import com.example.ui.greenhive.GreenHiveSideNavigationDrawerContent
import com.example.ui.greenhive.GreenHiveTopHeader
import com.example.ui.greenhive.GreenHiveAppPalette
import com.example.ui.greenhive.LocalIsGreenHive
import com.example.ui.neon.LocalIsNeonUi
import com.example.ui.neon.NeonBottomNavigationBar
import com.example.ui.neon.NeonFrostedBackdrop
import com.example.ui.neon.NeonLibraryScreen
import com.example.ui.neon.NeonMiniPlayer
import com.example.ui.neon.NeonNowPlayingScreen
import com.example.ui.neon.NeonSideNavigationDrawerContent
import com.example.ui.neon.NeonTopHeader
import com.example.ui.neon.NeonUiAppPalette
import com.example.ui.neon.NeonUiColorScheme
import com.example.ui.neon.NeonUiColors
import com.example.ui.screens.EqualizerScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SpatialScreen
import com.example.ui.screens.SpatialSubScreen
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.PurpleNeon
import com.example.viewmodel.AppTab
import com.example.viewmodel.MusicViewModel

@Composable
fun MainScreen(
    viewModel: MusicViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val sortedSongs by viewModel.sortedSongs.collectAsStateWithLifecycle()
    val songSortOption by viewModel.songSortOption.collectAsStateWithLifecycle()
    val volumeLevel by viewModel.volumeLevel.collectAsStateWithLifecycle()
    val isSpeedometerVisible by viewModel.isSpeedometerVisible.collectAsStateWithLifecycle()
    val volumeGaugeSettings by viewModel.volumeGaugeSettings.collectAsStateWithLifecycle()
    val showTopBar by viewModel.showTopBar.collectAsStateWithLifecycle()
    val showBottomBar by viewModel.showBottomBar.collectAsStateWithLifecycle()
    val isSeekBarWavy by viewModel.isSeekBarWavy.collectAsStateWithLifecycle()
    val scrollToCurrentSongTrigger by viewModel.scrollToCurrentSongTrigger.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Permission setup for reading device audio and displaying playback notifications
    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val permissionsToRequest = remember {
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
                Manifest.permission.READ_MEDIA_AUDIO,
                Manifest.permission.POST_NOTIFICATIONS
            )
            Build.VERSION.SDK_INT <= Build.VERSION_CODES.P -> arrayOf(
                Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            )
            else -> arrayOf(
                Manifest.permission.READ_EXTERNAL_STORAGE
            )
        }
    }

    val prefsManager = remember { SettingsPreferencesManager(context) }

    val deleteConsentPrompt by viewModel.pendingDeletePrompt.collectAsStateWithLifecycle()
    val deleteConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        viewModel.onDeleteConsentResult(granted = result.resultCode == Activity.RESULT_OK)
    }

    LaunchedEffect(deleteConsentPrompt?.requestId) {
        val prompt = deleteConsentPrompt ?: return@LaunchedEffect
        try {
            val request = IntentSenderRequest.Builder(prompt.intentSender).build()
            deleteConsentLauncher.launch(request)
            viewModel.consumePendingDeletePrompt()
        } catch (t: Throwable) {
            viewModel.consumePendingDeletePrompt()
            viewModel.onDeleteConsentResult(
                granted = false,
                failureReason = "Unable to open delete confirmation"
            )
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        prefsManager.setInitialPermissionsPrompted(true)
        val isGranted = results[audioPermission] ?: (
            ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        )
        viewModel.onPermissionResult(isGranted)
    }

    LaunchedEffect(Unit) {
        val isAudioGranted = ContextCompat.checkSelfPermission(
            context,
            audioPermission
        ) == PackageManager.PERMISSION_GRANTED
        viewModel.onPermissionResult(isAudioGranted)

        // Once permission is granted ("jab ek baar permission aajaye"), never ask again
        if (isAudioGranted) {
            prefsManager.setInitialPermissionsPrompted(true)
        } else {
            // First open: If permissions have not been prompted yet, request music and notification permissions
            if (!prefsManager.hasPromptedInitialPermissions()) {
                val ungranted = permissionsToRequest.filter { perm ->
                    ContextCompat.checkSelfPermission(context, perm) != PackageManager.PERMISSION_GRANTED
                }.toTypedArray()

                if (ungranted.isNotEmpty()) {
                    prefsManager.setInitialPermissionsPrompted(true)
                    permissionLauncher.launch(ungranted)
                }
            }
        }
    }

    // Dynamic Navigation Bar transparency ONLY when Edge Lighting is enabled AND audio is playing; visible device navigation when off or paused
    val isEdgeLightingActive = uiState.edgeLightingSettings.isEnabled && uiState.playerState.isPlaying
    val activity = context as? Activity

    DisposableEffect(isEdgeLightingActive, uiState.selectedTheme) {
        val window = activity?.window
        if (window != null) {
            val originalNavBarColor = try { window.navigationBarColor } catch (_: Throwable) { 0 }
            try {
                val insetsController = androidx.core.view.WindowCompat.getInsetsController(window, window.decorView)
                if (isEdgeLightingActive) {
                    try { window.navigationBarColor = android.graphics.Color.TRANSPARENT } catch (_: Throwable) {}
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        try { window.isNavigationBarContrastEnforced = false } catch (_: Throwable) {}
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        try { window.navigationBarDividerColor = android.graphics.Color.TRANSPARENT } catch (_: Throwable) {}
                    }
                } else {
                    // When Edge Lighting is OFF, explicitly make device navigation visible, solid, and non-transparent
                    try { window.navigationBarColor = uiState.selectedTheme.surfaceColor.toArgb() } catch (_: Throwable) {}
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        try { window.isNavigationBarContrastEnforced = true } catch (_: Throwable) {}
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        try { window.navigationBarDividerColor = uiState.selectedTheme.outlineColor.toArgb() } catch (_: Throwable) {}
                    }
                    try { insetsController.show(androidx.core.view.WindowInsetsCompat.Type.navigationBars()) } catch (_: Throwable) {}
                    try { insetsController.isAppearanceLightNavigationBars = !uiState.selectedTheme.isDark } catch (_: Throwable) {}
                }
            } catch (_: Throwable) {}

            onDispose {
                try {
                    window.navigationBarColor = originalNavBarColor
                    val insetsController = androidx.core.view.WindowCompat.getInsetsController(window, window.decorView)
                    insetsController.show(androidx.core.view.WindowInsetsCompat.Type.navigationBars())
                } catch (t: Throwable) {}
            }
        } else {
            onDispose { }
        }
    }

    // Keep Screen On Window Flag Handler
    DisposableEffect(uiState.keepScreenOn) {
        val window = (context as? android.app.Activity)?.window
        if (uiState.keepScreenOn) {
            window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Shake to Skip Accelerometer Sensor Handler
    DisposableEffect(uiState.shakeToSkip) {
        if (!uiState.shakeToSkip) {
            onDispose { }
        } else {
            val sensorManager = context.getSystemService(android.content.Context.SENSOR_SERVICE) as? android.hardware.SensorManager
            val accelerometer = sensorManager?.getDefaultSensor(android.hardware.Sensor.TYPE_ACCELEROMETER)
            var lastShakeTime = 0L
            val listener = object : android.hardware.SensorEventListener {
                override fun onSensorChanged(event: android.hardware.SensorEvent?) {
                    if (event == null) return
                    val x = event.values[0]
                    val y = event.values[1]
                    val z = event.values[2]
                    val gX = x / android.hardware.SensorManager.GRAVITY_EARTH
                    val gY = y / android.hardware.SensorManager.GRAVITY_EARTH
                    val gZ = z / android.hardware.SensorManager.GRAVITY_EARTH
                    val gForce = kotlin.math.sqrt((gX * gX + gY * gY + gZ * gZ).toDouble()).toFloat()
                    if (gForce > 2.5f) {
                        val now = System.currentTimeMillis()
                        if (now - lastShakeTime > 1200L) {
                            lastShakeTime = now
                            viewModel.playNext()
                        }
                    }
                }
                override fun onAccuracyChanged(sensor: android.hardware.Sensor?, accuracy: Int) {}
            }
            sensorManager?.registerListener(listener, accelerometer, android.hardware.SensorManager.SENSOR_DELAY_UI)
            onDispose {
                sensorManager?.unregisterListener(listener)
            }
        }
    }

    val coroutineScope = rememberCoroutineScope()
    // Explicit local and ViewModel drawer state strictly initialized to false / closed on launch
    var isDrawerOpen by remember { mutableStateOf(false) }
    var isListenTogetherOpen by remember { mutableStateOf(false) }
    val syncManager = remember { com.example.sync.ListenTogetherSyncManager.getInstance(context) }
    val syncSessionState by syncManager.sessionState.collectAsStateWithLifecycle()
    val cloudManager = remember { com.example.sync.CloudPartySyncManager.getInstance(context) }
    val cloudState by cloudManager.cloudState.collectAsStateWithLifecycle()
    val isListenTogetherActive = syncSessionState.isHosting || syncSessionState.isConnectedToHost || cloudState.isHostingCloud || cloudState.isJoinedCloud

    // Enforce initial Closed state on app launch and screen creation
    LaunchedEffect(Unit) {
        isDrawerOpen = false
        viewModel.closeDrawer()
        viewModel.selectTab(AppTab.ALL_SONGS)
    }

    // Auto-navigate to Now Playing screen when successfully joined as a listener
    LaunchedEffect(cloudState.isJoinedCloud) {
        if (cloudState.isJoinedCloud) {
            isListenTogetherOpen = false
            viewModel.selectTab(AppTab.NOW_PLAYING)
        }
    }

    // Auto-navigate to Now Playing screen on Host device when a friend connects
    LaunchedEffect(cloudState.isHostingCloud, cloudState.activeListeners) {
        if (cloudState.isHostingCloud && cloudState.activeListeners > 1) {
            isListenTogetherOpen = false
            viewModel.selectTab(AppTab.NOW_PLAYING)
        }
    }

    // Local Wi-Fi sync fallback: auto-navigate to Now Playing on connect
    LaunchedEffect(syncSessionState.isConnectedToHost) {
        if (syncSessionState.isConnectedToHost) {
            isListenTogetherOpen = false
            viewModel.selectTab(AppTab.NOW_PLAYING)
        }
    }

    LaunchedEffect(syncSessionState.isHosting, syncSessionState.connectedPeerCount) {
        if (syncSessionState.isHosting && syncSessionState.connectedPeerCount > 0) {
            isListenTogetherOpen = false
            viewModel.selectTab(AppTab.NOW_PLAYING)
        }
    }

    // Reactively dismiss drawer whenever ViewModel signals closed state
    LaunchedEffect(uiState.isDrawerOpen) {
        if (!uiState.isDrawerOpen && isDrawerOpen) {
            isDrawerOpen = false
        }
    }

    // Close navigation drawer smoothly on back press if open
    BackHandler(enabled = isDrawerOpen || uiState.isDrawerOpen) {
        isDrawerOpen = false
        viewModel.closeDrawer()
    }

    // Intercept back press when on another tab to return to library smoothly
    BackHandler(enabled = !isDrawerOpen && !uiState.isDrawerOpen && uiState.selectedTab != AppTab.ALL_SONGS) {
        if (uiState.selectedTab == AppTab.NOW_PLAYING) {
            viewModel.setActiveCategory(LibraryCategory.SONGS)
            viewModel.requestScrollToCurrentSong()
        }
        viewModel.selectTab(AppTab.ALL_SONGS)
    }

    val activeNaturalTheme = uiState.selectedTheme
    val isNowPlaying = uiState.selectedTab == AppTab.NOW_PLAYING
    val isNeonUi = uiState.albumArtStyle == "Neon Ui"
    val isGreenHive = uiState.albumArtStyle == "Green Hive"
    val palette = when {
        isNeonUi -> NeonUiAppPalette
        isGreenHive -> GreenHiveAppPalette
        else -> com.example.model.getPaletteForPreset(activeNaturalTheme)
    }

    val handleMinimizeNowPlaying: () -> Unit = {
        val isFloatingEnabled = prefsManager.loadFloatingPlayerEnabled()
        val hasPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else true

        if (isFloatingEnabled && hasPermission) {
            FloatingPlayerService.start(context)
            activity?.moveTaskToBack(true)
        } else {
            viewModel.setActiveCategory(LibraryCategory.SONGS)
            viewModel.requestScrollToCurrentSong()
            viewModel.selectTab(AppTab.ALL_SONGS)
        }
    }

    val textEditSettings = uiState.appTextEditSettings
    val baseDensity = LocalDensity.current
    val customDensity = remember(baseDensity, textEditSettings.isEnabled, textEditSettings.textSizeScale) {
        if (textEditSettings.isEnabled) {
            Density(baseDensity.density, baseDensity.fontScale * textEditSettings.textSizeScale.coerceIn(0.75f, 1.45f))
        } else {
            baseDensity
        }
    }
    val baseAppTypography = com.example.ui.theme.Typography
    val customTypography = remember(baseAppTypography, textEditSettings, customDensity) {
        buildCustomTypography(baseAppTypography, textEditSettings, customDensity)
    }

    val neonThemeWrapper: @Composable (@Composable () -> Unit) -> Unit = { content ->
        when {
            isNeonUi -> {
                val view = androidx.compose.ui.platform.LocalView.current
                if (!view.isInEditMode) {
                    androidx.compose.runtime.SideEffect {
                        val window = (view.context as? Activity)?.window
                        if (window != null) {
                            val insetsController = androidx.core.view.WindowCompat.getInsetsController(window, view)
                            insetsController.isAppearanceLightStatusBars = true
                            insetsController.isAppearanceLightNavigationBars = true
                        }
                    }
                }
                MaterialTheme(
                    colorScheme = NeonUiColorScheme,
                    typography = customTypography,
                    content = content
                )
            }
            isGreenHive -> {
                val view = androidx.compose.ui.platform.LocalView.current
                if (!view.isInEditMode) {
                    androidx.compose.runtime.SideEffect {
                        val window = (view.context as? Activity)?.window
                        if (window != null) {
                            val insetsController = androidx.core.view.WindowCompat.getInsetsController(window, view)
                            insetsController.isAppearanceLightStatusBars = false
                            insetsController.isAppearanceLightNavigationBars = false
                        }
                    }
                }
                MaterialTheme(
                    colorScheme = GreenHiveColorScheme,
                    typography = customTypography,
                    content = content
                )
            }
            else -> {
                MyApplicationTheme(
                    naturalTheme = activeNaturalTheme,
                    isDarkTheme = activeNaturalTheme.isDark,
                    typography = customTypography,
                    content = content
                )
            }
        }
    }

    CompositionLocalProvider(
        LocalAppThemePalette provides palette,
        LocalIsNeonUi provides isNeonUi,
        LocalIsGreenHive provides isGreenHive,
        LocalAppTextEditSettings provides textEditSettings,
        LocalDensity provides customDensity
    ) {
        neonThemeWrapper {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        when {
                            isNeonUi -> Modifier.background(NeonUiColors.BackdropBrush)
                            isGreenHive -> Modifier.background(GreenHiveColors.BackdropBrush)
                            else -> Modifier
                        }
                    )
            ) {
                val useFullBleedGreenHiveNowPlaying = isGreenHive && isNowPlaying
                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars),
                    containerColor = if (isNeonUi || isGreenHive) Color.Transparent else MaterialTheme.colorScheme.background,
                    topBar = {
                        if (useFullBleedGreenHiveNowPlaying) {
                            // Dedicated Green Hive Now Playing header is placed at exact top of screen below statusBars
                        } else if (showTopBar) {
                            if (isNeonUi) {
                                val neonHeaderTitle = when (uiState.selectedTab) {
                                    AppTab.ALL_SONGS -> "LIBRARY"
                                    AppTab.NOW_PLAYING -> "NOW PLAYING"
                                    AppTab.EQUALIZER -> "EQUALIZER"
                                    AppTab.SPATIAL_3D -> "3D EFFECTS"
                                    AppTab.SETTINGS -> "SETTINGS"
                                }
                                NeonTopHeader(
                                    title = neonHeaderTitle,
                                    isListenTogetherActive = isListenTogetherActive,
                                    showRightShortcuts = !showBottomBar,
                                    onOpenDrawer = {
                                        isDrawerOpen = true
                                        viewModel.openDrawer()
                                    },
                                    onOpenListenTogether = { isListenTogetherOpen = true },
                                    onOpenSettings = { viewModel.selectTab(AppTab.SETTINGS) }
                                )
                            } else if (isGreenHive) {
                                val hiveHeaderTitle = when (uiState.selectedTab) {
                                    AppTab.ALL_SONGS -> "LIBRARY"
                                    AppTab.NOW_PLAYING -> "NOW PLAYING"
                                    AppTab.EQUALIZER -> "EQUALIZER"
                                    AppTab.SPATIAL_3D -> "3D EFFECTS"
                                    AppTab.SETTINGS -> "SETTINGS"
                                }
                                GreenHiveTopHeader(
                                    title = hiveHeaderTitle,
                                    isListenTogetherActive = isListenTogetherActive,
                                    showRightShortcuts = !showBottomBar,
                                    onOpenDrawer = {
                                        isDrawerOpen = true
                                        viewModel.openDrawer()
                                    },
                                    onOpenListenTogether = { isListenTogetherOpen = true },
                                    onOpenSettings = { viewModel.selectTab(AppTab.SETTINGS) }
                                )
                            } else {
                                NaasirTopBar(
                                    isPlaying = uiState.playerState.isPlaying,
                                    autoRotateActive = uiState.playerState.autoRotateEnabled,
                                    backgroundColor = MaterialTheme.colorScheme.background,
                                    primaryColor = palette.primaryAccent,
                                    isLightBackground = !activeNaturalTheme.isDark,
                                    isNowPlaying = isNowPlaying,
                                    showSettingsGear = !showBottomBar,
                                    showEqualizerIcon = true,
                                    showListenTogetherIcon = true,
                                    isListenTogetherActive = isListenTogetherActive,
                                    onOpenListenTogether = { isListenTogetherOpen = true },
                                    onOpenDrawer = {
                                        isDrawerOpen = true
                                        viewModel.openDrawer()
                                    },
                                    onOpenSettings = { viewModel.selectTab(AppTab.SETTINGS) },
                                    onOpen3dEffects = { viewModel.selectTab(AppTab.SPATIAL_3D) },
                                    onMinimize = handleMinimizeNowPlaying
                                )
                            }
                        } else if (isGreenHive) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .height(44.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    IconButton(
                                        onClick = {
                                            isDrawerOpen = true
                                            viewModel.openDrawer()
                                        },
                                        modifier = Modifier
                                            .size(40.dp)
                                            .testTag("top_bar_menu_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Menu,
                                            contentDescription = "Open Navigation Menu",
                                            tint = GreenHiveColors.AcidLime,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    NaasirMusicLogo(
                                        size = 30.dp,
                                        animatedWavePulse = true,
                                        glowIntensity = 0.45f
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Naasir Music",
                                        color = GreenHiveColors.InkPrimary,
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (!showBottomBar) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        IconButton(
                                            onClick = { viewModel.selectTab(AppTab.SPATIAL_3D) },
                                            modifier = Modifier.size(38.dp).testTag("now_playing_corner_equalizer_button")
                                        ) {
                                            Icon(Icons.Default.GraphicEq, contentDescription = "3D Effects", tint = GreenHiveColors.AcidLime, modifier = Modifier.size(21.dp))
                                        }
                                        IconButton(
                                            onClick = { viewModel.selectTab(AppTab.SETTINGS) },
                                            modifier = Modifier.size(38.dp).testTag("now_playing_corner_settings_button")
                                        ) {
                                            Icon(Icons.Default.Settings, contentDescription = "Settings", tint = GreenHiveColors.AcidLime, modifier = Modifier.size(21.dp))
                                        }
                                    }
                                }
                            }
                        } else if (isNeonUi) {
                            val neonHeaderTitle = when (uiState.selectedTab) {
                                AppTab.ALL_SONGS -> "LIBRARY"
                                AppTab.NOW_PLAYING -> "NOW PLAYING"
                                AppTab.EQUALIZER -> "EQUALIZER"
                                AppTab.SPATIAL_3D -> "3D EFFECTS"
                                AppTab.SETTINGS -> "SETTINGS"
                            }
                            NeonTopHeader(
                                title = neonHeaderTitle,
                                isListenTogetherActive = isListenTogetherActive,
                                showRightShortcuts = !showBottomBar,
                                onOpenDrawer = {
                                    isDrawerOpen = true
                                    viewModel.openDrawer()
                                },
                                onOpenListenTogether = { isListenTogetherOpen = true },
                                onOpenSettings = { viewModel.selectTab(AppTab.SETTINGS) }
                            )
                        } else if (!showBottomBar) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        isDrawerOpen = true
                                        viewModel.openDrawer()
                                    },
                                    modifier = Modifier
                                        .size(40.dp)
                                        .testTag("now_playing_corner_menu_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Menu,
                                        contentDescription = "Open Navigation Menu",
                                        tint = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { isListenTogetherOpen = true },
                                        modifier = Modifier
                                            .size(40.dp)
                                            .testTag("now_playing_corner_listen_together_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Image(
                                                painter = painterResource(id = R.drawable.ic_listen_together),
                                                contentDescription = "Listen Together",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(21.dp)
                                                    .clip(CircleShape)
                                                    .then(
                                                        if (isListenTogetherActive) {
                                                            Modifier.border(1.dp, Color(0xFF10B981), CircleShape)
                                                        } else Modifier
                                                    )
                                            )
                                            if (isListenTogetherActive) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .align(Alignment.TopEnd)
                                                        .clip(CircleShape)
                                                        .background(Color(0xFF10B981))
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(4.dp))

                                    IconButton(
                                        onClick = { viewModel.selectTab(AppTab.SPATIAL_3D) },
                                        modifier = Modifier
                                            .size(40.dp)
                                            .testTag("now_playing_corner_equalizer_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.GraphicEq,
                                            contentDescription = "Open 3D Effects",
                                            tint = MaterialTheme.colorScheme.onBackground,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(4.dp))

                                    IconButton(
                                        onClick = { viewModel.selectTab(AppTab.SETTINGS) },
                                        modifier = Modifier
                                            .size(40.dp)
                                            .testTag("now_playing_corner_settings_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Settings,
                                            contentDescription = "Open Settings",
                                            tint = MaterialTheme.colorScheme.onBackground,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }
                        }
                        },
                        bottomBar = {
                            val isCloudGuest = cloudState.isJoinedCloud
                            val isLocalGuest = syncSessionState.isConnectedToHost
                            val isPartyGuest = viewModel.isPartyGuest() || isCloudGuest || isLocalGuest
                            val syncedTitle = when {
                                isCloudGuest && cloudState.syncedTitle.isNotEmpty() -> cloudState.syncedTitle
                                isLocalGuest && syncSessionState.syncedSongTitle.isNotEmpty() -> syncSessionState.syncedSongTitle
                                else -> cloudState.syncedTitle.ifEmpty { syncSessionState.syncedSongTitle }
                            }
                            val syncedArtist = when {
                                isCloudGuest && cloudState.syncedArtist.isNotEmpty() -> cloudState.syncedArtist
                                isLocalGuest && syncSessionState.syncedArtist.isNotEmpty() -> syncSessionState.syncedArtist
                                else -> "Party Host"
                            }
                            val syncedDur = when {
                                isCloudGuest && cloudState.syncedDurationMs > 0L -> cloudState.syncedDurationMs
                                isLocalGuest && syncSessionState.syncedDurationMs > 0L -> syncSessionState.syncedDurationMs
                                else -> uiState.playerState.durationMs.takeIf { it > 0L } ?: 180000L
                            }
                            val hasRealLoadedGuestPlayer = isPartyGuest &&
                                    uiState.playerState.currentSong != null &&
                                    uiState.playerState.currentSong!!.id != -999L

                            val partySong = if (isPartyGuest && syncedTitle.isNotEmpty()) {
                                com.example.model.Song(
                                    id = uiState.playerState.currentSong?.id ?: -999L,
                                    title = syncedTitle,
                                    artist = syncedArtist,
                                    album = "Listen Together",
                                    durationMs = syncedDur,
                                    uri = uiState.playerState.currentSong?.uri ?: android.net.Uri.EMPTY
                                )
                            } else null
                            val activeSong = if (isPartyGuest && partySong != null) partySong else (uiState.playerState.currentSong ?: uiState.songs.firstOrNull())
                            val shouldShowMiniPlayer = activeSong != null && uiState.selectedTab != AppTab.NOW_PLAYING

                            if (shouldShowMiniPlayer || showBottomBar) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .windowInsetsPadding(WindowInsets.navigationBars)
                                    ) {
                                    // Mini Player with Next/Prev/Play and Touchable Progress Bar
                                    // Stably docked at the bottom without flickering or scroll-jumping
                                    if (shouldShowMiniPlayer && activeSong != null) {
                                        val effectiveMiniPlaying = when {
                                            hasRealLoadedGuestPlayer -> uiState.playerState.isPlaying
                                            isPartyGuest && isCloudGuest -> cloudState.isHostPlaying
                                            isPartyGuest && isLocalGuest -> syncSessionState.isHostPlaying
                                            else -> uiState.playerState.isPlaying
                                        }
                                        val effectiveMiniDuration = when {
                                            hasRealLoadedGuestPlayer && uiState.playerState.durationMs > 0L -> uiState.playerState.durationMs
                                            isPartyGuest -> syncedDur
                                            uiState.playerState.durationMs > 0 -> uiState.playerState.durationMs
                                            else -> activeSong.durationMs
                                        }
                                        val effectiveMiniPosition = when {
                                            hasRealLoadedGuestPlayer -> uiState.playerState.currentPositionMs
                                            isPartyGuest && isCloudGuest -> cloudState.syncedPositionMs
                                            isPartyGuest && isLocalGuest -> syncSessionState.syncedPositionMs
                                            else -> uiState.playerState.currentPositionMs
                                        }

                                        if (isNeonUi) {
                                            NeonMiniPlayer(
                                                currentSong = activeSong,
                                                isPlaying = effectiveMiniPlaying,
                                                progressMs = effectiveMiniPosition,
                                                durationMs = effectiveMiniDuration,
                                                onPlayPauseClick = { viewModel.togglePlayPause() },
                                                onPreviousClick = { viewModel.playPrevious() },
                                                onNextClick = { viewModel.playNext() },
                                                onExpandClick = { viewModel.selectTab(AppTab.NOW_PLAYING) }
                                            )
                                        } else if (isGreenHive) {
                                            GreenHiveMiniPlayer(
                                                currentSong = activeSong,
                                                isPlaying = effectiveMiniPlaying,
                                                progressMs = effectiveMiniPosition,
                                                durationMs = effectiveMiniDuration,
                                                onPlayPauseClick = { viewModel.togglePlayPause() },
                                                onPreviousClick = { viewModel.playPrevious() },
                                                onNextClick = { viewModel.playNext() },
                                                onExpandClick = { viewModel.selectTab(AppTab.NOW_PLAYING) }
                                            )
                                        } else {
                                            MiniPlayer(
                                                currentSong = activeSong,
                                                isPlaying = effectiveMiniPlaying,
                                                progressMs = effectiveMiniPosition,
                                                durationMs = effectiveMiniDuration,
                                                autoRotateActive = uiState.playerState.autoRotateEnabled,
                                                onPlayPauseClick = { viewModel.togglePlayPause() },
                                                onPreviousClick = { viewModel.playPrevious() },
                                                onNextClick = { viewModel.playNext() },
                                                onSeekTo = { viewModel.seekTo(it) },
                                                onExpandClick = { viewModel.selectTab(AppTab.NOW_PLAYING) },
                                                isFastForwarding = uiState.playerState.isFastForwarding,
                                                isRewinding = uiState.playerState.isRewinding,
                                                onStartFastForward = { viewModel.startFastForward() },
                                                onStopFastForward = { viewModel.stopFastForward() },
                                                onStartRewind = { viewModel.startRewind() },
                                                onStopRewind = { viewModel.stopRewind() },
                                                customVisualizerText = uiState.customVisualizerText,
                                                showVisualizerText = uiState.showVisualizerText,
                                                visualizerTextColor = if (uiState.visualizerTextColorHex == 0xFF00E5FFL) palette.primaryAccent else Color(uiState.visualizerTextColorHex),
                                                isCosmicOrbit = false,
                                                isPartyGuest = isPartyGuest,
                                                isSeekBarWavy = isSeekBarWavy
                                            )
                                        }
                                    }

                                    // Themed Bottom Navigation Bar (only rendered when showBottomBar is true)
                                    if (showBottomBar) {
                                        if (isNeonUi) {
                                            NeonBottomNavigationBar(
                                                selectedTab = uiState.selectedTab,
                                                hasActiveAudioFx = uiState.playerState.autoRotateEnabled || uiState.playerState.equalizerState.isEnabled,
                                                onSelectTab = { viewModel.selectTab(it) }
                                            )
                                        } else if (isGreenHive) {
                                            GreenHiveBottomNavigationBar(
                                                selectedTab = uiState.selectedTab,
                                                hasActiveAudioFx = uiState.playerState.autoRotateEnabled || uiState.playerState.equalizerState.isEnabled,
                                                onSelectTab = { viewModel.selectTab(it) }
                                            )
                                        } else {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(MaterialTheme.colorScheme.surface)
                                        ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    // Top subtle accent line
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(1.dp)
                                            .background(
                                                Brush.horizontalGradient(
                                                    colors = listOf(
                                                        palette.primaryAccent.copy(alpha = 0.15f),
                                                        palette.primaryAccent.copy(alpha = 0.60f),
                                                        palette.secondaryAccent.copy(alpha = 0.60f),
                                                        palette.primaryAccent.copy(alpha = 0.15f)
                                                    )
                                                )
                                            )
                                    )

                                    NavigationBar(
                                        containerColor = Color.Transparent,
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                        tonalElevation = 0.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(72.dp)
                                            .testTag("main_bottom_nav")
                                    ) {
                                        val navItemColors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )

                                        // Tab 1: Library
                                        val isLibrarySelected = uiState.selectedTab == AppTab.ALL_SONGS
                                        NavigationBarItem(
                                            selected = isLibrarySelected,
                                            onClick = { viewModel.selectTab(AppTab.ALL_SONGS) },
                                            icon = {
                                                Icon(
                                                    imageVector = Icons.Default.LibraryMusic,
                                                    contentDescription = "Library",
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = "Library",
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Clip,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 11.5.sp,
                                                        fontWeight = if (isLibrarySelected) FontWeight.Bold else FontWeight.Medium,
                                                        letterSpacing = (-0.2).sp
                                                    ),
                                                    color = if (isLibrarySelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            },
                                            colors = navItemColors,
                                            modifier = Modifier.testTag("nav_tab_library")
                                        )

                                        // Tab 2: Now Playing
                                        val isNowPlayingSelected = uiState.selectedTab == AppTab.NOW_PLAYING
                                        NavigationBarItem(
                                            selected = isNowPlayingSelected,
                                            onClick = { viewModel.selectTab(AppTab.NOW_PLAYING) },
                                            icon = {
                                                Icon(
                                                    imageVector = Icons.Default.PlayCircle,
                                                    contentDescription = "Now Playing",
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = "Now Playing",
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Clip,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 11.5.sp,
                                                        fontWeight = if (isNowPlayingSelected) FontWeight.Bold else FontWeight.Medium,
                                                        letterSpacing = (-0.2).sp
                                                    ),
                                                    color = if (isNowPlayingSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            },
                                            colors = navItemColors,
                                            modifier = Modifier.testTag("nav_tab_now_playing")
                                        )

                                        // Tab 3: 3D Effects (with 13-Band Equalizer & Spatial Audio FX)
                                        val isSpatialSelected = uiState.selectedTab == AppTab.SPATIAL_3D || uiState.selectedTab == AppTab.EQUALIZER
                                        NavigationBarItem(
                                            selected = isSpatialSelected,
                                            onClick = { viewModel.selectTab(AppTab.SPATIAL_3D) },
                                            icon = {
                                                BadgedBox(
                                                    badge = {
                                                        if (uiState.playerState.autoRotateEnabled || uiState.playerState.equalizerState.isEnabled) {
                                                            Badge(
                                                                containerColor = palette.secondaryAccent,
                                                                modifier = Modifier.size(6.dp)
                                                            )
                                                        }
                                                    }
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.SurroundSound,
                                                        contentDescription = "3D Effects",
                                                        modifier = Modifier.size(24.dp)
                                                    )
                                                }
                                            },
                                            label = {
                                                Text(
                                                    text = "3D Effects",
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Clip,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 11.5.sp,
                                                        fontWeight = if (isSpatialSelected) FontWeight.Bold else FontWeight.Medium,
                                                        letterSpacing = (-0.2).sp
                                                    ),
                                                    color = if (isSpatialSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            },
                                            colors = navItemColors,
                                            modifier = Modifier.testTag("nav_tab_spatial_3d")
                                        )

                                        // Tab 5: Settings
                                        val isSettingsSelected = uiState.selectedTab == AppTab.SETTINGS
                                        NavigationBarItem(
                                            selected = isSettingsSelected,
                                            onClick = { viewModel.selectTab(AppTab.SETTINGS) },
                                            icon = {
                                                Icon(
                                                    imageVector = Icons.Default.Settings,
                                                    contentDescription = "Settings",
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = "Settings",
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Clip,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 11.5.sp,
                                                        fontWeight = if (isSettingsSelected) FontWeight.Bold else FontWeight.Medium,
                                                        letterSpacing = (-0.2).sp
                                                    ),
                                                    color = if (isSettingsSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            },
                                            colors = navItemColors,
                                            modifier = Modifier.testTag("nav_tab_settings")
                                        )
                                    }
                                }
                            }
                                        }
                        }
                    }
                }
            }
        ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (uiState.selectedTab) {
                            AppTab.ALL_SONGS -> {
                                if (isNeonUi) {
                                    NeonLibraryScreen(
                                        songs = uiState.songs,
                                        filteredSongs = uiState.filteredSongs,
                                        sortedSongs = sortedSongs,
                                        categoryIndex = uiState.categoryIndex,
                                        currentSong = uiState.playerState.currentSong,
                                        isPlaying = uiState.playerState.isPlaying,
                                        isScanning = uiState.isScanning,
                                        searchQuery = uiState.searchQuery,
                                        hasStoragePermission = uiState.hasStoragePermission,
                                        favoriteIds = uiState.playerState.favoriteIds,
                                        activeCategory = uiState.activeCategory,
                                        categoryEventId = uiState.categoryEventId,
                                        sortOption = songSortOption,
                                        onSortOptionSelected = { viewModel.setSongSortOption(it) },
                                        onSearchChange = { viewModel.updateSearchQuery(it) },
                                        onSongClick = { song ->
                                            viewModel.playSong(song)
                                            viewModel.selectTab(AppTab.NOW_PLAYING)
                                        },
                                        onShuffleAllClick = { viewModel.playAllShuffled() },
                                        onRescanClick = { viewModel.scanDeviceAudio(forceRescan = true) },
                                        onRequestPermissionClick = { permissionLauncher.launch(permissionsToRequest) },
                                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                                        onRenameSong = { id, title, artist -> viewModel.renameSong(id, title, artist) },
                                        onDeleteSong = { id -> viewModel.deleteSong(id) },
                                        onSetCustomAlbumArt = { id, uri -> viewModel.setCustomAlbumArt(id, uri) }
                                    )
                                } else if (isGreenHive) {
                                    GreenHiveLibraryScreen(
                                        songs = uiState.songs,
                                        filteredSongs = uiState.filteredSongs,
                                        sortedSongs = sortedSongs,
                                        categoryIndex = uiState.categoryIndex,
                                        currentSong = uiState.playerState.currentSong,
                                        isPlaying = uiState.playerState.isPlaying,
                                        isScanning = uiState.isScanning,
                                        searchQuery = uiState.searchQuery,
                                        hasStoragePermission = uiState.hasStoragePermission,
                                        favoriteIds = uiState.playerState.favoriteIds,
                                        activeCategory = uiState.activeCategory,
                                        categoryEventId = uiState.categoryEventId,
                                        sortOption = songSortOption,
                                        onSortOptionSelected = { viewModel.setSongSortOption(it) },
                                        onSelectCategory = { viewModel.setActiveCategory(it) },
                                        onSearchChange = { viewModel.updateSearchQuery(it) },
                                        onSongClick = { song ->
                                            viewModel.playSong(song)
                                            viewModel.selectTab(AppTab.NOW_PLAYING)
                                        },
                                        onShuffleAllClick = { viewModel.playAllShuffled() },
                                        onRescanClick = { viewModel.scanDeviceAudio(forceRescan = true) },
                                        onRequestPermissionClick = { permissionLauncher.launch(permissionsToRequest) },
                                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                                        onRenameSong = { id, title, artist -> viewModel.renameSong(id, title, artist) },
                                        onDeleteSong = { id -> viewModel.deleteSong(id) },
                                        onSetCustomAlbumArt = { id, uri -> viewModel.setCustomAlbumArt(id, uri) }
                                    )
                                } else {
                                    LibraryScreen(
                                        songs = uiState.songs,
                                        filteredSongs = uiState.filteredSongs,
                                        sortedSongs = sortedSongs,
                                        simpleSongs = uiState.simpleSongs,
                                        categoryIndex = uiState.categoryIndex,
                                        currentSong = uiState.playerState.currentSong,
                                        isPlaying = uiState.playerState.isPlaying,
                                        isScanning = uiState.isScanning,
                                        searchQuery = uiState.searchQuery,
                                        hasStoragePermission = uiState.hasStoragePermission,
                                        favoriteIds = uiState.playerState.favoriteIds,
                                        activeCategory = uiState.activeCategory,
                                        categoryEventId = uiState.categoryEventId,
                                        scrollToCurrentSongTrigger = scrollToCurrentSongTrigger,
                                        sortOption = songSortOption,
                                        onSortOptionSelected = { viewModel.setSongSortOption(it) },
                                        onSelectCategory = { viewModel.setActiveCategory(it) },
                                        onSearchChange = { viewModel.updateSearchQuery(it) },
                                        onSongClick = { song ->
                                            viewModel.playSong(song)
                                            viewModel.selectTab(AppTab.NOW_PLAYING)
                                        },
                                        onShuffleAllClick = { viewModel.playAllShuffled() },
                                        onRescanClick = { viewModel.scanDeviceAudio(forceRescan = true) },
                                        onRequestPermissionClick = { permissionLauncher.launch(permissionsToRequest) },
                                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                                        onRenameSong = { id, title, artist -> viewModel.renameSong(id, title, artist) },
                                        onDeleteSong = { id -> viewModel.deleteSong(id) },
                                        onSetCustomAlbumArt = { id, uri -> viewModel.setCustomAlbumArt(id, uri) }
                                    )
                                }
                            }

                            AppTab.NOW_PLAYING -> {
                                val isCloudGuestNP = cloudState.isJoinedCloud
                                val isLocalGuestNP = syncSessionState.isConnectedToHost
                                val isPartyGuestNowPlaying = viewModel.isPartyGuest() || isCloudGuestNP || isLocalGuestNP
                                val syncedTitleNP = when {
                                    isCloudGuestNP && cloudState.syncedTitle.isNotEmpty() -> cloudState.syncedTitle
                                    isLocalGuestNP && syncSessionState.syncedSongTitle.isNotEmpty() -> syncSessionState.syncedSongTitle
                                    else -> cloudState.syncedTitle.ifEmpty { syncSessionState.syncedSongTitle }
                                }
                                val syncedArtistNP = when {
                                    isCloudGuestNP && cloudState.syncedArtist.isNotEmpty() -> cloudState.syncedArtist
                                    isLocalGuestNP && syncSessionState.syncedArtist.isNotEmpty() -> syncSessionState.syncedArtist
                                    else -> "Party Host"
                                }
                                val syncedDurNP = when {
                                    isCloudGuestNP && cloudState.syncedDurationMs > 0L -> cloudState.syncedDurationMs
                                    isLocalGuestNP && syncSessionState.syncedDurationMs > 0L -> syncSessionState.syncedDurationMs
                                    else -> uiState.playerState.durationMs.takeIf { it > 0L } ?: 180000L
                                }
                                val hasRealLoadedPlayerNP = isPartyGuestNowPlaying &&
                                        uiState.playerState.currentSong != null &&
                                        uiState.playerState.currentSong!!.id != -999L

                                val effectiveSong = if (isPartyGuestNowPlaying && syncedTitleNP.isNotEmpty()) {
                                    com.example.model.Song(
                                        id = uiState.playerState.currentSong?.id ?: -999L,
                                        title = syncedTitleNP,
                                        artist = syncedArtistNP,
                                        album = "Listen Together",
                                        durationMs = syncedDurNP,
                                        uri = uiState.playerState.currentSong?.uri ?: android.net.Uri.EMPTY
                                    )
                                } else uiState.playerState.currentSong

                                val effectiveDuration = when {
                                    hasRealLoadedPlayerNP && uiState.playerState.durationMs > 0L -> uiState.playerState.durationMs
                                    isPartyGuestNowPlaying -> syncedDurNP
                                    else -> uiState.playerState.durationMs
                                }

                                val effectivePosition = when {
                                    hasRealLoadedPlayerNP -> uiState.playerState.currentPositionMs
                                    isPartyGuestNowPlaying && isCloudGuestNP -> cloudState.syncedPositionMs
                                    isPartyGuestNowPlaying && isLocalGuestNP -> syncSessionState.syncedPositionMs
                                    else -> uiState.playerState.currentPositionMs
                                }

                                val effectiveIsPlaying = when {
                                    hasRealLoadedPlayerNP -> uiState.playerState.isPlaying
                                    isPartyGuestNowPlaying && isCloudGuestNP -> cloudState.isHostPlaying
                                    isPartyGuestNowPlaying && isLocalGuestNP -> syncSessionState.isHostPlaying
                                    else -> uiState.playerState.isPlaying
                                }

                                val partyStatusText = if (isPartyGuestNowPlaying) {
                                    if (isCloudGuestNP) {
                                        "${cloudState.syncQualityLabel} • Host Control"
                                    } else {
                                        "Wi-Fi Direct • Host Control"
                                    }
                                } else ""

                                if (isNeonUi) {
                                    NeonNowPlayingScreen(
                                        currentSong = effectiveSong,
                                        isPlaying = effectiveIsPlaying,
                                        currentPositionMs = effectivePosition,
                                        durationMs = effectiveDuration,
                                        shuffleEnabled = uiState.playerState.shuffleEnabled,
                                        repeatMode = uiState.playerState.repeatMode,
                                        isFavorite = uiState.playerState.currentSong?.let { uiState.playerState.favoriteIds.contains(it.id) } == true,
                                        allSongs = uiState.songs,
                                        onTogglePlayPause = { viewModel.togglePlayPause() },
                                        onSeekTo = { viewModel.seekTo(it) },
                                        onNext = { viewModel.playNext() },
                                        onPrevious = { viewModel.playPrevious() },
                                        onToggleShuffle = { viewModel.toggleShuffle() },
                                        onCycleRepeat = { viewModel.cycleRepeatMode() },
                                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                                        onSongSelect = { song -> viewModel.playSong(song) },
                                        onEnsureTrackLoaded = { viewModel.ensureTrackLoaded(autoPlay = false) },
                                        isFastForwarding = uiState.playerState.isFastForwarding,
                                        isRewinding = uiState.playerState.isRewinding,
                                        onStartFastForward = { viewModel.startFastForward() },
                                        onStopFastForward = { viewModel.stopFastForward() },
                                        onStartRewind = { viewModel.startRewind() },
                                        onStopRewind = { viewModel.stopRewind() },
                                        onBack = {
                                            viewModel.setActiveCategory(LibraryCategory.SONGS)
                                            viewModel.requestScrollToCurrentSong()
                                            viewModel.selectTab(AppTab.ALL_SONGS)
                                        },
                                        isPartyGuest = isPartyGuestNowPlaying,
                                        partyBadgeText = partyStatusText,
                                        onOpenPartyControls = { isListenTogetherOpen = true }
                                    )
                                } else if (isGreenHive) {
                                    GreenHiveNowPlayingScreen(
                                        currentSong = effectiveSong,
                                        isPlaying = effectiveIsPlaying,
                                        currentPositionMs = effectivePosition,
                                        durationMs = effectiveDuration,
                                        shuffleEnabled = uiState.playerState.shuffleEnabled,
                                        repeatMode = uiState.playerState.repeatMode,
                                        isFavorite = uiState.playerState.currentSong?.let { uiState.playerState.favoriteIds.contains(it.id) } == true,
                                        allSongs = uiState.songs,
                                        onTogglePlayPause = { viewModel.togglePlayPause() },
                                        onSeekTo = { viewModel.seekTo(it) },
                                        onNext = { viewModel.playNext() },
                                        onPrevious = { viewModel.playPrevious() },
                                        onToggleShuffle = { viewModel.toggleShuffle() },
                                        onCycleRepeat = { viewModel.cycleRepeatMode() },
                                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                                        onSongSelect = { song -> viewModel.playSong(song) },
                                        onEnsureTrackLoaded = { viewModel.ensureTrackLoaded(autoPlay = false) },
                                        isFastForwarding = uiState.playerState.isFastForwarding,
                                        isRewinding = uiState.playerState.isRewinding,
                                        onStartFastForward = { viewModel.startFastForward() },
                                        onStopFastForward = { viewModel.stopFastForward() },
                                        onStartRewind = { viewModel.startRewind() },
                                        onStopRewind = { viewModel.stopRewind() },
                                        onBack = {
                                            viewModel.setActiveCategory(LibraryCategory.SONGS)
                                            viewModel.requestScrollToCurrentSong()
                                            viewModel.selectTab(AppTab.ALL_SONGS)
                                        },
                                        onOpenDrawer = {
                                            isDrawerOpen = true
                                            viewModel.openDrawer()
                                        },
                                        onOpenEqualizer = { viewModel.selectTab(AppTab.SPATIAL_3D) },
                                        onOpenSettings = { viewModel.selectTab(AppTab.SETTINGS) },
                                        isPartyGuest = isPartyGuestNowPlaying,
                                        partyBadgeText = partyStatusText,
                                        onOpenPartyControls = { isListenTogetherOpen = true },
                                        isBottomBarVisible = showBottomBar,
                                        isVisualizationEnabled = uiState.greenHiveVisualizationEnabled,
                                        visualizationStyle = uiState.greenHiveVisualizationStyle,
                                        audioSessionId = uiState.playerState.audioSessionId
                                    )
                                } else {
                                    NowPlayingScreen(
                                        currentSong = effectiveSong,
                                        isPlaying = effectiveIsPlaying,
                                        currentPositionMs = effectivePosition,
                                        durationMs = effectiveDuration,
                                        shuffleEnabled = uiState.playerState.shuffleEnabled,
                                        repeatMode = uiState.playerState.repeatMode,
                                        autoRotateActive = uiState.playerState.autoRotateEnabled,
                                        isFavorite = uiState.playerState.currentSong?.let { uiState.playerState.favoriteIds.contains(it.id) } == true,
                                        allSongs = uiState.songs,
                                        customThemeSettings = uiState.customThemeSettings,
                                        themePalette = palette,
                                        onTogglePlayPause = { viewModel.togglePlayPause() },
                                        onSeekTo = { viewModel.seekTo(it) },
                                        onNext = { viewModel.playNext() },
                                        onPrevious = { viewModel.playPrevious() },
                                        onSkipBackward10 = { viewModel.skipBackward10() },
                                        onSkipForward10 = { viewModel.skipForward10() },
                                        onToggleShuffle = { viewModel.toggleShuffle() },
                                        onCycleRepeat = { viewModel.cycleRepeatMode() },
                                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                                        onSongSelect = { song -> viewModel.playSong(song) },
                                        onEnsureTrackLoaded = { viewModel.ensureTrackLoaded(autoPlay = false) },
                                        isFastForwarding = uiState.playerState.isFastForwarding,
                                        isRewinding = uiState.playerState.isRewinding,
                                        albumArtStyle = uiState.albumArtStyle,
                                        spinningVinyl = uiState.spinningVinyl,
                                        onStartFastForward = { viewModel.startFastForward() },
                                        onStopFastForward = { viewModel.stopFastForward() },
                                        onStartRewind = { viewModel.startRewind() },
                                        onStopRewind = { viewModel.stopRewind() },
                                        onBack = {
                                            viewModel.setActiveCategory(LibraryCategory.SONGS)
                                            viewModel.requestScrollToCurrentSong()
                                            viewModel.selectTab(AppTab.ALL_SONGS)
                                        },
                                        onMinimize = handleMinimizeNowPlaying,
                                        isPartyGuest = isPartyGuestNowPlaying,
                                        partyBadgeText = partyStatusText,
                                        onOpenPartyControls = { isListenTogetherOpen = true },
                                        isSeekBarWavy = isSeekBarWavy
                                    )
                                }
                            }

                        AppTab.EQUALIZER,
                        AppTab.SPATIAL_3D -> {
                            SpatialScreen(
                                playerState = uiState.playerState,
                                onNavigateBack = {
                                    if (uiState.playerState.currentSong != null) {
                                        viewModel.selectTab(AppTab.NOW_PLAYING)
                                    } else {
                                        viewModel.selectTab(AppTab.ALL_SONGS)
                                    }
                                },
                                onSetEqualizerEnabled = { viewModel.setEqualizerEnabled(it) },
                                onSelectEqualizerPreset = { viewModel.setEqualizerPreset(it) },
                                onSetEqualizerBandGain = { band, gain -> viewModel.setEqualizerBandGain(band, gain) },
                                onSetEqualizerPreAmp = { viewModel.setEqualizerPreAmp(it) },
                                onSetEqualizerBassPunch = { viewModel.setEqualizerBassPunch(it) },
                                onSetEqualizerTrebleSparkle = { viewModel.setEqualizerTrebleSparkle(it) },
                                onSetReverbMaster = { viewModel.setReverbMaster(it) },
                                onSetReverbWetDryMix = { viewModel.setReverbWetDryMix(it) },
                                onSetReverbDecayTime = { viewModel.setReverbDecayTime(it) },
                                onSetReverbPreset = { viewModel.setReverbPreset(it) },
                                onSetRotationMaster = { viewModel.setAutoRotateEnabled(it) },
                                onSetRotationSpeedMultiplier = { viewModel.setRotationSpeedMultiplier(it) },
                                onSetRotationDirection = { viewModel.setAutoRotateDirection(it) },
                                onSetVirtualizerMaster = { viewModel.setVirtualizerMaster(it) },
                                onSetVirtualizerStrength = { viewModel.setVirtualizerStrength(it) },
                                onSetVirtualizerMode = { viewModel.setVirtualizerMode(it) },
                                onSetDpsMaster = { viewModel.setDpsMaster(it) },
                                onSetDpsProfile = { viewModel.setDpsProfile(it) },
                                onSetDpsBassBoost = { viewModel.setDpsBassBoost(it) },
                                onSetDpsClarity = { viewModel.setDpsClarity(it) },
                                onToggleAutoRotate = { viewModel.setAutoRotateEnabled(it) },
                                onSetAutoRotateSpeed = { viewModel.setAutoRotateSpeed(it) },
                                onSetDirection = { viewModel.setAutoRotateDirection(it) },
                                onSetStereoWidth = { viewModel.setStereoWidth(it) },
                                onToggleRandomRotation = { viewModel.setRandomRotationEnabled(it) },
                                onSetManualPan = { viewModel.setManualPan(it) },
                                onSetVirtualizer = { enabled, strength -> viewModel.setVirtualizer(enabled, strength) },
                                onSetBassBoost = { enabled, strength -> viewModel.setBassBoost(enabled, strength) },
                                onSetEnvironment = { viewModel.setSpatialEnvironment(it) },
                                onSetSoundstageDistance = { viewModel.setSoundstageDistance(it) },
                                onSetElevation = { viewModel.setElevation(it) },
                                onSetHeadShadow = { viewModel.setHeadShadow(it) },
                                onSetBinauralWidener = { viewModel.setBinauralWidener(it) },
                                onSetDelayEnabled = { viewModel.setDelayEnabled(it) },
                                onSetDelayTimeMs = { viewModel.setDelayTimeMs(it) },
                                onSetDelayFeedbackPercent = { viewModel.setDelayFeedbackPercent(it) },
                                onSetDelayMixPercent = { viewModel.setDelayMixPercent(it) },
                                onSetNaasir3dEnabled = { viewModel.setNaasir3dEnabled(it) },
                                onSelectNaasir3dPreset = { viewModel.setNaasir3dPreset(it) },
                                onSetNaasir3dDamp = { viewModel.setNaasir3dDamp(it) },
                                onSetNaasir3dFilter = { viewModel.setNaasir3dFilter(it) },
                                onSetNaasir3dFade = { viewModel.setNaasir3dFade(it) },
                                onSetNaasir3dPreDelay = { viewModel.setNaasir3dPreDelay(it) },
                                onSetNaasir3dPreDelayMix = { viewModel.setNaasir3dPreDelayMix(it) },
                                onSetNaasir3dSize = { viewModel.setNaasir3dSize(it) },
                                onSetNaasir3dMix = { viewModel.setNaasir3dMix(it) },
                                onSaveNaasir3dSettings = { viewModel.saveNaasir3dSettings() },
                                onResetNaasir3dDefaults = { viewModel.resetNaasir3dDefaults() },
                                initialSubScreen = if (isNeonUi && uiState.selectedTab == AppTab.EQUALIZER) {
                                    SpatialSubScreen.EQUALIZER_13_BAND
                                } else {
                                    null
                                }
                            )
                        }

                        AppTab.SETTINGS -> {
                            SettingsScreen(
                                playerState = uiState.playerState,
                                totalSongsCount = uiState.songs.size,
                                simpleSongsCount = uiState.simpleSongs.size,
                                selectedTheme = uiState.selectedTheme,
                                appThemeMode = uiState.appThemeMode,
                                onSetAppThemeMode = { viewModel.setAppThemeMode(it) },
                                customThemeSettings = uiState.customThemeSettings,
                                edgeLightingSettings = uiState.edgeLightingSettings,
                                edgeLightingShape = uiState.edgeLightingSettings.shape,
                                isVisualizerEnabled = uiState.isVisualizerEnabled,
                                selectedVisualizerEffectId = uiState.selectedVisualizerEffectId,
                                onSelectTheme = { viewModel.setTheme(it) },
                                onUpdateCustomThemeSettings = { viewModel.setCustomThemeSettings(it) },
                                onShuffleTheme = { viewModel.shuffleColors() },
                                onResetCustomTheme = { viewModel.resetThemeToDefault() },
                                onToggleCustomTheme = { viewModel.setCustomThemeEnabled(it) },
                                onSetEdgeLightingEnabled = { viewModel.setEdgeLightingEnabled(it) },
                                onSetNotificationEdgeLightingEnabled = { viewModel.setNotificationEdgeLightingEnabled(it) },
                                onSetEdgeLightingStyle = { viewModel.setEdgeLightingStyle(it) },
                                onSetEdgeLightingShape = { viewModel.setEdgeLightingShape(it) },
                                onSetEdgeLightingSpeed = { viewModel.setEdgeLightingSpeed(it) },
                                onSetEdgeLightingStrokeWidth = { viewModel.setEdgeLightingStrokeWidth(it) },
                                onSetEdgeLightingCornerRadius = { viewModel.setEdgeLightingCornerRadius(it) },
                                onSetEdgeLightingMusicReactive = { viewModel.setEdgeLightingMusicReactive(it) },
                                onToggleVisualizer = { viewModel.toggleVisualizer() },
                                onSelectVisualizerEffect = { viewModel.selectVisualizerEffect(it) },
                                onNavigateToEqualizer = { viewModel.selectTab(AppTab.SPATIAL_3D) },
                                onNavigateToSpatial = { viewModel.selectTab(AppTab.SPATIAL_3D) },
                                onToggleAutoRotate = { viewModel.setAutoRotateEnabled(it) },
                                onSetAutoRotateSpeed = { viewModel.setAutoRotateSpeed(it) },
                                onToggleEqualizer = { viewModel.setEqualizerEnabled(it) },
                                onSelectEqualizerPreset = { viewModel.setEqualizerPreset(it) },
                                onSetBassPunch = { viewModel.setEqualizerBassPunch(it) },
                                onSetTrebleSparkle = { viewModel.setEqualizerTrebleSparkle(it) },
                                onRescanLibrary = { viewModel.scanDeviceAudio(forceRescan = true) },
                                onResetAudioSettings = { viewModel.resetAudioSettings() },
                                onClearAllFavorites = { viewModel.clearAllFavorites() },
                                customVisualizerText = uiState.customVisualizerText,
                                onSaveCustomVisualizerText = { viewModel.updateCustomVisualizerText(it) },
                                onResetCustomVisualizerText = { viewModel.resetCustomVisualizerText() },
                                showVisualizerText = uiState.showVisualizerText,
                                onToggleShowVisualizerText = { viewModel.setShowVisualizerText(it) },
                                visualizerTextColorHex = uiState.visualizerTextColorHex,
                                onSelectVisualizerTextColor = { viewModel.setVisualizerTextColor(it) },
                                gaplessPlayback = uiState.gaplessPlayback,
                                onToggleGaplessPlayback = { viewModel.setGaplessPlayback(it) },
                                crossfadeSec = uiState.crossfadeSec,
                                onSetCrossfadeSec = { viewModel.setCrossfadeSec(it) },
                                autoplayHeadset = uiState.autoplayHeadset,
                                onToggleAutoplayHeadset = { viewModel.setAutoplayHeadset(it) },
                                notificationControls = uiState.notificationControls,
                                onToggleNotificationControls = { viewModel.setNotificationControls(it) },
                                useSystemMediaNotification = uiState.useSystemMediaNotification,
                                onToggleUseSystemMediaNotification = { viewModel.setUseSystemMediaNotification(it) },
                                keepScreenOn = uiState.keepScreenOn,
                                onToggleKeepScreenOn = { viewModel.setKeepScreenOn(it) },
                                shakeToSkip = uiState.shakeToSkip,
                                onToggleShakeToSkip = { viewModel.setShakeToSkip(it) },
                                playbackSpeed = uiState.playerState.playbackSpeed,
                                onSetPlaybackSpeed = { viewModel.setPlaybackSpeed(it) },
                                playbackPitch = uiState.playerState.playbackPitch,
                                onSetPlaybackPitch = { viewModel.setPlaybackPitch(it) },
                                onSetDvcEnabled = { viewModel.setDvcEnabled(it) },
                                onSetDvcHeadroomDb = { viewModel.setDvcHeadroomDb(it) },
                                onSet64BitAudioEngineEnabled = { viewModel.set64BitAudioEngineEnabled(it) },
                                onSetAaudioEngineEnabled = { viewModel.setAaudioEngineEnabled(it) },
                                onSetBypassMixer = { viewModel.setBypassMixer(it) },
                                onSetAaudioBufferMultiplier = { viewModel.setAaudioBufferMultiplier(it) },
                                onSetOboeExclusiveMode = { viewModel.setOboeExclusiveMode(it) },
                                onSetBitPerfectOutput = { viewModel.setBitPerfectOutput(it) },
                                albumArtStyle = uiState.albumArtStyle,
                                onSetAlbumArtStyle = { viewModel.setAlbumArtStyle(it) },
                                spinningVinyl = uiState.spinningVinyl,
                                onSetSpinningVinyl = { viewModel.setSpinningVinyl(it) },
                                volumeGaugeSettings = volumeGaugeSettings,
                                onUpdateVolumeGaugeSettings = { viewModel.setVolumeGaugeSettings(it) },
                                showTopBar = showTopBar,
                                onToggleTopBar = { viewModel.setShowTopBar(it) },
                                showBottomBar = showBottomBar,
                                onToggleBottomBar = { viewModel.setShowBottomBar(it) },
                                isSeekBarWavy = isSeekBarWavy,
                                onSetSeekBarWavy = { viewModel.setSeekBarWavy(it) },
                                greenHiveVisualizationEnabled = uiState.greenHiveVisualizationEnabled,
                                greenHiveVisualizationStyle = uiState.greenHiveVisualizationStyle,
                                onSetGreenHiveVisualizationEnabled = { viewModel.setGreenHiveVisualizationEnabled(it) },
                                onSetGreenHiveVisualizationStyle = { viewModel.setGreenHiveVisualizationStyle(it) },
                                appTextEditSettings = uiState.appTextEditSettings,
                                onUpdateAppTextEditSettings = { viewModel.updateAppTextEditSettings(it) },
                                onResetAppTextEditSettings = { viewModel.resetAppTextEditSettings() }
                            )
                        }
                    }
                }
            }

                // Edge Lighting visual overlay along all device borders (True outer screen perimeter)
                // Placed inside ModalNavigationDrawer content so drawer scrim sits above it and receives tap-to-dismiss gestures cleanly
                EdgeLightingOverlay(
                    settings = uiState.edgeLightingSettings,
                    isPlaying = uiState.playerState.isPlaying,
                    modifier = Modifier.fillMaxSize()
                )

                // Speedometer Volume Gauge Overlay (Left or Right Edge, Isolated from audio threads)
                RightEdgeSpeedometerVolumeGauge(
                    visible = isSpeedometerVisible,
                    volumeLevel = volumeLevel,
                    settings = volumeGaugeSettings,
                    onVolumeChange = { viewModel.onVolumeGaugeScrub(it) },
                    onTouchHold = { viewModel.holdSpeedometerVisible() },
                    onTouchRelease = { viewModel.releaseSpeedometerTouch() }
                )

                // Navigation Drawer Dimming Scrim
                // Strictly invisible and unrendered on app launch when isDrawerOpen is false
                AnimatedVisibility(
                    visible = isDrawerOpen || uiState.isDrawerOpen,
                    enter = fadeIn(animationSpec = tween(200)),
                    exit = fadeOut(animationSpec = tween(180))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.55f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                isDrawerOpen = false
                                viewModel.closeDrawer()
                            }
                    )
                }

                // Navigation Drawer Menu (Smooth horizontal slide from left edge)
                // Strictly invisible and unrendered on app launch when isDrawerOpen is false
                AnimatedVisibility(
                    visible = isDrawerOpen || uiState.isDrawerOpen,
                    enter = slideInHorizontally(
                        initialOffsetX = { -it },
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ),
                    exit = slideOutHorizontally(
                        targetOffsetX = { -it },
                        animationSpec = tween(240, easing = FastOutLinearInEasing)
                    )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(320.dp)
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        if (isNeonUi) {
                            NeonSideNavigationDrawerContent(
                                totalSongsCount = uiState.songs.size,
                                activeCategory = uiState.activeCategory,
                                onSelectCategory = { category ->
                                    isDrawerOpen = false
                                    viewModel.closeDrawer()
                                    viewModel.setActiveCategory(category)
                                    if (uiState.selectedTab != AppTab.ALL_SONGS) {
                                        viewModel.selectTab(AppTab.ALL_SONGS)
                                    }
                                },
                                onNavigateSettings = {
                                    isDrawerOpen = false
                                    viewModel.closeDrawer()
                                    viewModel.selectTab(AppTab.SETTINGS)
                                },
                                onCloseDrawer = {
                                    isDrawerOpen = false
                                    viewModel.closeDrawer()
                                },
                                onOpenListenTogether = {
                                    isDrawerOpen = false
                                    viewModel.closeDrawer()
                                    isListenTogetherOpen = true
                                }
                            )
                        } else if (isGreenHive) {
                            GreenHiveSideNavigationDrawerContent(
                                totalSongsCount = uiState.songs.size,
                                activeCategory = uiState.activeCategory,
                                onSelectCategory = { category ->
                                    isDrawerOpen = false
                                    viewModel.closeDrawer()
                                    viewModel.setActiveCategory(category)
                                    if (uiState.selectedTab != AppTab.ALL_SONGS) {
                                        viewModel.selectTab(AppTab.ALL_SONGS)
                                    }
                                },
                                onNavigateSettings = {
                                    isDrawerOpen = false
                                    viewModel.closeDrawer()
                                    viewModel.selectTab(AppTab.SETTINGS)
                                },
                                onCloseDrawer = {
                                    isDrawerOpen = false
                                    viewModel.closeDrawer()
                                },
                                onOpenListenTogether = {
                                    isDrawerOpen = false
                                    viewModel.closeDrawer()
                                    isListenTogetherOpen = true
                                }
                            )
                        } else {
                            SideNavigationDrawerContent(
                                totalSongsCount = uiState.songs.size,
                                activeCategory = uiState.activeCategory,
                                onSelectCategory = { category ->
                                    isDrawerOpen = false
                                    viewModel.closeDrawer()
                                    viewModel.setActiveCategory(category)
                                    if (uiState.selectedTab != AppTab.ALL_SONGS) {
                                        viewModel.selectTab(AppTab.ALL_SONGS)
                                    }
                                },
                                onNavigateSettings = {
                                    isDrawerOpen = false
                                    viewModel.closeDrawer()
                                    viewModel.selectTab(AppTab.SETTINGS)
                                },
                                onCloseDrawer = {
                                    isDrawerOpen = false
                                    viewModel.closeDrawer()
                                },
                                onOpenListenTogether = {
                                    isDrawerOpen = false
                                    viewModel.closeDrawer()
                                    isListenTogetherOpen = true
                                },
                                isCosmicOrbit = false
                            )
                        }
                    }
                }

                // Listen Together Dialog (rendered at top root layer so it opens on icon click)
                if (isListenTogetherOpen) {
                    ListenTogetherDialog(
                        currentSong = uiState.playerState.currentSong,
                        isPlaying = uiState.playerState.isPlaying,
                        onDismissRequest = { isListenTogetherOpen = false },
                        onNavigateToNowPlaying = {
                            isListenTogetherOpen = false
                            viewModel.selectTab(AppTab.NOW_PLAYING)
                        }
                    )
                }
            }
        }
    }
}

/**
 * Top App Bar featuring "Naasir Music"
 */
@Composable
fun NaasirTopBar(
    isPlaying: Boolean,
    autoRotateActive: Boolean,
    backgroundColor: Color,
    primaryColor: Color,
    isLightBackground: Boolean = false,
    isNowPlaying: Boolean = false,
    showSettingsGear: Boolean = false,
    showEqualizerIcon: Boolean = true,
    showListenTogetherIcon: Boolean = true,
    isListenTogetherActive: Boolean = false,
    onOpenListenTogether: () -> Unit = {},
    onOpenDrawer: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpen3dEffects: () -> Unit = {},
    onMinimize: () -> Unit = {}
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("naasir_top_bar"),
        color = backgroundColor
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Hamburger Menu Icon
            IconButton(
                onClick = onOpenDrawer,
                modifier = Modifier
                    .size(40.dp)
                    .testTag("top_bar_hamburger_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Menu,
                    contentDescription = "Open Drawer Menu",
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            // App Icon Logo
            NaasirMusicLogo(
                size = 36.dp,
                animatedWavePulse = true,
                glowIntensity = 0.5f,
                onClick = { /* Interactive click zoom bounce */ }
            )

            Spacer(modifier = Modifier.width(10.dp))

            Text(
                text = "Naasir Music",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                modifier = Modifier.weight(1f)
            )

            // Listen Together Icon (P2P music sharing) right next to Equalizer icon
            if (showListenTogetherIcon) {
                IconButton(
                    onClick = onOpenListenTogether,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("top_bar_listen_together_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_listen_together),
                            contentDescription = "Listen Together",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(21.dp)
                                .clip(CircleShape)
                                .then(
                                    if (isListenTogetherActive) {
                                        Modifier.border(1.dp, Color(0xFF10B981), CircleShape)
                                    } else Modifier
                                )
                        )
                        if (isListenTogetherActive) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .align(Alignment.TopEnd)
                                    .clip(CircleShape)
                                    .background(Color(0xFF10B981))
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(2.dp))
            }

            // Equalizer Icon: visible across screens so user can access 3D Effects from anywhere
            if (showEqualizerIcon) {
                IconButton(
                    onClick = onOpen3dEffects,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("top_bar_equalizer_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = "Open 3D Effects",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(2.dp))
            }

            // Settings Gear Icon: shown when bottom navigation is hidden (opposite corner of hamburger)
            if (showSettingsGear) {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("now_playing_corner_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Open Settings",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}
