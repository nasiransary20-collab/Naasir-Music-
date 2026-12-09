package com.example.audio

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Matrix
import android.graphics.PixelFormat
import android.graphics.SweepGradient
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
import androidx.compose.animation.core.tween
import com.example.ui.components.AnimationFramePacer
import com.example.ui.components.rememberCappedAnimationPhase
import com.example.ui.components.rememberIsLifecycleActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import com.example.ui.components.LocalAppTextEditSettings
import com.example.ui.components.LocalAppButtonStyleSettings
import com.example.ui.components.Text
import com.example.ui.components.resolveOrbShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.util.AppImageLoader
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
import com.example.R
import com.example.model.AppButtonStyleSettings
import com.example.model.AppNaturalTheme
import com.example.model.AppTextEditSettings
import com.example.model.ButtonSurfaceStyle
import com.example.model.FloatingPlayerAppearance
import com.example.model.FloatingUiPreset
import com.example.model.RepeatMode as AppRepeatMode
import com.example.model.getPaletteForPreset
import com.example.model.resolveFloatingPlayerAppearance
import com.example.storage.SettingsPreferencesManager
import com.example.ui.components.AutoScrollText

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
        const val ACTION_REFRESH_STYLE = "com.example.audio.ACTION_REFRESH_FLOATING_STYLE"
        const val EXTRA_RAINBOW_ENABLED = "extra_rainbow_enabled"
        const val EXTRA_RAINBOW_BORDER_SIZE = "extra_rainbow_border_size"
        const val EXTRA_RAINBOW_ANIM_SPEED = "extra_rainbow_anim_speed"
        const val EXTRA_FLOATING_OPACITY = "extra_floating_opacity"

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
            ACTION_REFRESH_STYLE -> {
                // In-place live re-read of UI preset, App UI Design & Button Style without tearing down overlay or pausing playback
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

            val density = resources.displayMetrics.density
            val widthPx = (320 * density).toInt()
            val heightPx = (140 * density).toInt()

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
    val albumArtStyle: String = "Classic Cover",
    val naturalTheme: AppNaturalTheme = AppNaturalTheme.WHITE,
    val syncWithAppUi: Boolean = true,
    val syncButtonStyle: Boolean = true,
    val selectedPreset: FloatingUiPreset = FloatingUiPreset.CYBER_FROST,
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
    modifier: Modifier = Modifier
) {
    val playerState = playerManager?.state?.collectAsState()?.value
    val progressState = playerManager?.progressState?.collectAsState()?.value
    val currentSong = playerState?.currentSong
    val isPlaying = playerState?.isPlaying ?: false
    val currentPosMs = progressState?.positionMs ?: playerState?.currentPositionMs ?: 0L
    val durationMs = (progressState?.durationMs?.takeIf { it > 0L } ?: playerState?.durationMs ?: 1L).coerceAtLeast(1L)
    val shuffleEnabled = playerState?.shuffleEnabled ?: false
    val repeatMode = playerState?.repeatMode ?: AppRepeatMode.OFF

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

    val accentPrimary = Color(appearance.accentPrimaryHex)
    val accentSecondary = Color(appearance.accentSecondaryHex)
    val cardBgTop = Color(appearance.cardBgTopHex)
    val cardBgBottom = Color(appearance.cardBgBottomHex)
    val titleColor = Color(appearance.titleColorHex)
    val subtitleColor = Color(appearance.subtitleColorHex)
    val controlTint = Color(appearance.controlTintHex)
    val mutedControlTint = Color(appearance.mutedControlTintHex)
    val cornerRadiusDp = appearance.cornerRadiusDp.coerceIn(10f, 26f)
    val cardShape = remember(cornerRadiusDp) { RoundedCornerShape(cornerRadiusDp.dp) }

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
                fontScale = (currentDensity.fontScale * appTextEditSettings.textSizeScale).coerceIn(0.65f, 2.0f)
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

            val rainbowIntColors = remember {
                intArrayOf(
                    0xFFFF0055.toInt(),
                    0xFFFF7700.toInt(),
                    0xFFFFEE00.toInt(),
                    0xFF00FF66.toInt(),
                    0xFF00E5FF.toInt(),
                    0xFF0066FF.toInt(),
                    0xFF9900FF.toInt(),
                    0xFFFF0055.toInt()
                )
            }
            val rainbowPositions = remember { floatArrayOf(0f, 0.14f, 0.28f, 0.42f, 0.57f, 0.71f, 0.85f, 1f) }
            val rainbowMatrix = remember { Matrix() }
            var cachedCardSize by remember { mutableStateOf(androidx.compose.ui.geometry.Size.Zero) }
            var cachedRainbowShader by remember { mutableStateOf<SweepGradient?>(null) }
            var cachedRainbowBrush by remember { mutableStateOf<ShaderBrush?>(null) }

            val safeOpacity = windowOpacity.coerceIn(0.20f, 1.0f)
            val surfaceAlpha = if (appearance.isLightSurface) 0.92f else 0.84f

            // Outer Card Container with drag detection and configurable window opacity
            Box(
                modifier = modifier
                    .alpha(safeOpacity)
                    .clip(cardShape)
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            if (!change.isConsumed) {
                                change.consume()
                                onDragWindow(dragAmount.x, dragAmount.y)
                            }
                        }
                    }
                    .testTag("floating_desktop_player_overlay")
            ) {
                // 1. Theme-Matched Frosted / Gradient Card Surface
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    cardBgTop.copy(alpha = surfaceAlpha),
                                    cardBgBottom.copy(alpha = surfaceAlpha)
                                )
                            )
                        )
                )

                // 2. Rainbow Edge Lighting Border (or theme-matched accent rim when disabled)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (size.width <= 2f || size.height <= 2f) return@Canvas
                    val radiusPx = cornerRadiusDp.dp.toPx().coerceAtLeast(0f)
                    if (rainbowEdgeEnabled) {
                        try {
                            if (cachedRainbowShader == null || cachedCardSize != size) {
                                val shader = SweepGradient(center.x, center.y, rainbowIntColors, rainbowPositions)
                                cachedRainbowShader = shader
                                cachedRainbowBrush = ShaderBrush(shader)
                                cachedCardSize = size
                            }
                            val sweepShader = cachedRainbowShader
                            val brush = cachedRainbowBrush
                            if (sweepShader != null && brush != null) {
                                rainbowMatrix.setRotate(rainbowAngle, center.x, center.y)
                                sweepShader.setLocalMatrix(rainbowMatrix)
                                drawRoundRect(
                                    brush = brush,
                                    size = size,
                                    cornerRadius = CornerRadius(radiusPx, radiusPx),
                                    style = Stroke(width = borderSizeDp.coerceIn(1f, 12f).dp.toPx())
                                )
                            }
                        } catch (_: Throwable) {}
                    } else {
                        drawRoundRect(
                            color = Color(appearance.borderColorHex).copy(alpha = appearance.borderAlpha.coerceIn(0.1f, 1f)),
                            size = size,
                            cornerRadius = CornerRadius(radiusPx, radiusPx),
                            style = Stroke(width = 1.4.dp.toPx())
                        )
                    }
                }

                // 3. Inner Content Layout
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // TOP ROW: Mini Disc Thumbnail (44.dp), Track Title & Artist, Fav & Close Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Mini Spinning Disc (44.dp, Click opens full-screen app)
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Color(appearance.discBgHex))
                                    .border(1.5.dp, Color(appearance.discRingHex), CircleShape)
                                    .rotate(discAngle)
                                    .clickable { onOpenApp() }
                                    .testTag("floating_player_disc_thumb"),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    if (size.minDimension <= 2f) return@Canvas
                                    val r = size.minDimension / 2f
                                    for (i in 1..4) {
                                        drawCircle(
                                            color = Color(appearance.discGrooveHex).copy(alpha = 0.72f),
                                            radius = r * (0.35f + i * 0.14f),
                                            center = center,
                                            style = Stroke(width = 1.dp.toPx())
                                        )
                                    }
                                }
                                var floatingArtFailed by remember(currentSong?.id, currentSong?.albumArtUri) { mutableStateOf(false) }
                                var floatingArtSucceeded by remember(currentSong?.id, currentSong?.albumArtUri) { mutableStateOf(false) }
                                val hasFloatingArt = currentSong?.albumArtUri != null && !floatingArtFailed
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(Color.Transparent)
                                        .then(
                                            if (floatingArtSucceeded) Modifier.border(1.dp, accentPrimary, CircleShape)
                                            else Modifier
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (!floatingArtSucceeded) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_music_note_fallback),
                                            contentDescription = null,
                                            tint = accentPrimary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    if (hasFloatingArt) {
                                        val floatingContext = LocalContext.current
                                        val floatingImageLoader = remember(floatingContext) { AppImageLoader.get(floatingContext) }
                                        val floatingArtUri = currentSong?.albumArtUri
                                        val floatingRequest = remember(floatingContext, currentSong?.id, floatingArtUri) {
                                            ImageRequest.Builder(floatingContext)
                                                .data(floatingArtUri)
                                                .size(96, 96)
                                                .crossfade(false)
                                                .build()
                                        }
                                        AsyncImage(
                                            model = floatingRequest,
                                            imageLoader = floatingImageLoader,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                                            onSuccess = { result ->
                                                val drawable = result.result.drawable
                                                if (drawable.intrinsicWidth > 4 && drawable.intrinsicHeight > 4) {
                                                    floatingArtSucceeded = true
                                                } else {
                                                    floatingArtFailed = true
                                                }
                                            },
                                            onError = {
                                                floatingArtSucceeded = false
                                                floatingArtFailed = true
                                            }
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            // Title & Artist column with AutoScrollText
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onOpenApp() }
                            ) {
                                AutoScrollText(
                                    text = currentSong?.title ?: "Demo High-Fidelity Audio",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = titleColor,
                                    enabled = isPlaying || FloatingPlayerService.isPreviewMode,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = currentSong?.artist ?: "Naasir Music • ${appearance.title}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = subtitleColor,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            // Favorite / Heart Button (Synced with Button Style when enabled)
                            val isFavorite = currentSong?.let { playerState?.favoriteIds?.contains(it.id) } == true
                            FloatingStyledControlButton(
                                sizeDp = 28.dp,
                                isPrimary = false,
                                isActive = isFavorite,
                                appearance = appearance,
                                buttonStyle = effectiveButtonStyle,
                                activeColorOverride = Color(0xFFEF4444),
                                testTag = "floating_player_btn_favorite",
                                onClick = {
                                    currentSong?.let { song ->
                                        playerManager?.toggleFavorite(song.id)
                                    }
                                }
                            ) { contentColor ->
                                Icon(
                                    imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = if (isFavorite) "Favorited" else "Favorite",
                                    tint = if (isFavorite) Color(0xFFEF4444) else contentColor,
                                    modifier = Modifier.size(15.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            // Close / Dismiss overlay button (does NOT stop music)
                            FloatingStyledControlButton(
                                sizeDp = 28.dp,
                                isPrimary = false,
                                isActive = false,
                                appearance = appearance,
                                buttonStyle = effectiveButtonStyle,
                                testTag = "floating_player_btn_dismiss",
                                onClick = onDismiss
                            ) { contentColor ->
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Dismiss Floating Player",
                                    tint = contentColor,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }

                        // MIDDLE ROW: Interactive Theme-Matched Wavy Seekbar & Timestamps
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 1.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formatFloatingTime(currentPosMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = accentPrimary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Medium
                            )

                            Spacer(modifier = Modifier.width(6.dp))

                            var isScrubbing by remember { mutableStateOf(false) }
                            var scrubFraction by remember { mutableFloatStateOf(0f) }

                            val activeFraction = if (isScrubbing) {
                                scrubFraction
                            } else {
                                (currentPosMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                            }

                            var floatWavePhase by remember { mutableFloatStateOf(0f) }
                            val floatWaveScale by androidx.compose.animation.core.animateFloatAsState(
                                targetValue = if (isFloatingSeekBarWavy && isPlaying) 1.0f else 0f,
                                animationSpec = tween(durationMillis = 320),
                                label = "floating_wavy_amplitude"
                            )
                            androidx.compose.runtime.LaunchedEffect(isFloatingSeekBarWavy, isPlaying, lifecycleActive) {
                                if (!isFloatingSeekBarWavy || !isPlaying || !lifecycleActive) return@LaunchedEffect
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
                            val floatWavePath = remember { androidx.compose.ui.graphics.Path() }

                            Canvas(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(22.dp)
                                    .pointerInput(durationMs) {
                                        detectTapGestures { offset ->
                                            if (size.width <= 0) return@detectTapGestures
                                            val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                            val targetMs = (frac * durationMs).toLong()
                                            playerManager?.seekTo(targetMs)
                                        }
                                    }
                                    .pointerInput(durationMs) {
                                        detectDragGestures(
                                            onDragStart = { offset ->
                                                if (size.width <= 0) return@detectDragGestures
                                                isScrubbing = true
                                                scrubFraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                            },
                                            onDrag = { change, _ ->
                                                if (size.width <= 0) return@detectDragGestures
                                                change.consume()
                                                scrubFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                                val targetMs = (scrubFraction * durationMs).toLong()
                                                playerManager?.seekTo(targetMs)
                                            },
                                            onDragEnd = {
                                                val targetMs = (scrubFraction * durationMs).toLong()
                                                playerManager?.seekTo(targetMs)
                                                isScrubbing = false
                                            },
                                            onDragCancel = {
                                                isScrubbing = false
                                            }
                                        )
                                    }
                                    .testTag("floating_player_seekbar")
                            ) {
                                val trackHeight = 3.2.dp.toPx()
                                val yCenter = size.height / 2f
                                val barWidth = size.width
                                if (barWidth <= 2f || size.height <= 2f) return@Canvas
                                val activeWidth = (barWidth * activeFraction).coerceIn(0f, barWidth)
                                val amp = 3.2.dp.toPx() * floatWaveScale

                                if (activeWidth < barWidth - 0.5f) {
                                    drawLine(
                                        color = Color(appearance.unplayedTrackHex).copy(alpha = appearance.unplayedTrackAlpha),
                                        start = Offset(activeWidth, yCenter),
                                        end = Offset(barWidth, yCenter),
                                        strokeWidth = trackHeight * 0.85f,
                                        cap = StrokeCap.Round
                                    )
                                }

                                if (activeWidth > 1f) {
                                    if (amp > 0.25f && activeWidth > 5f) {
                                        val wl = 18.dp.toPx()
                                        val fadePx = minOf(6.dp.toPx(), activeWidth * 0.28f)
                                        val twoPi = (2.0 * kotlin.math.PI).toFloat()
                                        floatWavePath.reset()
                                        var x = 0f
                                        var first = true
                                        while (true) {
                                            val cx = x.coerceAtMost(activeWidth)
                                            val sEnv = if (cx < fadePx && fadePx > 0f) kotlin.math.sin((cx / fadePx) * (kotlin.math.PI / 2.0)).toFloat() else 1f
                                            val eEnv = if (activeWidth - cx < fadePx && fadePx > 0f) kotlin.math.sin(((activeWidth - cx) / fadePx) * (kotlin.math.PI / 2.0)).toFloat() else 1f
                                            val y = yCenter + amp * minOf(sEnv, eEnv) * kotlin.math.sin((cx / wl) * twoPi - floatWavePhase)
                                            if (first) {
                                                floatWavePath.moveTo(cx, y)
                                                first = false
                                            } else {
                                                floatWavePath.lineTo(cx, y)
                                            }
                                            if (cx >= activeWidth) break
                                            x += 1.5.dp.toPx()
                                        }
                                        drawPath(
                                            path = floatWavePath,
                                            brush = Brush.horizontalGradient(listOf(accentSecondary, accentPrimary)),
                                            style = Stroke(
                                                width = trackHeight,
                                                cap = StrokeCap.Round,
                                                join = androidx.compose.ui.graphics.StrokeJoin.Round
                                            )
                                        )
                                    } else {
                                        drawLine(
                                            brush = Brush.horizontalGradient(listOf(accentSecondary, accentPrimary)),
                                            start = Offset(0f, yCenter),
                                            end = Offset(activeWidth, yCenter),
                                            strokeWidth = trackHeight,
                                            cap = StrokeCap.Round
                                        )
                                    }
                                }

                                val pillW = 3.5.dp.toPx()
                                val pillH = 12.dp.toPx()
                                val tx = activeWidth.coerceIn(pillW / 2f, (barWidth - pillW / 2f).coerceAtLeast(pillW / 2f))
                                drawRoundRect(
                                    color = accentPrimary.copy(alpha = 0.35f),
                                    topLeft = Offset(tx - pillW / 2f - 2.dp.toPx(), yCenter - pillH / 2f - 2.dp.toPx()),
                                    size = androidx.compose.ui.geometry.Size(pillW + 4.dp.toPx(), pillH + 4.dp.toPx()),
                                    cornerRadius = CornerRadius(pillW, pillW)
                                )
                                drawRoundRect(
                                    color = accentPrimary,
                                    topLeft = Offset(tx - pillW / 2f, yCenter - pillH / 2f),
                                    size = androidx.compose.ui.geometry.Size(pillW, pillH),
                                    cornerRadius = CornerRadius(pillW / 2f, pillW / 2f)
                                )
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            Text(
                                text = formatFloatingTime(durationMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = subtitleColor,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        // BOTTOM ROW: Playback Controls (Synced with Theme & Global Button Style)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Shuffle
                            FloatingStyledControlButton(
                                sizeDp = 32.dp,
                                isPrimary = false,
                                isActive = shuffleEnabled,
                                appearance = appearance,
                                buttonStyle = effectiveButtonStyle,
                                testTag = "floating_btn_shuffle",
                                onClick = { playerManager?.toggleShuffle() }
                            ) { contentColor ->
                                Icon(
                                    imageVector = Icons.Default.Shuffle,
                                    contentDescription = "Toggle Shuffle",
                                    tint = if (shuffleEnabled) accentPrimary else contentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            // Previous Track
                            FloatingStyledControlButton(
                                sizeDp = 32.dp,
                                isPrimary = false,
                                isActive = true,
                                useNeutralControlTint = true,
                                appearance = appearance,
                                buttonStyle = effectiveButtonStyle,
                                testTag = "floating_btn_previous",
                                onClick = { playerManager?.skipToPrevious() }
                            ) { contentColor ->
                                Icon(
                                    imageVector = Icons.Default.SkipPrevious,
                                    contentDescription = "Previous Track",
                                    tint = contentColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            // Play / Pause Toggle Button
                            FloatingStyledControlButton(
                                sizeDp = 38.dp,
                                isPrimary = true,
                                isActive = true,
                                appearance = appearance,
                                buttonStyle = effectiveButtonStyle,
                                testTag = "floating_btn_play_pause",
                                onClick = { playerManager?.togglePlayPause() }
                            ) { contentColor ->
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    tint = contentColor,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            // Next Track
                            FloatingStyledControlButton(
                                sizeDp = 32.dp,
                                isPrimary = false,
                                isActive = true,
                                useNeutralControlTint = true,
                                appearance = appearance,
                                buttonStyle = effectiveButtonStyle,
                                testTag = "floating_btn_next",
                                onClick = { playerManager?.skipToNext() }
                            ) { contentColor ->
                                Icon(
                                    imageVector = Icons.Default.SkipNext,
                                    contentDescription = "Next Track",
                                    tint = contentColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            // Repeat Mode
                            FloatingStyledControlButton(
                                sizeDp = 32.dp,
                                isPrimary = false,
                                isActive = repeatMode != AppRepeatMode.OFF,
                                appearance = appearance,
                                buttonStyle = effectiveButtonStyle,
                                testTag = "floating_btn_repeat",
                                onClick = { playerManager?.cycleRepeatMode() }
                            ) { contentColor ->
                                val (icon, tint) = when (repeatMode) {
                                    AppRepeatMode.ONE -> Icons.Default.RepeatOne to accentPrimary
                                    AppRepeatMode.ALL -> Icons.Default.Repeat to accentPrimary
                                    AppRepeatMode.OFF -> Icons.Default.Repeat to contentColor
                                }
                                Icon(
                                    imageVector = icon,
                                    contentDescription = "Cycle Repeat Mode",
                                    tint = tint,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingStyledControlButton(
    sizeDp: Dp,
    isPrimary: Boolean,
    isActive: Boolean,
    appearance: FloatingPlayerAppearance,
    buttonStyle: AppButtonStyleSettings,
    testTag: String,
    useNeutralControlTint: Boolean = false,
    activeColorOverride: Color? = null,
    onClick: () -> Unit,
    content: @Composable (Color) -> Unit
) {
    val accentPrimary = Color(appearance.accentPrimaryHex)
    val accentSecondary = Color(appearance.accentSecondaryHex)
    val fallbackPrimary = activeColorOverride ?: accentPrimary
    val isSyncedStyle = buttonStyle.isEnabled

    val shape: Shape = if (isSyncedStyle) buttonStyle.resolveOrbShape() else CircleShape

    val resolvedPrimary = if (isSyncedStyle && activeColorOverride == null) {
        buttonStyle.resolvePrimaryColor(fallbackPrimary)
    } else {
        fallbackPrimary
    }
    val resolvedSecondary = if (isSyncedStyle && activeColorOverride == null) {
        buttonStyle.resolveSecondaryColor(accentSecondary)
    } else {
        accentSecondary
    }

    val floatSurface = Color(appearance.cardBgTopHex)
    val bgBrush: Brush = when {
        isPrimary && isSyncedStyle -> buttonStyle.resolveBackgroundBrush(
            primaryFallback = accentPrimary,
            secondaryFallback = accentSecondary,
            surfaceColor = floatSurface
        )
        isPrimary -> Brush.linearGradient(listOf(accentPrimary, accentSecondary))
        isSyncedStyle -> {
            val baseAlpha = when (buttonStyle.surfaceStyle) {
                ButtonSurfaceStyle.SOLID, ButtonSurfaceStyle.GRADIENT, ButtonSurfaceStyle.METALLIC_3D ->
                    if (isActive && !useNeutralControlTint) 0.24f else 0.14f
                ButtonSurfaceStyle.GLASS, ButtonSurfaceStyle.SOFT_TONAL ->
                    if (isActive && !useNeutralControlTint) 0.20f else 0.11f
                ButtonSurfaceStyle.NEON_OUTLINE ->
                    if (isActive && !useNeutralControlTint) 0.26f else 0.16f
            }
            Brush.linearGradient(
                listOf(
                    resolvedPrimary.copy(alpha = baseAlpha),
                    resolvedSecondary.copy(alpha = (baseAlpha * 0.72f))
                )
            )
        }
        else -> {
            val subtleBg = when {
                activeColorOverride != null && isActive -> activeColorOverride.copy(alpha = 0.22f)
                appearance.isLightSurface -> Color(0xFF0F172A).copy(alpha = 0.07f)
                else -> Color.White.copy(alpha = 0.08f)
            }
            Brush.linearGradient(listOf(subtleBg, subtleBg))
        }
    }

    val border: BorderStroke? = when {
        isPrimary && isSyncedStyle -> buttonStyle.resolveBorderStroke(
            primaryFallback = accentPrimary,
            isOutlinedVariant = false,
            surfaceColor = floatSurface
        )
        isPrimary -> BorderStroke(1.dp, Color.White.copy(alpha = if (appearance.isLightSurface) 0.75f else 0.50f))
        isSyncedStyle && buttonStyle.borderWidthDp > 0.2f -> {
            val bColor = if (buttonStyle.useCustomBorderColor) {
                Color(buttonStyle.borderColorHex).copy(alpha = 0.65f)
            } else {
                resolvedPrimary.copy(alpha = if (isActive && !useNeutralControlTint) 0.65f else 0.35f)
            }
            BorderStroke((buttonStyle.borderWidthDp * 0.6f).coerceIn(0.6f, 1.8f).dp, bColor)
        }
        else -> null
    }

    val iconTint: Color = when {
        isPrimary && isSyncedStyle -> {
            buttonStyle.resolveContentColor(
                primaryFallback = accentPrimary,
                textFallback = Color(appearance.playButtonContentHex),
                surfaceColor = floatSurface
            )
        }
        isPrimary -> Color(appearance.playButtonContentHex)
        isSyncedStyle && buttonStyle.useCustomTextColor && useNeutralControlTint -> Color(buttonStyle.textColorHex)
        isSyncedStyle && buttonStyle.useCustomButtonColor && useNeutralControlTint -> {
            if (appearance.isLightSurface && resolvedPrimary.luminance() > 0.75f) Color(appearance.controlTintHex) else resolvedPrimary
        }
        useNeutralControlTint -> Color(appearance.controlTintHex)
        isActive && activeColorOverride != null -> activeColorOverride
        isActive -> if (isSyncedStyle && buttonStyle.useCustomButtonColor) resolvedPrimary else accentPrimary
        else -> Color(appearance.mutedControlTintHex)
    }

    val glowElevation = if (isPrimary && isSyncedStyle && buttonStyle.glowEnabled) {
        (buttonStyle.glowIntensity * 6f).coerceIn(1f, 6f).dp
    } else 0.dp

    Box(
        modifier = Modifier
            .size(sizeDp)
            .then(
                if (glowElevation > 0.dp) {
                    Modifier.shadow(
                        elevation = glowElevation,
                        shape = shape,
                        ambientColor = resolvedPrimary,
                        spotColor = resolvedPrimary
                    )
                } else Modifier
            )
            .clip(shape)
            .background(brush = bgBrush, shape = shape)
            .then(
                if (isPrimary && isSyncedStyle && buttonStyle.surfaceStyle == ButtonSurfaceStyle.METALLIC_3D) {
                    Modifier.drawBehind {
                        if (size.width > 1f && size.height > 1f) {
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
                                    startY = 0f,
                                    endY = size.height * 0.5f
                                )
                            )
                        }
                    }
                } else Modifier
            )
            .then(if (border != null) Modifier.border(border, shape) else Modifier)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        content(iconTint)
    }
}

private fun formatFloatingTime(ms: Long): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val mins = totalSec / 60
    val secs = totalSec % 60
    return "%d:%02d".format(mins, secs)
}
