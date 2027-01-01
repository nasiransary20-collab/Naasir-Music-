package com.example

import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.example.audio.MediaContentObserver
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.example.ui.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.MainScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.MusicViewModel

class MainActivity : ComponentActivity() {
  private val musicViewModel: MusicViewModel by viewModels()
  @Volatile
  private var mediaContentObserver: MediaContentObserver? = null
  private val observerLock = Any()
  private var isInitialResume: Boolean = true

  override fun onStart() {
    super.onStart()
    com.example.audio.FloatingPlayerService.setAppInForeground(true, this)
    synchronized(observerLock) {
      if (mediaContentObserver == null) {
        val observer = MediaContentObserver(
          context = applicationContext,
          coroutineScope = lifecycleScope
        ) {
          musicViewModel.syncNewSongsSilently()
        }
        mediaContentObserver = observer
        lifecycleScope.launch(Dispatchers.IO) {
          try {
            observer.register()
          } catch (e: Exception) {
            android.util.Log.e("MainActivity", "Error registering MediaContentObserver: ${e.message}", e)
          }
        }
      }
    }
  }

  override fun onDestroy() {
    if (!isChangingConfigurations) {
      musicViewModel.savePlaybackState(syncCommit = true)
    }
    super.onDestroy()
    unregisterMediaObserverSafe()
  }

  private fun unregisterMediaObserverSafe() {
    synchronized(observerLock) {
      try {
        mediaContentObserver?.unregister()
      } catch (_: Exception) {}
      mediaContentObserver = null
    }
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    // 1. Android Core SplashScreen API: standard fast native splash into opened app
    try {
      installSplashScreen()
    } catch (e: Throwable) {
      android.util.Log.w("MainActivity", "SplashScreen install skipped: ${e.message}")
    }
    super.onCreate(savedInstanceState)

    // 2. Offload channel creation to background coroutine thread so main thread is not blocked
    lifecycleScope.launch(Dispatchers.IO) {
      try {
        com.example.audio.MediaNotificationManager.createNotificationChannel(applicationContext)
      } catch (_: Exception) {}
    }

    try {
      requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    } catch (_: Exception) {}
    enableEdgeToEdge()
    // Explicitly set default tab to ALL_SONGS (Library) and ensure navigation drawer is strictly closed on app launch
    musicViewModel.selectTab(com.example.viewmodel.AppTab.ALL_SONGS)
    musicViewModel.setActiveCategory(com.example.model.LibraryCategory.SONGS)
    musicViewModel.closeDrawer()

    setContent {
      val activeTheme by musicViewModel.selectedThemeFlow.collectAsStateWithLifecycle()
      val isDarkTheme = activeTheme.isDark

      MyApplicationTheme(
        naturalTheme = activeTheme,
        isDarkTheme = isDarkTheme
      ) {
        Surface(
          modifier = Modifier.fillMaxSize(),
          color = MaterialTheme.colorScheme.background
        ) {
          MainScreen(viewModel = musicViewModel)
        }
      }
    }
  }

  override fun onResume() {
    super.onResume()
    com.example.audio.FloatingPlayerService.setAppInForeground(true, this)
    com.example.audio.VolumeOverlayManager.getInstance(this).dismissImmediate()
    if (isInitialResume) {
      isInitialResume = false
    } else {
      // Fast silent check when returning from outside the app
      musicViewModel.syncNewSongsSilently()
    }
  }

  override fun onUserLeaveHint() {
    super.onUserLeaveHint()
    if (!musicViewModel.hasActiveDeleteConsent()) {
      com.example.audio.FloatingPlayerService.setAppInForeground(false)
    }
    triggerFloatingPlayerIfEnabled()
  }

  override fun onStop() {
    super.onStop()
    unregisterMediaObserverSafe()
    if (!isChangingConfigurations) {
      musicViewModel.savePlaybackState(syncCommit = true)
      if (!musicViewModel.hasActiveDeleteConsent()) {
        com.example.audio.FloatingPlayerService.setAppInForeground(false)
      }
      if (!com.example.audio.FloatingPlayerService.isRunning) {
        triggerFloatingPlayerIfEnabled()
      }
    }
  }

  private fun triggerFloatingPlayerIfEnabled() {
    if (musicViewModel.hasActiveDeleteConsent()) return
    val playerState = musicViewModel.uiState.value.playerState
    val isPlaying = playerState.isPlaying
    val currentSong = playerState.currentSong
    val prefs = com.example.storage.SettingsPreferencesManager(this)
    val isFloatingEnabled = prefs.loadFloatingPlayerEnabled()
    val hasOverlayPermission = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
      android.provider.Settings.canDrawOverlays(this)
    } else true

    if (isFloatingEnabled && hasOverlayPermission && (isPlaying || currentSong != null)) {
      com.example.audio.FloatingPlayerService.start(this)
    }
  }

  override fun onNewIntent(intent: android.content.Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    if (intent.getBooleanExtra(com.example.audio.FloatingPlayerService.EXTRA_OPEN_NOW_PLAYING, false)) {
      musicViewModel.selectTab(com.example.viewmodel.AppTab.NOW_PLAYING)
    }
  }

  override fun dispatchKeyEvent(event: KeyEvent): Boolean {
    val action = event.action
    val keyCode = event.keyCode
    when (keyCode) {
      KeyEvent.KEYCODE_VOLUME_UP -> {
        if (action == KeyEvent.ACTION_DOWN) {
          musicViewModel.onVolumeKeyChanged(isUp = true)
        }
        return true
      }
      KeyEvent.KEYCODE_VOLUME_DOWN -> {
        if (action == KeyEvent.ACTION_DOWN) {
          musicViewModel.onVolumeKeyChanged(isUp = false)
        }
        return true
      }
    }
    return super.dispatchKeyEvent(event)
  }

  override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
    return when (keyCode) {
      KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_VOLUME_DOWN -> true
      else -> super.onKeyDown(keyCode, event)
    }
  }

  override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
    return when (keyCode) {
      KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_VOLUME_DOWN -> true
      else -> super.onKeyUp(keyCode, event)
    }
  }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
  Text(text = "Hello $name!", modifier = modifier)
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
  MyApplicationTheme { Greeting("Naasir Music") }
}

