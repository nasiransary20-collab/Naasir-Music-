package com.example.audio

import android.content.Context
import android.database.ContentObserver
import android.graphics.PixelFormat
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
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
import com.example.model.AppNaturalTheme
import com.example.model.VolumeGaugeSettings
import com.example.storage.SettingsPreferencesManager
import com.example.ui.components.RightEdgeSpeedometerVolumeGauge
import com.example.ui.theme.MyApplicationTheme
import kotlin.math.roundToInt

class OverlayLifecycleOwner : LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {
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
        } catch (_: Throwable) {}
    }
}

class VolumeOverlayManager private constructor(context: Context) {

    companion object {
        private const val TAG = "VolumeOverlayManager"

        @Volatile
        private var instance: VolumeOverlayManager? = null

        fun getInstance(context: Context): VolumeOverlayManager {
            return instance ?: synchronized(this) {
                instance ?: VolumeOverlayManager(context.applicationContext).also {
                    instance = it
                }
            }
        }
    }

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val windowManager = appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val prefsManager = SettingsPreferencesManager(appContext)
    private val mainHandler = Handler(Looper.getMainLooper())

    private var composeView: ComposeView? = null
    private var lifecycleOwner: OverlayLifecycleOwner? = null
    private var isViewAttached = false
    private var isDismissPending = false

    private val volumeFractionState: MutableFloatState = mutableFloatStateOf(0.5f)
    private val volumeGaugeSettingsState: MutableState<VolumeGaugeSettings> = mutableStateOf(prefsManager.loadVolumeGaugeSettings())
    private val activeAppThemeState: MutableState<AppNaturalTheme> = mutableStateOf(prefsManager.loadTheme())

    private var lastObservedVolume: Int = try {
        audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
    } catch (_: Throwable) {
        0
    }

    private val dismissRunnable = Runnable {
        dismissImmediate()
    }

    @Volatile
    private var isObserverRegistered = false

    private val volumeObserver = object : ContentObserver(mainHandler) {
        override fun onChange(selfChange: Boolean) {
            super.onChange(selfChange)
            try {
                val cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                if (cur == lastObservedVolume) return
                lastObservedVolume = cur
                if (!isMusicPlaying()) return
                val settings = prefsManager.loadVolumeGaugeSettings()
                if (settings.floatingOverlayEnabled) {
                    val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                    val frac = (cur.toFloat() / max.toFloat()).coerceIn(0f, 1f)
                    showOrUpdateOverlay(frac)
                }
            } catch (_: Throwable) {}
        }
    }

    private fun isMusicPlaying(): Boolean {
        val player = AudioPlayerManager.instance
        if (player?.state?.value?.isPlaying == true) return true
        return try {
            audioManager.isMusicActive
        } catch (_: Throwable) {
            false
        }
    }

    fun registerVolumeObserver() {
        if (isObserverRegistered) return
        try {
            appContext.contentResolver.registerContentObserver(
                Settings.System.CONTENT_URI,
                true,
                volumeObserver
            )
            isObserverRegistered = true
        } catch (t: Throwable) {
            Log.w(TAG, "registerVolumeObserver failed: ${t.message}")
        }
    }

    fun unregisterVolumeObserver() {
        if (!isObserverRegistered) return
        try {
            appContext.contentResolver.unregisterContentObserver(volumeObserver)
            isObserverRegistered = false
        } catch (_: Throwable) {}
    }

    fun onPlaybackStateChanged(isPlaying: Boolean) {
        if (!isPlaying) {
            dismissImmediate()
        }
    }

    fun showOrUpdateOverlay(fraction: Float) {
        val settings = prefsManager.loadVolumeGaugeSettings()
        if (!settings.floatingOverlayEnabled) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(appContext)) {
            return
        }

        mainHandler.post {
            try {
                volumeFractionState.floatValue = fraction.coerceIn(0f, 1f)
                volumeGaugeSettingsState.value = settings
                activeAppThemeState.value = prefsManager.loadTheme()

                if (!isViewAttached) {
                    attachOverlayView(settings)
                }
                scheduleAutoDismiss(settings.autoDismissDelaySec)
            } catch (t: Throwable) {
                Log.w(TAG, "showOrUpdateOverlay failed safely: ${t.message}")
            }
        }
    }

    private fun attachOverlayView(settings: VolumeGaugeSettings) {
        if (isViewAttached) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(appContext)) {
            return
        }

        try {
            val owner = OverlayLifecycleOwner()
            lifecycleOwner = owner

            val density = appContext.resources.displayMetrics.density
            val widthPx = (140 * density).roundToInt()
            val heightPx = (320 * density).roundToInt()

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
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = if (settings.position.name == "LEFT") {
                    Gravity.START or Gravity.CENTER_VERTICAL
                } else {
                    Gravity.END or Gravity.CENTER_VERTICAL
                }
            }

            val view = ComposeView(appContext).apply {
                setViewTreeLifecycleOwner(owner)
                setViewTreeViewModelStoreOwner(owner)
                setViewTreeSavedStateRegistryOwner(owner)
                setContent {
                    val activeTheme = activeAppThemeState.value
                    MyApplicationTheme(naturalTheme = activeTheme, isDarkTheme = activeTheme.isDark) {
                        RightEdgeSpeedometerVolumeGauge(
                            visible = true,
                            volumeLevel = volumeFractionState.floatValue,
                            settings = volumeGaugeSettingsState.value,
                            onVolumeChange = { frac -> onOverlayVolumeScrub(frac) },
                            onTouchHold = { cancelAutoDismiss() },
                            onTouchRelease = {
                                scheduleAutoDismiss(volumeGaugeSettingsState.value.autoDismissDelaySec)
                            }
                        )
                    }
                }
            }

            composeView = view
            windowManager.addView(view, params)
            isViewAttached = true
        } catch (t: Throwable) {
            Log.w(TAG, "attachOverlayView failed cleanly: ${t.message}")
            composeView = null
            lifecycleOwner?.destroy()
            lifecycleOwner = null
            isViewAttached = false
        }
    }

    private fun onOverlayVolumeScrub(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        volumeFractionState.floatValue = clamped
        cancelAutoDismiss()
        try {
            val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val targetVol = (clamped * max).roundToInt().coerceIn(0, max)
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
            lastObservedVolume = targetVol
        } catch (_: Throwable) {}
    }

    private fun cancelAutoDismiss() {
        isDismissPending = false
        mainHandler.removeCallbacks(dismissRunnable)
    }

    private fun scheduleAutoDismiss(delaySec: Float) {
        cancelAutoDismiss()
        val delayMs = (delaySec * 1000f).toLong().coerceIn(800L, 10_000L)
        isDismissPending = true
        mainHandler.postDelayed(dismissRunnable, delayMs)
    }

    fun dismissImmediate() {
        mainHandler.post {
            cancelAutoDismiss()
            if (!isViewAttached) return@post
            try {
                composeView?.let { windowManager.removeView(it) }
            } catch (_: Throwable) {
            } finally {
                composeView = null
                lifecycleOwner?.destroy()
                lifecycleOwner = null
                isViewAttached = false
            }
        }
    }

    fun cleanUp() {
        unregisterVolumeObserver()
        dismissImmediate()
    }
}
