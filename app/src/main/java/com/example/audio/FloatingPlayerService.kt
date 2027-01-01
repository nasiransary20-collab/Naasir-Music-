package com.example.audio

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import kotlin.math.roundToInt
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import android.graphics.PixelFormat
import com.example.ui.components.AnimationFramePacer
import com.example.ui.components.FloatingLiquidGlassPlayerCard
import com.example.ui.components.FloatingResizeBounds
import com.example.ui.components.FloatingSlatePlayerCard
import com.example.ui.components.FloatingTurntablePlayerCard
import com.example.ui.components.rememberCappedAnimationPhase
import com.example.ui.components.rememberIsLifecycleActive
import kotlinx.coroutines.isActive
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import com.example.ui.components.LocalAppTextEditSettings
import com.example.ui.components.LocalAppButtonStyleSettings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.model.AppButtonStyleSettings
import com.example.model.AppNaturalTheme
import com.example.model.AppTextEditSettings
import com.example.model.FloatingLayoutStyle
import com.example.model.FloatingUiPreset
import com.example.model.RepeatMode
import com.example.model.getPaletteForPreset
import com.example.model.resolveFloatingPlayerAppearance
import com.example.storage.SettingsPreferencesManager

/**
 * Custom lifecycle & saved-state owner for hosting Jetpack Compose inside WindowManager
 * outside of an Activity context.
 */
private class FloatingOverlayLifecycleOwner : LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateRegistryController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry

    init {
        savedStateRegistryController.performRestore(Bundle())
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    fun destroy() {
        try {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
            store.clear()
        } catch (t: Throwable) {
            Log.e("FloatingPlayerService", "Error destroying overlay lifecycle: ${t.message}")
        }
    }
}

/**
 * Interactive Floating Desktop Player Overlay Service.
 *
 * Implements an Android System Alert Window overlay that:
 * 1. Floats over the Android Home Screen/Desktop when minimized or when home is pressed.
 * 2. Displays spinning disc thumbnail, track title, and artist name.
 * 3. Has real-time interactive scrubbable seekbar (Neon Cyan).
 * 4. Provides full playback controls (Shuffle, Previous, Play/Pause, Next, Repeat).
 * 5. Supports smooth drag gestures across the screen.
 * 6. Includes dynamic rotating Rainbow Edge Lighting border.
 * 7. Tapping the disc thumbnail launches MainActivity into NowPlayingScreen.
 */
class FloatingPlayerService : Service() {

    private lateinit var windowManager: WindowManager
    private var composeView: ComposeView? = null
    private var lifecycleOwner: FloatingOverlayLifecycleOwner? = null
    private var windowLayoutParams: WindowManager.LayoutParams? = null
    private var isViewAttached = false

    private var screenWidthPx = 1080
    private var screenHeightPx = 1920

    private val rainbowEdgeEnabledState = mutableStateOf(true)
    private val rainbowBorderSizeState = mutableFloatStateOf(5.0f)
    private val rainbowAnimSpeedState = mutableFloatStateOf(2.5f)
    private val windowOpacityState = mutableFloatStateOf(0.95f)
    private val windowScaleState = mutableFloatStateOf(1.0f)
    private val styleSyncTickState = mutableIntStateOf(0)

    companion object {
        private const val TAG = "FloatingPlayerService"
        const val EXTRA_OPEN_NOW_PLAYING = "extra_open_now_playing"
        const val ACTION_START = "com.example.audio.ACTION_START_FLOATING_PLAYER"
        const val ACTION_STOP = "com.example.audio.ACTION_STOP_FLOATING_PLAYER"
        const val ACTION_START_PREVIEW = "com.example.audio.ACTION_START_PREVIEW"
        const val ACTION_STOP_PREVIEW = "com.example.audio.ACTION_STOP_PREVIEW"
        const val ACTION_UPDATE_RAINBOW = "com.example.audio.ACTION_UPDATE_RAINBOW"
        const val ACTION_UPDATE_OPACITY = "com.example.audio.ACTION_UPDATE_OPACITY"
        const val ACTION_UPDATE_SCALE = "com.example.audio.ACTION_UPDATE_SCALE"
        const val ACTION_REFRESH_STYLE = "com.example.audio.ACTION_REFRESH_FLOATING_STYLE"
        const val EXTRA_RAINBOW_ENABLED = "extra_rainbow_enabled"
        const val EXTRA_RAINBOW_BORDER_SIZE = "extra_rainbow_border_size"
        const val EXTRA_RAINBOW_ANIM_SPEED = "extra_rainbow_anim_speed"
        const val EXTRA_FLOATING_OPACITY = "extra_floating_opacity"
        const val EXTRA_FLOATING_SCALE = "extra_floating_scale"

        @Volatile
        var isRunning: Boolean = false
            private set

        @Volatile
        var isPreviewMode: Boolean = false
            private set

        @Volatile
        var isAppInForeground: Boolean = false
            private set

        fun setAppInForeground(inForeground: Boolean, context: Context? = null) {
            isAppInForeground = inForeground
            if (inForeground && !isPreviewMode && isRunning && context != null) {
                stop(context)
            }
        }

        fun start(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(context)) {
                return
            }
            try {
                val intent = Intent(context, FloatingPlayerService::class.java).apply {
                    action = ACTION_START
                }
                context.startService(intent)
            } catch (t: Throwable) {
                Log.e(TAG, "Failed starting FloatingPlayerService: ${t.message}")
            }
        }

        fun stop(context: Context) {
            if (!isRunning && !isPreviewMode) return
            try {
                isRunning = false
                isPreviewMode = false
                context.stopService(Intent(context, FloatingPlayerService::class.java))
            } catch (t: Throwable) {
                Log.e(TAG, "Failed stopping FloatingPlayerService: ${t.message}")
            }
        }

        fun startPreview(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(context)) {
                return
            }
            try {
                val intent = Intent(context, FloatingPlayerService::class.java).apply {
                    action = ACTION_START_PREVIEW
                }
                context.startService(intent)
            } catch (t: Throwable) {
                Log.e(TAG, "Failed starting FloatingPlayerService preview: ${t.message}")
            }
        }

        fun stopPreview(context: Context) {
            if (!isPreviewMode && !isRunning) return
            try {
                isPreviewMode = false
                context.stopService(Intent(context, FloatingPlayerService::class.java))
            } catch (_: Throwable) {}
        }

        fun updateRainbowEdge(context: Context, enabled: Boolean, borderSize: Float = 5.0f, animSpeed: Float = 2.5f) {
            if (!isRunning && !isPreviewMode) return
            try {
                val intent = Intent(context, FloatingPlayerService::class.java).apply {
                    action = ACTION_UPDATE_RAINBOW
                    putExtra(EXTRA_RAINBOW_ENABLED, enabled)
                    putExtra(EXTRA_RAINBOW_BORDER_SIZE, borderSize)
                    putExtra(EXTRA_RAINBOW_ANIM_SPEED, animSpeed)
                }
                context.startService(intent)
            } catch (_: Throwable) {}
        }

        fun updateOpacity(context: Context, opacity: Float) {
            if (!isRunning && !isPreviewMode) return
            try {
                val intent = Intent(context, FloatingPlayerService::class.java).apply {
                    action = ACTION_UPDATE_OPACITY
                    putExtra(EXTRA_FLOATING_OPACITY, opacity)
                }
                context.startService(intent)
            } catch (_: Throwable) {}
        }

        fun updateScale(context: Context, scale: Float) {
            if (!isRunning && !isPreviewMode) return
            try {
                val intent = Intent(context, FloatingPlayerService::class.java).apply {
                    action = ACTION_UPDATE_SCALE
                    putExtra(
                        EXTRA_FLOATING_SCALE,
                        scale.coerceIn(FloatingResizeBounds.MIN_SCALE, FloatingResizeBounds.MAX_SCALE)
                    )
                }
                context.startService(intent)
            } catch (_: Throwable) {}
        }

        fun refreshStyle(context: Context) {
            if (!isRunning && !isPreviewMode) return
            try {
                val intent = Intent(context, FloatingPlayerService::class.java).apply {
                    action = ACTION_REFRESH_STYLE
                }
                context.startService(intent)
            } catch (_: Throwable) {}
        }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val displayMetrics = resources.displayMetrics
        screenWidthPx = displayMetrics.widthPixels
        screenHeightPx = displayMetrics.heightPixels

        val prefs = SettingsPreferencesManager(applicationContext)
        rainbowEdgeEnabledState.value = prefs.loadFloatingRainbowEdgeEnabled()
        rainbowBorderSizeState.floatValue = prefs.loadFloatingBorderSize()
        rainbowAnimSpeedState.floatValue = prefs.loadFloatingAnimationSpeed()
        windowOpacityState.floatValue = prefs.loadFloatingWindowOpacity()
        windowScaleState.floatValue = prefs.loadFloatingWindowScale()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                isPreviewMode = false
                removeOverlayView()
                stopSelf()
            }
            ACTION_START_PREVIEW -> {
                isPreviewMode = true
                val prefs = SettingsPreferencesManager(applicationContext)
                rainbowEdgeEnabledState.value = prefs.loadFloatingRainbowEdgeEnabled()
                rainbowBorderSizeState.floatValue = prefs.loadFloatingBorderSize()
                rainbowAnimSpeedState.floatValue = prefs.loadFloatingAnimationSpeed()
                windowOpacityState.floatValue = prefs.loadFloatingWindowOpacity()
                windowScaleState.floatValue = prefs.loadFloatingWindowScale()
                showOverlayView()
            }
            ACTION_STOP_PREVIEW -> {
                isPreviewMode = false
                removeOverlayView()
                stopSelf()
            }
            ACTION_UPDATE_RAINBOW -> {
                val enabled = intent.getBooleanExtra(EXTRA_RAINBOW_ENABLED, true)
                val border = intent.getFloatExtra(EXTRA_RAINBOW_BORDER_SIZE, 5.0f).coerceIn(5.0f, 12.0f)
                val speed = intent.getFloatExtra(EXTRA_RAINBOW_ANIM_SPEED, 2.5f)
                rainbowEdgeEnabledState.value = enabled
                rainbowBorderSizeState.floatValue = border
                rainbowAnimSpeedState.floatValue = speed
                if (isPreviewMode && !isViewAttached) {
                    showOverlayView()
                }
            }
            ACTION_UPDATE_OPACITY -> {
                val opacity = intent.getFloatExtra(EXTRA_FLOATING_OPACITY, 0.95f)
                windowOpacityState.floatValue = opacity
                if (isPreviewMode && !isViewAttached) {
                    showOverlayView()
                }
            }
            ACTION_UPDATE_SCALE -> {
                val scale = intent.getFloatExtra(EXTRA_FLOATING_SCALE, 1.0f)
                    .coerceIn(FloatingResizeBounds.MIN_SCALE, FloatingResizeBounds.MAX_SCALE)
                windowScaleState.floatValue = scale
                val prefs = SettingsPreferencesManager(applicationContext)
                updateOverlayWindowSize(prefs.loadFloatingLayoutStyle(), scale)
                if (isPreviewMode && !isViewAttached) {
                    showOverlayView()
                }
            }
            ACTION_REFRESH_STYLE -> {
                // In-place live re-read of layout style, UI preset, App UI Design & Button Style without pausing playback
                val prefs = SettingsPreferencesManager(applicationContext)
                val savedScale = prefs.loadFloatingWindowScale()
                windowScaleState.floatValue = savedScale
                updateOverlayWindowSize(prefs.loadFloatingLayoutStyle(), savedScale)
                styleSyncTickState.intValue = styleSyncTickState.intValue + 1
            }
            ACTION_START, null -> {
                // If app is currently open in foreground and not in settings preview mode, do not float
                if (isAppInForeground && !isPreviewMode) {
                    removeOverlayView()
                    stopSelf()
                } else {
                    val prefs = SettingsPreferencesManager(applicationContext)
                    rainbowEdgeEnabledState.value = prefs.loadFloatingRainbowEdgeEnabled()
                    rainbowBorderSizeState.floatValue = prefs.loadFloatingBorderSize()
                    rainbowAnimSpeedState.floatValue = prefs.loadFloatingAnimationSpeed()
                    windowOpacityState.floatValue = prefs.loadFloatingWindowOpacity()
                    windowScaleState.floatValue = prefs.loadFloatingWindowScale()
                    showOverlayView()
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun showOverlayView() {
        if (isViewAttached) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }

        // Inside the app, ONLY allow overlay in FloatingPlayerSettingsScreen preview mode
        if (isAppInForeground && !isPreviewMode) {
            stopSelf()
            return
        }

        val player = AudioPlayerManager.instance
        if (!isPreviewMode && (player == null || (player.state.value.currentSong == null && !player.state.value.isPlaying))) {
            // Only show overlay when music is available or playing (unless in settings preview mode)
            stopSelf()
            return
        }

        try {
            val owner = FloatingOverlayLifecycleOwner()
            lifecycleOwner = owner

            val prefs = SettingsPreferencesManager(applicationContext)
            val (widthPx, heightPx) = computeOverlayWindowSize(prefs.loadFloatingLayoutStyle())

            val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }

            val params = WindowManager.LayoutParams(
                widthPx,
                heightPx,
                layoutType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = ((screenWidthPx - widthPx) / 2).coerceAtLeast(0)
                y = (screenHeightPx * 0.18f).toInt()
            }
            windowLayoutParams = params

            val view = ComposeView(this).apply {
                setViewTreeLifecycleOwner(owner)
                setViewTreeViewModelStoreOwner(owner)
                setViewTreeSavedStateRegistryOwner(owner)

                setContent {
                    val rainbowEdgeEnabled by rainbowEdgeEnabledState
                    val rainbowBorderSize by rainbowBorderSizeState
                    val rainbowAnimSpeed by rainbowAnimSpeedState
                    val windowOpacity by windowOpacityState
                    val styleSyncTick by styleSyncTickState

                    FloatingDesktopPlayerContent(
                        playerManager = AudioPlayerManager.instance,
                        rainbowEdgeEnabled = rainbowEdgeEnabled,
                        borderSizeDp = rainbowBorderSize,
                        animSpeedSec = rainbowAnimSpeed,
                        windowOpacity = windowOpacity,
                        externalStyleTick = styleSyncTick,
                        onDismiss = {
                            Handler(Looper.getMainLooper()).post {
                                removeOverlayView()
                                stopSelf()
                            }
                        },
                        onOpenApp = {
                            val launchIntent = Intent(applicationContext, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                                    Intent.FLAG_ACTIVITY_CLEAR_TOP
                                putExtra(EXTRA_OPEN_NOW_PLAYING, true)
                            }
                            startActivity(launchIntent)
                            removeOverlayView()
                            stopSelf()
                        },
                        onDragWindow = { dx, dy ->
                            handleWindowDrag(dx, dy)
                        },
                        onResizeWindow = { dx, dy, layoutStyle, persist ->
                            handleWindowResize(dx, dy, layoutStyle, persist)
                        }
                    )
                }
            }

            composeView = view
            windowManager.addView(view, params)
            isViewAttached = true
            isRunning = true
        } catch (t: Throwable) {
            Log.e(TAG, "Error attaching floating player window: ${t.message}", t)
            composeView = null
            lifecycleOwner?.destroy()
            lifecycleOwner = null
            isViewAttached = false
            isRunning = false
            stopSelf()
        }
    }

    private fun baseOverlayDimensionsDp(layoutStyle: FloatingLayoutStyle): Pair<Float, Float> {
        return when (layoutStyle) {
            FloatingLayoutStyle.TURNTABLE_VINYL -> 344f to 124f
            FloatingLayoutStyle.LIQUID_GLASS -> 352f to 234f
            FloatingLayoutStyle.SLATE_FLOATING -> 352f to 196f
        }
    }

    private fun computeOverlayWindowSize(
        layoutStyle: FloatingLayoutStyle,
        scale: Float = windowScaleState.floatValue
    ): Pair<Int, Int> {
        val density = resources.displayMetrics.density
        val (baseWidthDp, baseHeightDp) = baseOverlayDimensionsDp(layoutStyle)
        val maxSafeWidthPx = (screenWidthPx - (12f * density)).coerceAtLeast(240f * density)
        val maxSafeHeightPx = (screenHeightPx - (24f * density)).coerceAtLeast(96f * density)
        val maxScaleW = maxSafeWidthPx / (baseWidthDp * density)
        val maxScaleH = maxSafeHeightPx / (baseHeightDp * density)
        val maxAllowedScale = minOf(FloatingResizeBounds.MAX_SCALE, maxScaleW, maxScaleH)
            .coerceAtLeast(FloatingResizeBounds.MIN_SCALE)
        val clampedScale = scale.coerceIn(FloatingResizeBounds.MIN_SCALE, maxAllowedScale)

        val widthPx = (baseWidthDp * density * clampedScale).roundToInt()
        val heightPx = (baseHeightDp * density * clampedScale).roundToInt()
        return widthPx to heightPx
    }

    private fun updateOverlayWindowSize(
        layoutStyle: FloatingLayoutStyle,
        scale: Float = windowScaleState.floatValue
    ) {
        if (!isViewAttached) return
        val params = windowLayoutParams ?: return
        val view = composeView ?: return
        if (!view.isAttachedToWindow) return
        val (newWidth, newHeight) = computeOverlayWindowSize(layoutStyle, scale)
        if (params.width == newWidth && params.height == newHeight) return

        params.width = newWidth
        params.height = newHeight
        val maxX = (screenWidthPx - newWidth).coerceAtLeast(0)
        val maxY = (screenHeightPx - newHeight).coerceAtLeast(0)
        params.x = params.x.coerceIn(0, maxX)
        params.y = params.y.coerceIn(0, maxY)
        try {
            windowManager.updateViewLayout(view, params)
        } catch (_: Throwable) {}
    }

    private fun handleWindowDrag(dx: Float, dy: Float) {
        if (!isViewAttached) return
        val params = windowLayoutParams ?: return
        val view = composeView ?: return
        if (!view.isAttachedToWindow) return
        val newX = params.x + dx.toInt()
        val newY = params.y + dy.toInt()
        val maxX = (screenWidthPx - params.width).coerceAtLeast(0)
        val maxY = (screenHeightPx - params.height).coerceAtLeast(0)

        params.x = newX.coerceIn(0, maxX)
        params.y = newY.coerceIn(0, maxY)

        try {
            windowManager.updateViewLayout(view, params)
        } catch (_: Throwable) {}
    }

    private fun handleWindowResize(
        dx: Float,
        dy: Float,
        layoutStyle: FloatingLayoutStyle,
        persist: Boolean
    ) {
        val density = resources.displayMetrics.density
        val (baseWidthDp, baseHeightDp) = baseOverlayDimensionsDp(layoutStyle)
        val baseWPx = (baseWidthDp * density).coerceAtLeast(1f)
        val baseHPx = (baseHeightDp * density).coerceAtLeast(1f)
        val maxSafeWidthPx = (screenWidthPx - (12f * density)).coerceAtLeast(240f * density)
        val maxSafeHeightPx = (screenHeightPx - (24f * density)).coerceAtLeast(96f * density)
        val maxAllowedScale = minOf(
            FloatingResizeBounds.MAX_SCALE,
            maxSafeWidthPx / baseWPx,
            maxSafeHeightPx / baseHPx
        ).coerceAtLeast(FloatingResizeBounds.MIN_SCALE)

        if (dx != 0f || dy != 0f) {
            val deltaScale = ((dx / baseWPx) + (dy / baseHPx)) * 0.5f
            val nextScale = (windowScaleState.floatValue + deltaScale)
                .coerceIn(FloatingResizeBounds.MIN_SCALE, maxAllowedScale)
            windowScaleState.floatValue = nextScale
            updateOverlayWindowSize(layoutStyle, nextScale)
        }
        if (persist) {
            SettingsPreferencesManager(applicationContext)
                .saveFloatingWindowScale(windowScaleState.floatValue)
        }
    }

    private fun removeOverlayView() {
        if (!isViewAttached) return
        try {
            composeView?.let { windowManager.removeView(it) }
        } catch (t: Throwable) {
            Log.e(TAG, "Error removing floating player view: ${t.message}")
        } finally {
            composeView = null
            lifecycleOwner?.destroy()
            lifecycleOwner = null
            isViewAttached = false
            isRunning = false
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        removeOverlayView()
    }
}

private data class FloatingPrefsSnapshot(
    val seekBarWavy: Boolean = true,
    val textSettings: AppTextEditSettings = AppTextEditSettings(),
    val albumArtStyle: String = "Green Hive",
    val naturalTheme: AppNaturalTheme = AppNaturalTheme.WHITE,
    val syncWithAppUi: Boolean = true,
    val syncButtonStyle: Boolean = true,
    val selectedPreset: FloatingUiPreset = FloatingUiPreset.CYBER_FROST,
    val turntableClassic: Boolean = true,
    val layoutStyle: FloatingLayoutStyle = FloatingLayoutStyle.TURNTABLE_VINYL,
    val buttonStyle: AppButtonStyleSettings = AppButtonStyleSettings()
)

private fun readFloatingPrefsSnapshot(context: Context): FloatingPrefsSnapshot {
    return try {
        val mgr = SettingsPreferencesManager(context)
        FloatingPrefsSnapshot(
            seekBarWavy = mgr.loadSeekBarWavy(),
            textSettings = mgr.loadAppTextEditSettings(),
            albumArtStyle = mgr.loadAlbumArtStyle(),
            naturalTheme = mgr.loadTheme(),
            syncWithAppUi = mgr.loadFloatingSyncWithAppUi(),
            syncButtonStyle = mgr.loadFloatingSyncButtonStyle(),
            selectedPreset = mgr.loadFloatingUiPreset(),
            turntableClassic = mgr.loadFloatingTurntableClassic(),
            layoutStyle = mgr.loadFloatingLayoutStyle(),
            buttonStyle = mgr.loadAppButtonStyleSettings()
        )
    } catch (_: Throwable) {
        FloatingPrefsSnapshot()
    }
}

/**
 * High-fidelity Jetpack Compose UI for the Floating Desktop Player Card.
 * Supports automatic matching with App UI Design (Classic / Neo Light / Neon UI / Green Hive),
 * 10 dedicated Floating UI Presets, and live Button Style synchronization.
 */
@Composable
fun FloatingDesktopPlayerContent(
    playerManager: AudioPlayerManager?,
    rainbowEdgeEnabled: Boolean,
    borderSizeDp: Float = 5.0f,
    animSpeedSec: Float = 2.5f,
    windowOpacity: Float = 0.95f,
    externalStyleTick: Int = 0,
    onDismiss: () -> Unit = {},
    onOpenApp: () -> Unit = {},
    onDragWindow: (Float, Float) -> Unit = { _, _ -> },
    onResizeWindow: (Float, Float, FloatingLayoutStyle, Boolean) -> Unit = { _, _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val playerState = playerManager?.state?.collectAsState()?.value
    val progressState = playerManager?.progressState?.collectAsState()?.value
    val currentSong = playerState?.currentSong
    val isPlaying = playerState?.isPlaying ?: false
    val currentPosMs = progressState?.positionMs ?: playerState?.currentPositionMs ?: 0L
    val durationMs = (progressState?.durationMs?.takeIf { it > 0L } ?: playerState?.durationMs ?: 1L).coerceAtLeast(1L)

    val floatingContext = LocalContext.current
    var prefsSnapshot by remember(floatingContext) {
        mutableStateOf(readFloatingPrefsSnapshot(floatingContext))
    }

    androidx.compose.runtime.LaunchedEffect(externalStyleTick) {
        if (externalStyleTick > 0) {
            prefsSnapshot = readFloatingPrefsSnapshot(floatingContext)
        }
    }

    androidx.compose.runtime.DisposableEffect(floatingContext) {
        val mainHandler = Handler(Looper.getMainLooper())
        val prefs = floatingContext.getSharedPreferences("naasir_music_user_settings", Context.MODE_PRIVATE)
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            val relevant = key == null ||
                key == "key_seekbar_wavy" ||
                key == "key_album_art_style" ||
                key == "key_selected_theme" ||
                key == "key_theme_palette_id" ||
                key.startsWith("key_app_text_") ||
                key.startsWith("key_btn_") ||
                key.startsWith("key_floating_")
            if (relevant) {
                val updated = readFloatingPrefsSnapshot(floatingContext)
                if (Looper.myLooper() == Looper.getMainLooper()) {
                    prefsSnapshot = updated
                } else {
                    mainHandler.post { prefsSnapshot = updated }
                }
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    val appearance = remember(
        prefsSnapshot.syncWithAppUi,
        prefsSnapshot.selectedPreset,
        prefsSnapshot.albumArtStyle,
        prefsSnapshot.naturalTheme
    ) {
        val themePalette = getPaletteForPreset(prefsSnapshot.naturalTheme)
        resolveFloatingPlayerAppearance(
            syncWithAppUi = prefsSnapshot.syncWithAppUi,
            selectedPreset = prefsSnapshot.selectedPreset,
            albumArtStyle = prefsSnapshot.albumArtStyle,
            naturalTheme = prefsSnapshot.naturalTheme,
            themePalette = themePalette
        )
    }

    val effectiveButtonStyle = remember(prefsSnapshot.syncButtonStyle, prefsSnapshot.buttonStyle) {
        if (prefsSnapshot.syncButtonStyle) prefsSnapshot.buttonStyle else AppButtonStyleSettings(isEnabled = false)
    }

    val overlayColorScheme = remember(appearance) {
        if (appearance.isLightSurface) {
            lightColorScheme(
                primary = Color(appearance.accentPrimaryHex),
                secondary = Color(appearance.accentSecondaryHex),
                surface = Color(appearance.cardBgTopHex),
                background = Color(appearance.cardBgBottomHex),
                onPrimary = Color(appearance.playButtonContentHex),
                onSurface = Color(appearance.titleColorHex),
                onSurfaceVariant = Color(appearance.subtitleColorHex)
            )
        } else {
            darkColorScheme(
                primary = Color(appearance.accentPrimaryHex),
                secondary = Color(appearance.accentSecondaryHex),
                surface = Color(appearance.cardBgTopHex),
                background = Color(appearance.cardBgBottomHex),
                onPrimary = Color(appearance.playButtonContentHex),
                onSurface = Color(appearance.titleColorHex),
                onSurfaceVariant = Color(appearance.subtitleColorHex)
            )
        }
    }

    val currentDensity = androidx.compose.ui.platform.LocalDensity.current
    val appTextEditSettings = prefsSnapshot.textSettings
    val scaledFloatingDensity = remember(currentDensity, appTextEditSettings.isEnabled, appTextEditSettings.textSizeScale) {
        if (appTextEditSettings.isEnabled) {
            androidx.compose.ui.unit.Density(
                density = currentDensity.density,
                fontScale = (currentDensity.fontScale * appTextEditSettings.textSizeScale).coerceIn(0.85f, 1.25f)
            )
        } else {
            currentDensity
        }
    }

    MaterialTheme(colorScheme = overlayColorScheme) {
        CompositionLocalProvider(
            LocalAppTextEditSettings provides appTextEditSettings,
            LocalAppButtonStyleSettings provides effectiveButtonStyle,
            androidx.compose.ui.platform.LocalDensity provides scaledFloatingDensity
        ) {
            // Auto-suspend/dismiss overlay service when media becomes inactive outside preview mode
            androidx.compose.runtime.LaunchedEffect(currentSong?.id, isPlaying) {
                if (!FloatingPlayerService.isPreviewMode && currentSong == null && !isPlaying) {
                    onDismiss()
                }
            }

            val lifecycleActive = rememberIsLifecycleActive()
            val isMediaActive = isPlaying && lifecycleActive
            val isFloatingSeekBarWavy = prefsSnapshot.seekBarWavy

            // Disc spinning animation capped to 60 FPS & suspended completely when paused or backgrounded
            var discAngle by remember { mutableFloatStateOf(0f) }
            androidx.compose.runtime.LaunchedEffect(isMediaActive) {
                if (!isMediaActive) return@LaunchedEffect
                var lastClockNs = 0L
                var lastEmitNs = 0L
                val degPerNano = 360f / 3_800_000_000f
                while (coroutineContext.isActive) {
                    androidx.compose.runtime.withFrameNanos { frameNanos ->
                        if (lastClockNs == 0L) {
                            lastClockNs = frameNanos
                            lastEmitNs = frameNanos
                            return@withFrameNanos
                        }
                        if (frameNanos - lastEmitNs >= AnimationFramePacer.MIN_FRAME_INTERVAL_NANOS) {
                            val dtNs = (frameNanos - lastClockNs).coerceIn(0L, 100_000_000L)
                            lastClockNs = frameNanos
                            lastEmitNs = frameNanos
                            discAngle = (discAngle + dtNs * degPerNano) % 360f
                        }
                    }
                }
            }

            // Dynamic rotating Rainbow Edge Lighting: ONLY active when enabled AND (playing or preview) AND visible
            val durationMsAnim = (animSpeedSec * 1000f).roundToInt().coerceIn(300, 10000)
            val shouldAnimateRainbow = rainbowEdgeEnabled && (isPlaying || FloatingPlayerService.isPreviewMode) && lifecycleActive
            val rainbowAngle by rememberCappedAnimationPhase(
                isActive = shouldAnimateRainbow,
                cycleDurationMs = durationMsAnim,
                targetValue = 360f,
                targetFps = AnimationFramePacer.TARGET_MAX_FPS
            )

            // Wavy groove phase for optional wavy progress track
            var floatWavePhase by remember { mutableFloatStateOf(0f) }
            val floatWaveScale by animateFloatAsState(
                targetValue = if (isFloatingSeekBarWavy && isPlaying) 1.0f else 0f,
                animationSpec = tween(durationMillis = 320),
                label = "floating_wavy_amplitude"
            )
            val needsWaveMotion = (isFloatingSeekBarWavy || prefsSnapshot.layoutStyle == FloatingLayoutStyle.SLATE_FLOATING) &&
                isPlaying &&
                lifecycleActive
            androidx.compose.runtime.LaunchedEffect(needsWaveMotion) {
                if (!needsWaveMotion) return@LaunchedEffect
                var lastNanos = 0L
                var lastEmitNanos = 0L
                val twoPi = (2.0 * kotlin.math.PI).toFloat()
                val slowSpeed = 2.1f
                while (coroutineContext.isActive) {
                    androidx.compose.runtime.withFrameNanos { frameNanos ->
                        if (lastNanos == 0L) {
                            lastNanos = frameNanos
                            lastEmitNanos = frameNanos
                            return@withFrameNanos
                        }
                        if (frameNanos - lastEmitNanos >= AnimationFramePacer.MIN_FRAME_INTERVAL_NANOS) {
                            val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.08f)
                            lastNanos = frameNanos
                            lastEmitNanos = frameNanos
                            floatWavePhase = (floatWavePhase + slowSpeed * dt) % twoPi
                        }
                    }
                }
            }

            // Live device media volume tracking for the curved right-end volume arc slider
            val audioManager = remember(floatingContext) {
                floatingContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            }
            var volumeFraction by remember(audioManager) {
                mutableFloatStateOf(
                    try {
                        val max = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15
                        val cur = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: (max / 2)
                        (cur.toFloat() / max.toFloat()).coerceIn(0f, 1f)
                    } catch (_: Throwable) {
                        0.45f
                    }
                )
            }
            androidx.compose.runtime.DisposableEffect(floatingContext, audioManager) {
                val receiver = object : BroadcastReceiver() {
                    override fun onReceive(context: Context?, intent: Intent?) {
                        try {
                            val max = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: return
                            val cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                            volumeFraction = (cur.toFloat() / max.toFloat()).coerceIn(0f, 1f)
                        } catch (_: Throwable) {}
                    }
                }
                try {
                    val filter = IntentFilter("android.media.VOLUME_CHANGED_ACTION")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        floatingContext.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
                    } else {
                        @Suppress("DEPRECATION")
                        floatingContext.registerReceiver(receiver, filter)
                    }
                } catch (_: Throwable) {}
                onDispose {
                    try {
                        floatingContext.unregisterReceiver(receiver)
                    } catch (_: Throwable) {}
                }
            }

            val playlistSnapshot = remember(playerManager, currentSong?.id) {
                playerManager?.getPlaylist().orEmpty()
            }
            val shuffleEnabled = playerState?.shuffleEnabled ?: false
            val repeatMode = playerState?.repeatMode ?: RepeatMode.OFF
            val isFavorite = currentSong?.id?.let { songId ->
                playerState?.favoriteIds?.contains(songId) == true
            } ?: false

            when (prefsSnapshot.layoutStyle) {
                FloatingLayoutStyle.LIQUID_GLASS -> {
                    FloatingLiquidGlassPlayerCard(
                        currentSong = currentSong,
                        playlist = playlistSnapshot,
                        isPlaying = isPlaying,
                        isPreviewMode = FloatingPlayerService.isPreviewMode,
                        currentPosMs = currentPosMs,
                        durationMs = durationMs,
                        shuffleEnabled = shuffleEnabled,
                        repeatMode = repeatMode,
                        isFavorite = isFavorite,
                        appearance = appearance,
                        buttonStyle = effectiveButtonStyle,
                        rainbowEdgeEnabled = rainbowEdgeEnabled,
                        rainbowAngle = rainbowAngle,
                        borderSizeDp = borderSizeDp,
                        windowOpacity = windowOpacity,
                        seekBarWavy = isFloatingSeekBarWavy,
                        wavePhase = floatWavePhase,
                        waveScale = floatWaveScale,
                        onTogglePlayPause = { playerManager?.togglePlayPause() },
                        onPrevious = { playerManager?.skipToPrevious() },
                        onNext = { playerManager?.skipToNext() },
                        onStartFastForward = { playerManager?.startFastForward() },
                        onStopFastForward = { playerManager?.stopFastForward() },
                        onStartRewind = { playerManager?.startRewind() },
                        onStopRewind = { playerManager?.stopRewind() },
                        onSeekTo = { targetMs -> playerManager?.seekTo(targetMs) },
                        onSelectQueueSong = { song ->
                            playerManager?.playSongFromQueue(song, playlistSnapshot.ifEmpty { listOf(song) }, autoPlay = true)
                        },
                        onToggleShuffle = { playerManager?.toggleShuffle() },
                        onCycleRepeat = { playerManager?.cycleRepeatMode() },
                        onToggleFavorite = {
                            val targetId = currentSong?.id
                            if (targetId != null) {
                                playerManager?.toggleFavorite(targetId)
                            }
                        },
                        onOpenApp = onOpenApp,
                        onDismiss = onDismiss,
                        onDragWindow = onDragWindow,
                        onResizeDelta = { dx, dy ->
                            onResizeWindow(dx, dy, FloatingLayoutStyle.LIQUID_GLASS, false)
                        },
                        onResizeEnd = {
                            onResizeWindow(0f, 0f, FloatingLayoutStyle.LIQUID_GLASS, true)
                        },
                        modifier = modifier
                    )
                }
                FloatingLayoutStyle.TURNTABLE_VINYL -> {
                    FloatingTurntablePlayerCard(
                        currentSong = currentSong,
                        playlist = playlistSnapshot,
                        isPlaying = isPlaying,
                        isPreviewMode = FloatingPlayerService.isPreviewMode,
                        discAngle = discAngle,
                        currentPosMs = currentPosMs,
                        durationMs = durationMs,
                        volumeFraction = volumeFraction,
                        appearance = appearance,
                        buttonStyle = effectiveButtonStyle,
                        useClassicBlushPearl = prefsSnapshot.turntableClassic,
                        rainbowEdgeEnabled = rainbowEdgeEnabled,
                        rainbowAngle = rainbowAngle,
                        borderSizeDp = borderSizeDp,
                        windowOpacity = windowOpacity,
                        seekBarWavy = isFloatingSeekBarWavy,
                        wavePhase = floatWavePhase,
                        waveScale = floatWaveScale,
                        onTogglePlayPause = { playerManager?.togglePlayPause() },
                        onPrevious = { playerManager?.skipToPrevious() },
                        onNext = { playerManager?.skipToNext() },
                        onStartFastForward = { playerManager?.startFastForward() },
                        onStopFastForward = { playerManager?.stopFastForward() },
                        onStartRewind = { playerManager?.startRewind() },
                        onStopRewind = { playerManager?.stopRewind() },
                        onSeekTo = { targetMs -> playerManager?.seekTo(targetMs) },
                        onSelectQueueSong = { song ->
                            playerManager?.playSongFromQueue(song, playlistSnapshot.ifEmpty { listOf(song) }, autoPlay = true)
                        },
                        onVolumeChange = { newFrac ->
                            val clamped = newFrac.coerceIn(0f, 1f)
                            volumeFraction = clamped
                            try {
                                val max = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15
                                val target = (clamped * max).roundToInt().coerceIn(0, max)
                                audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
                            } catch (_: Throwable) {}
                        },
                        onOpenApp = onOpenApp,
                        onDismiss = onDismiss,
                        onDragWindow = onDragWindow,
                        onResizeDelta = { dx, dy ->
                            onResizeWindow(dx, dy, FloatingLayoutStyle.TURNTABLE_VINYL, false)
                        },
                        onResizeEnd = {
                            onResizeWindow(0f, 0f, FloatingLayoutStyle.TURNTABLE_VINYL, true)
                        },
                        modifier = modifier
                    )
                }
                FloatingLayoutStyle.SLATE_FLOATING -> {
                    fun stepMusicVolume(direction: Int) {
                        try {
                            val max = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15
                            val cur = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC)
                                ?: (volumeFraction * max).roundToInt()
                            val step = (max / 15f).roundToInt().coerceAtLeast(1)
                            val target = (cur + direction * step).coerceIn(0, max)
                            audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
                            volumeFraction = (target.toFloat() / max.toFloat()).coerceIn(0f, 1f)
                        } catch (_: Throwable) {}
                    }
                    FloatingSlatePlayerCard(
                        currentSong = currentSong,
                        isPlaying = isPlaying,
                        isPreviewMode = FloatingPlayerService.isPreviewMode,
                        currentPosMs = currentPosMs,
                        durationMs = durationMs,
                        volumeFraction = volumeFraction,
                        buttonStyle = effectiveButtonStyle,
                        rainbowEdgeEnabled = rainbowEdgeEnabled,
                        rainbowAngle = rainbowAngle,
                        borderSizeDp = borderSizeDp,
                        windowOpacity = windowOpacity,
                        seekBarWavy = isFloatingSeekBarWavy,
                        wavePhase = floatWavePhase,
                        waveScale = floatWaveScale,
                        onTogglePlayPause = { playerManager?.togglePlayPause() },
                        onPrevious = { playerManager?.skipToPrevious() },
                        onNext = { playerManager?.skipToNext() },
                        onStartFastForward = { playerManager?.startFastForward() },
                        onStopFastForward = { playerManager?.stopFastForward() },
                        onStartRewind = { playerManager?.startRewind() },
                        onStopRewind = { playerManager?.stopRewind() },
                        onSeekTo = { targetMs -> playerManager?.seekTo(targetMs) },
                        onVolumeDown = { stepMusicVolume(-1) },
                        onVolumeUp = { stepMusicVolume(+1) },
                        onOpenApp = onOpenApp,
                        onDismiss = onDismiss,
                        onDragWindow = onDragWindow,
                        onResizeDelta = { dx, dy ->
                            onResizeWindow(dx, dy, FloatingLayoutStyle.SLATE_FLOATING, false)
                        },
                        onResizeEnd = {
                            onResizeWindow(0f, 0f, FloatingLayoutStyle.SLATE_FLOATING, true)
                        },
                        modifier = modifier
                    )
                }
            }
        }
    }
}
