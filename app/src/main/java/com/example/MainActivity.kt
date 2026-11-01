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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.ui.MainScreen
import com.example.ui.screens.LoadingScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.MusicViewModel

class MainActivity : ComponentActivity() {
  private val musicViewModel: MusicViewModel by viewModels()
  private var mediaContentObserver: MediaContentObserver? = null

  override fun onStart() {
    super.onStart()
    com.example.audio.FloatingPlayerService.setAppInForeground(true, this)
    lifecycleScope.launch(Dispatchers.IO) {
      try {
        if (mediaContentObserver == null) {
          mediaContentObserver = MediaContentObserver(
            context = applicationContext,
            coroutineScope = lifecycleScope
          ) {
            musicViewModel.syncNewSongsSilently()
          }
          mediaContentObserver?.register()
        }
      } catch (e: Exception) {
        android.util.Log.e("MainActivity", "Error registering MediaContentObserver: ${e.message}", e)
      }
    }
  }

  override fun onDestroy() {
    super.onDestroy()
    try {
      mediaContentObserver?.unregister()
    } catch (_: Exception) {}
    mediaContentObserver = null
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    // 1. Android Core SplashScreen API: Installs safely before super.onCreate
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
      val uiState by musicViewModel.uiState.collectAsStateWithLifecycle()
      val activeTheme = uiState.selectedTheme
      val isDarkTheme = activeTheme.isDark

      MyApplicationTheme(
        naturalTheme = activeTheme,
        isDarkTheme = isDarkTheme
      ) {
        var isSplashActive by rememberSaveable { mutableStateOf(true) }

        androidx.compose.runtime.LaunchedEffect(Unit) {
          kotlinx.coroutines.delay(1400L)
          isSplashActive = false
        }

        Surface(
          modifier = Modifier.fillMaxSize(),
          color = MaterialTheme.colorScheme.background
        ) {
          Box(modifier = Modifier.fillMaxSize()) {
            if (!isSplashActive) {
              MainScreen(viewModel = musicViewModel)
            } else {
              // 3D Blue Naasir Music Logo launch animation
              LoadingScreen(
                onLoadingComplete = {
                  isSplashActive = false
                }
              )
            }
          }
        }
      }
    }
  }

  override fun onResume() {
    super.onResume()
    com.example.audio.FloatingPlayerService.setAppInForeground(true, this)
    com.example.audio.VolumeOverlayManager.getInstance(this).dismissImmediate()
    // Fast silent check: only checks if a new song was added while user was outside
    musicViewModel.syncNewSongsSilently()
  }

  override fun onUserLeaveHint() {
    super.onUserLeaveHint()
    com.example.audio.FloatingPlayerService.setAppInForeground(false)
    triggerFloatingPlayerIfEnabled()
  }

  override fun onStop() {
    super.onStop()
    if (!isChangingConfigurations) {
      com.example.audio.FloatingPlayerService.setAppInForeground(false)
      triggerFloatingPlayerIfEnabled()
    }
  }

  private fun triggerFloatingPlayerIfEnabled() {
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

