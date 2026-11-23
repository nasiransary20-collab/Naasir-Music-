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
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.example.ui.components.LocalAppTextEditSettings
import com.example.ui.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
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
import com.example.model.RepeatMode as AppRepeatMode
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

    companion object {
        private const val TAG = "FloatingPlayerService"
        const val EXTRA_OPEN_NOW_PLAYING = "extra_open_now_playing"
        const val ACTION_START = "com.example.audio.ACTION_START_FLOATING_PLAYER"
        const val ACTION_STOP = "com.example.audio.ACTION_STOP_FLOATING_PLAYER"
        const val ACTION_START_PREVIEW = "com.example.audio.ACTION_START_PREVIEW"
        const val ACTION_STOP_PREVIEW = "com.example.audio.ACTION_STOP_PREVIEW"
        const val ACTION_UPDATE_RAINBOW = "com.example.audio.ACTION_UPDATE_RAINBOW"
        const val ACTION_UPDATE_OPACITY = "com.example.audio.ACTION_UPDATE_OPACITY"
        const val EXTRA_RAINBOW_ENABLED = "extra_rainbow_enabled"
        const val EXTRA_RAINBOW_BORDER_SIZE = "extra_rainbow_border_size"
        const val EXTRA_RAINBOW_ANIM_SPEED = "extra_rainbow_anim_speed"
        const val EXTRA_FLOATING_OPACITY = "extra_floating_opacity"

        var isRunning: Boolean = false
            private set

        var isPreviewMode: Boolean = false
            private set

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

                    FloatingDesktopPlayerContent(
                        playerManager = AudioPlayerManager.instance,
                        rainbowEdgeEnabled = rainbowEdgeEnabled,
                        borderSizeDp = rainbowBorderSize,
                        animSpeedSec = rainbowAnimSpeed,
                        windowOpacity = windowOpacity,
                        onDismiss = {
                            removeOverlayView()
                            stopSelf()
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
            stopSelf()
        }
    }

    private fun handleWindowDrag(dx: Float, dy: Float) {
        val params = windowLayoutParams ?: return
        val view = composeView ?: return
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

/**
 * High-fidelity Jetpack Compose UI for the Floating Desktop Player Card.
 */
@Composable
fun FloatingDesktopPlayerContent(
    playerManager: AudioPlayerManager?,
    rainbowEdgeEnabled: Boolean,
    borderSizeDp: Float = 5.0f,
    animSpeedSec: Float = 2.5f,
    windowOpacity: Float = 0.95f,
    onDismiss: () -> Unit = {},
    onOpenApp: () -> Unit = {},
    onDragWindow: (Float, Float) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val playerState = playerManager?.state?.collectAsState()?.value
    val currentSong = playerState?.currentSong
    val isPlaying = playerState?.isPlaying ?: false
    val currentPosMs = playerState?.currentPositionMs ?: 0L
    val durationMs = playerState?.durationMs?.coerceAtLeast(1L) ?: 1L
    val shuffleEnabled = playerState?.shuffleEnabled ?: false
    val repeatMode = playerState?.repeatMode ?: AppRepeatMode.OFF

    val floatingContext = LocalContext.current
    var isFloatingSeekBarWavy by remember {
        mutableStateOf(SettingsPreferencesManager(floatingContext).loadSeekBarWavy())
    }
    var appTextEditSettings by remember {
        mutableStateOf(SettingsPreferencesManager(floatingContext).loadAppTextEditSettings())
    }
    androidx.compose.runtime.DisposableEffect(floatingContext) {
        val prefs = floatingContext.getSharedPreferences("naasir_music_user_settings", Context.MODE_PRIVATE)
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { sp, key ->
            if (key == "key_seekbar_wavy") {
                isFloatingSeekBarWavy = sp.getBoolean("key_seekbar_wavy", true)
            } else if (key?.startsWith("key_app_text_") == true) {
                appTextEditSettings = SettingsPreferencesManager(floatingContext).loadAppTextEditSettings()
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val currentDensity = androidx.compose.ui.platform.LocalDensity.current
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
    CompositionLocalProvider(
        LocalAppTextEditSettings provides appTextEditSettings,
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
            0xFFFF0055.toInt(), // Red
            0xFFFF7700.toInt(), // Orange
            0xFFFFEE00.toInt(), // Yellow
            0xFF00FF66.toInt(), // Green
            0xFF00E5FF.toInt(), // Cyan
            0xFF0066FF.toInt(), // Blue
            0xFF9900FF.toInt(), // Violet
            0xFFFF0055.toInt()  // Red
        )
    }
    val rainbowPositions = remember { floatArrayOf(0f, 0.14f, 0.28f, 0.42f, 0.57f, 0.71f, 0.85f, 1f) }
    val rainbowMatrix = remember { Matrix() }
    var cachedCardSize by remember { mutableStateOf(androidx.compose.ui.geometry.Size.Zero) }
    var cachedRainbowShader by remember { mutableStateOf<SweepGradient?>(null) }
    var cachedRainbowBrush by remember { mutableStateOf<ShaderBrush?>(null) }

    // Outer Card Container with drag detection and configurable window opacity
    Box(
        modifier = modifier
            .alpha(windowOpacity)
            .clip(RoundedCornerShape(20.dp))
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
        // 1. Frosted Glass Dark Navy Background
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0B111E).copy(alpha = 0.65f))
        )

        // 2. Rainbow Edge Lighting Border (or static subtle cyan border if disabled)
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (rainbowEdgeEnabled) {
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
                        cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                        style = Stroke(width = borderSizeDp.dp.toPx())
                    )
                }
            } else {
                drawRoundRect(
                    color = Color(0xFF00E5FF).copy(alpha = 0.2f),
                    size = size,
                    cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx())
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
                // TOP ROW: Mini Disc Thumbnail (44.dp), Track Title & Artist, Close Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Mini Spinning Disc (44.dp, Click opens full-screen app)
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0C0E14))
                            .border(1.5.dp, Color(0xFF00E5FF), CircleShape)
                            .rotate(discAngle)
                            .clickable { onOpenApp() }
                            .testTag("floating_player_disc_thumb"),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val r = size.minDimension / 2f
                            for (i in 1..4) {
                                drawCircle(
                                    color = Color(0xFF1E293B).copy(alpha = 0.7f),
                                    radius = r * (0.35f + i * 0.14f),
                                    center = center,
                                    style = Stroke(width = 1.dp.toPx())
                                )
                            }
                        }
                        // Center label with album art or theme-tinted reference music note
                        val floatingContext = LocalContext.current
                        val activeThemeAccent = remember(currentSong?.id, isPlaying) {
                            try {
                                SettingsPreferencesManager(floatingContext).loadTheme().primaryColor
                            } catch (_: Throwable) {
                                Color(0xFF00E5FF)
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
                                    if (floatingArtSucceeded) Modifier.border(1.dp, activeThemeAccent, CircleShape)
                                    else Modifier
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!floatingArtSucceeded) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_music_note_fallback),
                                    contentDescription = null,
                                    tint = activeThemeAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            if (hasFloatingArt) {
                                AsyncImage(
                                    model = currentSong?.albumArtUri,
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
                            color = Color.White,
                            enabled = isPlaying || FloatingPlayerService.isPreviewMode,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = currentSong?.artist ?: "Naasir Music • Live Preview",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF94A3B8),
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    // Favorite / Heart Button for current song
                    val isFavorite = currentSong?.let { playerState?.favoriteIds?.contains(it.id) } == true
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(if (isFavorite) Color(0xFFEF4444).copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f))
                            .clickable {
                                currentSong?.let { song ->
                                    playerManager?.toggleFavorite(song.id)
                                }
                            }
                            .testTag("floating_player_btn_favorite"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = if (isFavorite) "Favorited" else "Favorite",
                            tint = if (isFavorite) Color(0xFFEF4444) else Color(0xFFCBD5E1),
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    // Close / Dismiss overlay button (does NOT stop music)
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .clickable { onDismiss() }
                            .testTag("floating_player_btn_dismiss"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Dismiss Floating Player",
                            tint = Color(0xFFCBD5E1),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // MIDDLE ROW: Interactive Neon Cyan Seekbar & Timestamps
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 1.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatFloatingTime(currentPosMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF00E5FF),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    // Scrubbable Interactive Wavy Seekbar Canvas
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
                                    val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    val targetMs = (frac * durationMs).toLong()
                                    playerManager?.seekTo(targetMs)
                                }
                            }
                            .pointerInput(durationMs) {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        isScrubbing = true
                                        scrubFraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    },
                                    onDrag = { change, _ ->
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
                        if (barWidth <= 2f) return@Canvas
                        val activeWidth = barWidth * activeFraction
                        val amp = 3.2.dp.toPx() * floatWaveScale

                        // Unplayed ahead track: always flat horizontal line
                        if (activeWidth < barWidth - 0.5f) {
                            drawLine(
                                color = Color.White.copy(alpha = 0.24f),
                                start = Offset(activeWidth, yCenter),
                                end = Offset(barWidth, yCenter),
                                strokeWidth = trackHeight * 0.85f,
                                cap = StrokeCap.Round
                            )
                        }

                        // Active Played Progress: slow live wave while playing, flat when paused/Flat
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
                                    brush = Brush.horizontalGradient(
                                        listOf(Color(0xFF00B0FF), Color(0xFF00E5FF))
                                    ),
                                    style = Stroke(
                                        width = trackHeight,
                                        cap = StrokeCap.Round,
                                        join = androidx.compose.ui.graphics.StrokeJoin.Round
                                    )
                                )
                            } else {
                                drawLine(
                                    brush = Brush.horizontalGradient(
                                        listOf(Color(0xFF00B0FF), Color(0xFF00E5FF))
                                    ),
                                    start = Offset(0f, yCenter),
                                    end = Offset(activeWidth, yCenter),
                                    strokeWidth = trackHeight,
                                    cap = StrokeCap.Round
                                )
                            }
                        }

                        // Vertically Stationary Pill Slider Stick at yCenter
                        val pillW = 3.5.dp.toPx()
                        val pillH = 12.dp.toPx()
                        val tx = activeWidth.coerceIn(pillW / 2f, (barWidth - pillW / 2f).coerceAtLeast(pillW / 2f))
                        drawRoundRect(
                            color = Color(0xFF00E5FF).copy(alpha = 0.35f),
                            topLeft = Offset(tx - pillW / 2f - 2.dp.toPx(), yCenter - pillH / 2f - 2.dp.toPx()),
                            size = androidx.compose.ui.geometry.Size(pillW + 4.dp.toPx(), pillH + 4.dp.toPx()),
                            cornerRadius = CornerRadius(pillW, pillW)
                        )
                        drawRoundRect(
                            color = Color(0xFF00E5FF),
                            topLeft = Offset(tx - pillW / 2f, yCenter - pillH / 2f),
                            size = androidx.compose.ui.geometry.Size(pillW, pillH),
                            cornerRadius = CornerRadius(pillW / 2f, pillW / 2f)
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Text(
                        text = formatFloatingTime(durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF94A3B8),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                // BOTTOM ROW: Playback Controls (Shuffle, Prev, Play/Pause, Next, Repeat)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Shuffle
                    IconButton(
                        onClick = { playerManager?.toggleShuffle() },
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("floating_btn_shuffle")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shuffle,
                            contentDescription = "Toggle Shuffle",
                            tint = if (shuffleEnabled) Color(0xFF00E5FF) else Color(0xFF64748B),
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    // Previous Track
                    IconButton(
                        onClick = { playerManager?.skipToPrevious() },
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("floating_btn_previous")
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipPrevious,
                            contentDescription = "Previous Track",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    // Play / Pause Toggle Button (Prominent Glowing Neon Button)
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF00E5FF), Color(0xFF0091EA))
                                )
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape)
                            .clickable { playerManager?.togglePlayPause() }
                            .testTag("floating_btn_play_pause"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color(0xFF080B14),
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    // Next Track
                    IconButton(
                        onClick = { playerManager?.skipToNext() },
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("floating_btn_next")
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = "Next Track",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    // Repeat Mode
                    IconButton(
                        onClick = { playerManager?.cycleRepeatMode() },
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("floating_btn_repeat")
                    ) {
                        val (icon, tint) = when (repeatMode) {
                            AppRepeatMode.ONE -> Icons.Default.RepeatOne to Color(0xFF00E5FF)
                            AppRepeatMode.ALL -> Icons.Default.Repeat to Color(0xFF00E5FF)
                            AppRepeatMode.OFF -> Icons.Default.Repeat to Color(0xFF64748B)
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = "Cycle Repeat Mode",
                            tint = tint,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
    }
    }
}

private fun formatFloatingTime(ms: Long): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val mins = totalSec / 60
    val secs = totalSec % 60
    return "%d:%02d".format(mins, secs)
}
