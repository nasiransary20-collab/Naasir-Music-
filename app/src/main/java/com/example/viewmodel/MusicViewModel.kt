package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioPlayerManager
import com.example.audio.AudioScanner
import com.example.audio.MediaPlaybackService
import com.example.audio.PlayerState
import com.example.audio.VolumeOverlayManager
import com.example.model.AppNaturalTheme
import com.example.model.AppThemePalette
import com.example.model.AppThemePreset
import com.example.model.AutoRotateDirection
import com.example.model.CategoryIndex
import com.example.model.CuratedThemePalettes
import com.example.model.CustomThemeSettings
import com.example.model.DEFAULT_PALETTE
import com.example.model.DpsProfile
import com.example.model.EdgeLightingSettings
import com.example.model.EdgeLightingStyle
import com.example.model.LibraryCategory
import com.example.model.ProgressBarAnimation
import com.example.model.ProgressBarColorPreset
import com.example.model.RepeatMode
import com.example.model.Song
import com.example.model.SongSortOption
import com.example.model.SpatialEnvironment
import com.example.model.VolumeGaugeSettings
import com.example.model.getPaletteById
import com.example.model.getPaletteForPreset
import com.example.storage.SettingsPreferencesManager
import com.example.data.SongRepository
import com.example.database.AppDatabase
import android.media.AudioManager
import android.content.Context
import android.content.ContentUris
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.Log
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

enum class AppTab(val title: String) {
    ALL_SONGS("Library"),
    NOW_PLAYING("Now Playing"),
    EQUALIZER("Equalizer"),
    SPATIAL_3D("3D Effects"),
    SETTINGS("Settings")
}

data class MusicUiState(
    val songs: List<Song> = emptyList(),
    val simpleSongs: List<Song> = emptyList(),
    val filteredSongs: List<Song> = emptyList(),
    val categoryIndex: CategoryIndex = CategoryIndex(),
    val searchQuery: String = "",
    val isScanning: Boolean = false,
    val selectedTab: AppTab = AppTab.ALL_SONGS,
    val activeCategory: LibraryCategory = LibraryCategory.SONGS,
    val categoryEventId: Long = 0L,
    val playerState: PlayerState = PlayerState(),
    val hasStoragePermission: Boolean = false,
    val selectedTheme: AppNaturalTheme = AppNaturalTheme.BLUE,
    val currentThemePalette: AppThemePalette = CuratedThemePalettes.find { it.id == "blue" } ?: CuratedThemePalettes[0],
    val edgeLightingSettings: EdgeLightingSettings = EdgeLightingSettings(),
    val isVisualizerEnabled: Boolean = true,
    val selectedVisualizerEffectId: Int = 1,
    val customVisualizerText: String = "Naasir",
    val showVisualizerText: Boolean = true,
    val visualizerTextColorHex: Long = 0xFF00E5FF,
    val gaplessPlayback: Boolean = true,
    val crossfadeSec: Int = 0,
    val autoplayHeadset: Boolean = false,
    val notificationControls: Boolean = true,
    val keepScreenOn: Boolean = false,
    val shakeToSkip: Boolean = false,
    val sleepTimerMinutes: Int = 0,
    val spinningVinyl: Boolean = false,
    val albumArtStyle: String = "Classic Cover",
    val customThemeSettings: CustomThemeSettings = CustomThemeSettings(),
    val appThemeMode: com.example.model.AppThemeMode = com.example.model.AppThemeMode.DARK_OLED,
    val useSystemMediaNotification: Boolean = false,
    val isDrawerOpen: Boolean = false
)

class MusicViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsManager = SettingsPreferencesManager(application)
    private val playerManager = AudioPlayerManager.instance ?: AudioPlayerManager(application, viewModelScope)
    private val appDb = AppDatabase.getDatabase(application)
    private val songRepository = SongRepository(
        dao = appDb.songMetadataDao(),
        songDao = appDb.songDao(),
        favoriteDao = appDb.favoriteDao(),
        playlistDao = appDb.playlistDao(),
        context = application
    )

    private val _rawScannedSongs = MutableStateFlow<List<Song>>(songRepository.getInitialCachedSongsFast())
    private val _allSongs = MutableStateFlow<List<Song>>(_rawScannedSongs.value)
    private val _simpleSongs = MutableStateFlow<List<Song>>(_rawScannedSongs.value)
    private val _searchQuery = MutableStateFlow("")
    private val _isScanning = MutableStateFlow(false)
    private val _activeCategory = MutableStateFlow(LibraryCategory.SONGS)
    private val _categoryEventId = MutableStateFlow(0L)
    private val _scrollToCurrentSongTrigger = MutableStateFlow(0L)
    val scrollToCurrentSongTrigger: StateFlow<Long> = _scrollToCurrentSongTrigger.asStateFlow()

    fun requestScrollToCurrentSong() {
        if (_searchQuery.value.isNotEmpty()) {
            _searchQuery.value = ""
        }
        _scrollToCurrentSongTrigger.value = System.currentTimeMillis()
    }

    // Default to All Songs (Library) screen on launch and first install
    private val _selectedTab = MutableStateFlow(AppTab.ALL_SONGS)

    private val _hasStoragePermission = MutableStateFlow(false)
    private val _selectedTheme = MutableStateFlow(AppNaturalTheme.BLUE)
    private val _currentThemePalette = MutableStateFlow(CuratedThemePalettes.find { it.id == "blue" } ?: CuratedThemePalettes[0])
    val currentThemePalette: StateFlow<AppThemePalette> = _currentThemePalette.asStateFlow()
    private val _edgeLightingSettings = MutableStateFlow(EdgeLightingSettings())

    // Visualizer state (Request 7)
    private val _isVisualizerEnabled = MutableStateFlow(true)
    private val _selectedVisualizerEffectId = MutableStateFlow(1)
    private val _customVisualizerText = MutableStateFlow("Naasir")

    // Expanded Settings & Preferences
    private val _showVisualizerText = MutableStateFlow(true)
    private val _visualizerTextColorHex = MutableStateFlow(0xFF00E5FF)
    private val _gaplessPlayback = MutableStateFlow(true)
    private val _crossfadeSec = MutableStateFlow(0)
    private val _autoplayHeadset = MutableStateFlow(false)
    private val _notificationControls = MutableStateFlow(true)
    private val _keepScreenOn = MutableStateFlow(false)
    private val _shakeToSkip = MutableStateFlow(false)
    private val _sleepTimerMinutes = MutableStateFlow(0)
    private val _spinningVinyl = MutableStateFlow(false)
    private val _albumArtStyle = MutableStateFlow("Classic Cover")

    private val _customThemeSettings = MutableStateFlow(CustomThemeSettings())
    private val _appThemeMode = MutableStateFlow(com.example.model.AppThemeMode.DARK_OLED)
    val appThemeMode: StateFlow<com.example.model.AppThemeMode> = _appThemeMode.asStateFlow()

    private val _useSystemMediaNotification = MutableStateFlow(false)
    val useSystemMediaNotification: StateFlow<Boolean> = _useSystemMediaNotification.asStateFlow()

    fun setUseSystemMediaNotification(enabled: Boolean) {
        _useSystemMediaNotification.value = enabled
        prefsManager.saveUseSystemMediaNotification(enabled)
        if (MediaPlaybackService.isServiceRunning) {
            val activeTheme = prefsManager.loadTheme()
            MediaPlaybackService.updateNotificationTheme(getApplication(), activeTheme.primaryColorInt)
        }
    }

    fun setAppThemeMode(mode: com.example.model.AppThemeMode) {
        _appThemeMode.value = mode
        prefsManager.saveAppThemeMode(mode)
        if (mode == com.example.model.AppThemeMode.LIGHT_WHITE) {
            _currentThemePalette.value = com.example.model.LIGHT_THEME_PALETTE
        } else {
            val matchingPalette = getPaletteForPreset(_selectedTheme.value)
            _currentThemePalette.value = matchingPalette
        }
    }

    // Top Bar and Bottom Navigation Visibility States (Top Bar default: true / visible so hamburger menu is always active)
    private val _showTopBar = MutableStateFlow(true)
    val showTopBar: StateFlow<Boolean> = _showTopBar.asStateFlow()

    private val _showBottomBar = MutableStateFlow(false)
    val showBottomBar: StateFlow<Boolean> = _showBottomBar.asStateFlow()

    fun setShowTopBar(show: Boolean) {
        _showTopBar.value = show
        prefsManager.saveShowTopBar(show)
    }

    fun setShowBottomBar(show: Boolean) {
        _showBottomBar.value = show
        prefsManager.saveShowBottomBar(show)
    }

    // Navigation Drawer State (Initial state: closed / false)
    private val _isDrawerOpen = MutableStateFlow(false)
    val isDrawerOpen: StateFlow<Boolean> = _isDrawerOpen.asStateFlow()

    fun setDrawerOpen(isOpen: Boolean) {
        _isDrawerOpen.value = isOpen
    }

    fun openDrawer() {
        setDrawerOpen(true)
    }

    fun closeDrawer() {
        setDrawerOpen(false)
    }

    // Right-Edge Analog Speedometer Volume Gauge State & Debounce
    private val _volumeGaugeSettings = MutableStateFlow(VolumeGaugeSettings())
    val volumeGaugeSettings: StateFlow<VolumeGaugeSettings> = _volumeGaugeSettings.asStateFlow()

    private val audioManager = application.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private fun getCurrentSystemVolumeFraction(): Float {
        return try {
            val am = audioManager ?: return 0.7f
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val current = am.getStreamVolume(AudioManager.STREAM_MUSIC)
            if (max > 0) current.toFloat() / max.toFloat() else 0.7f
        } catch (t: Throwable) {
            0.7f
        }
    }

    private val _volumeLevel = MutableStateFlow(getCurrentSystemVolumeFraction())
    val volumeLevel: StateFlow<Float> = _volumeLevel.asStateFlow()

    private val _isSpeedometerVisible = MutableStateFlow(false)
    val isSpeedometerVisible: StateFlow<Boolean> = _isSpeedometerVisible.asStateFlow()

    private var speedometerHideJob: Job? = null

    fun triggerSpeedometerVolumeDisplay(level: Float) {
        val clamped = level.coerceIn(0.0f, 1.0f)
        _volumeLevel.value = clamped
        _isSpeedometerVisible.value = true
        speedometerHideJob?.cancel()
        val delayMillis = (_volumeGaugeSettings.value.autoDismissDelaySec * 1000L).toLong().coerceAtLeast(800L)
        speedometerHideJob = viewModelScope.launch {
            delay(delayMillis)
            _isSpeedometerVisible.value = false
        }
        // ONLY show WindowManager floating overlay when user is OUTSIDE the app.
        // Inside the app, MainScreen already renders RightEdgeSpeedometerVolumeGauge seamlessly,
        // so we never show dual HUD inside the app!
        if (_volumeGaugeSettings.value.floatingOverlayEnabled && isMusicPlaying() && !com.example.audio.FloatingPlayerService.isAppInForeground) {
            VolumeOverlayManager.getInstance(getApplication()).showOrUpdateOverlay(clamped)
        }
    }

    /**
     * Pauses the auto-dismiss timer while the user is actively touching or dragging the gauge.
     */
    fun holdSpeedometerVisible() {
        speedometerHideJob?.cancel()
        _isSpeedometerVisible.value = true
    }

    /**
     * Resumes the auto-dismiss timer after user touch release.
     */
    fun releaseSpeedometerTouch() {
        val delayMillis = (_volumeGaugeSettings.value.autoDismissDelaySec * 1000L).toLong().coerceAtLeast(800L)
        speedometerHideJob?.cancel()
        speedometerHideJob = viewModelScope.launch {
            delay(delayMillis)
            _isSpeedometerVisible.value = false
        }
    }

    fun isMusicPlaying(): Boolean {
        return playerManager.state.value.isPlaying
    }

    /**
     * Intercepts hardware volume key presses.
     * Displays the custom digital cyberpunk HUD, provides crisp haptic feedback,
     * and adjusts volume while suppressing the default Android dialog.
     */
    fun onVolumeKeyChanged(isUp: Boolean): Boolean {
        val am = audioManager ?: return false
        try {
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val current = am.getStreamVolume(AudioManager.STREAM_MUSIC)
            val stepPercent = _volumeGaugeSettings.value.stepSizePercent.toFloat() / 100f
            val currentFraction = if (max > 0) current.toFloat() / max.toFloat() else 0.5f
            val targetFraction = if (isUp) {
                (currentFraction + stepPercent).coerceAtMost(1.0f)
            } else {
                (currentFraction - stepPercent).coerceAtLeast(0.0f)
            }
            val targetIndex = (targetFraction * max).roundToInt().coerceIn(0, max)
            am.setStreamVolume(AudioManager.STREAM_MUSIC, targetIndex, 0)

            // Tactile haptic feedback when hardware volume key is clicked (volume increases or decreases)
            if (_volumeGaugeSettings.value.hapticEnabled) {
                com.example.util.HapticFeedbackHelper.triggerVolumeClick(getApplication())
            }

            triggerSpeedometerVolumeDisplay(targetFraction)
            return true
        } catch (t: Throwable) {
            Log.e("MusicViewModel", "Failed to update volume via key: ${t.message}")
            return false
        }
    }

    fun onVolumeGaugeScrub(targetFraction: Float) {
        val clamped = targetFraction.coerceIn(0.0f, 1.0f)
        val oldInt = (_volumeLevel.value * 100f).roundToInt()
        val newInt = (clamped * 100f).roundToInt()
        _volumeLevel.value = clamped
        if (_volumeGaugeSettings.value.hapticEnabled && newInt != oldInt) {
            com.example.util.HapticFeedbackHelper.triggerTick(getApplication())
        }
        val am = audioManager
        if (am != null) {
            try {
                val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                val targetIndex = (clamped * max).roundToInt().coerceIn(0, max)
                am.setStreamVolume(AudioManager.STREAM_MUSIC, targetIndex, 0)
            } catch (t: Throwable) {
                Log.e("MusicViewModel", "Failed to set volume stream: ${t.message}")
            }
        }
        holdSpeedometerVisible()
    }

    fun setVolumeGaugeSettings(settings: VolumeGaugeSettings) {
        _volumeGaugeSettings.value = settings
        prefsManager.saveVolumeGaugeSettings(settings)
    }

    private val _songSortOption = MutableStateFlow(SongSortOption.TITLE_A_TO_Z)
    val songSortOption: StateFlow<SongSortOption> = _songSortOption.asStateFlow()

    private fun sortSongList(list: List<Song>, option: SongSortOption): List<Song> {
        return when (option) {
            SongSortOption.DATE_ADDED_DESC -> list.sortedByDescending { it.dateAdded.takeIf { d -> d > 0L } ?: it.id }
            SongSortOption.MOST_PLAYED -> list.sortedWith(
                compareByDescending<Song> { it.playCount }
                    .thenByDescending { it.dateAdded }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
            )
            SongSortOption.TITLE_A_TO_Z -> list.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
            SongSortOption.TITLE_Z_TO_A -> list.sortedWith(compareByDescending(String.CASE_INSENSITIVE_ORDER) { it.title })
            SongSortOption.DURATION_LONGEST_FIRST -> list.sortedByDescending { it.durationMs }
            SongSortOption.ARTIST_NAME -> list.sortedWith(
                compareBy(String.CASE_INSENSITIVE_ORDER) { it.artist.ifBlank { "Unknown Artist" } }
            )
        }
    }

    val sortedSongs: StateFlow<List<Song>> = combine(_allSongs, _songSortOption) { songs, option ->
        sortSongList(songs, option)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private data class LibraryData(
        val songs: List<Song>,
        val simpleSongs: List<Song>,
        val filtered: List<Song>,
        val categoryIndex: CategoryIndex,
        val query: String,
        val isScanning: Boolean,
        val hasPerm: Boolean,
        val category: LibraryCategory,
        val categoryEventId: Long = 0L
    )

    private val songsAndFilterFlow = combine(_allSongs, _simpleSongs, _searchQuery, _songSortOption) { songs, simpleSongs, query, sortOption ->
        val sortedAll = sortSongList(songs, sortOption)
        val filtered = if (query.isBlank()) {
            sortedAll
        } else {
            sortedAll.filter {
                it.title.contains(query, ignoreCase = true) ||
                it.artist.contains(query, ignoreCase = true) ||
                it.album.contains(query, ignoreCase = true)
            }
        }

        // Fast Pre-indexing of Categories in background coroutine thread (0ms tab switch)
        val artistsMap = sortedAll.groupBy { it.artist.ifBlank { "Unknown Artist" } }
        val artistsList = artistsMap.map { (artist, list) -> artist to list }.sortedByDescending { it.second.size }

        val albumsMap = sortedAll.groupBy { it.album.ifBlank { "Unknown Album" } }
        val albumsList = albumsMap.map { (album, list) -> album to list }.sortedByDescending { it.second.size }

        val foldersMap = AudioScanner.cachedFolders.ifEmpty {
            sortedAll.groupBy { it.folder.ifBlank { "Music" } }
        }
        val foldersList = foldersMap.map { (folder, list) -> folder to list }.sortedBy { it.first.lowercase() }

        val genresMap = sortedAll.groupBy { it.genre.ifBlank { "General" } }
        val genresList = genresMap.map { (genre, list) -> genre to list }.sortedByDescending { it.second.size }

        val albumArtistsList = sortedAll.groupBy { it.albumArtist.ifBlank { it.artist.ifBlank { "Unknown Artist" } } }
            .map { (aa, list) -> aa to list }.sortedByDescending { it.second.size }

        val composersList = sortedAll.groupBy { it.composer.ifBlank { "Unknown Composer" } }
            .map { (comp, list) -> comp to list }.sortedByDescending { it.second.size }

        val mostPlayedList = sortedAll.filter { it.playCount > 1 }
            .sortedWith(
                compareByDescending<Song> { it.playCount }
                    .thenByDescending { it.dateAdded }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
            )

        val catIndex = CategoryIndex(
            artistsList = artistsList,
            albumsList = albumsList,
            foldersList = foldersList,
            genresList = genresList,
            albumArtistsList = albumArtistsList,
            composersList = composersList,
            mostPlayedList = mostPlayedList,
            artistSongsMap = artistsMap,
            albumSongsMap = albumsMap,
            folderSongsMap = foldersMap,
            genreSongsMap = genresMap
        )

        Pair(Triple(sortedAll, simpleSongs, filtered), Pair(catIndex, query))
    }

    private val libraryDataFlow = combine(
        songsAndFilterFlow,
        _isScanning,
        _hasStoragePermission,
        _activeCategory,
        _categoryEventId
    ) { (songsAndFiltered, catAndQuery), isScanning, hasPerm, category, catEventId ->
        val (songs, simpleSongs, filtered) = songsAndFiltered
        val (catIndex, query) = catAndQuery
        LibraryData(songs, simpleSongs, filtered, catIndex, query, isScanning, hasPerm, category, catEventId)
    }

    private val extraSettingsFlow = combine(
        _selectedTheme,
        _edgeLightingSettings,
        _isVisualizerEnabled,
        _selectedVisualizerEffectId,
        _customVisualizerText
    ) { theme, edge, visEnabled, visEffectId, visText ->
        listOf(theme, edge, visEnabled, visEffectId, visText)
    }

    private val playbackPrefFlow = combine(
        _showVisualizerText,
        _visualizerTextColorHex,
        _gaplessPlayback,
        _crossfadeSec,
        _autoplayHeadset
    ) { showVisText, visColor, gapless, crossfade, autoplay ->
        listOf(showVisText, visColor, gapless, crossfade, autoplay)
    }

    private val miscPrefFlow = combine(
        combine(_notificationControls, _keepScreenOn, _shakeToSkip) { notif, keepScreen, shake ->
            Triple(notif, keepScreen, shake)
        },
        combine(_sleepTimerMinutes, _spinningVinyl, _albumArtStyle) { sleepTimer, spinning, artStyle ->
            Triple(sleepTimer, spinning, artStyle)
        }
    ) { (notif, keepScreen, shake), (sleepTimer, spinning, artStyle) ->
        listOf(notif, keepScreen, shake, sleepTimer, spinning, artStyle)
    }

    val uiState: StateFlow<MusicUiState> = combine(
        combine(libraryDataFlow, _selectedTab, playerManager.state) { lib, tab, pState ->
            Triple(lib, tab, pState)
        },
        extraSettingsFlow,
        playbackPrefFlow,
        miscPrefFlow,
        combine(_customThemeSettings, _currentThemePalette, _appThemeMode, _isDrawerOpen) { customTheme, palette, mode, drawerOpen ->
            listOf(customTheme, palette, mode, drawerOpen)
        }
    ) { (lib, tab, pState), extraList, playbackList, miscList, themeList ->
        val theme = extraList[0] as AppThemePreset
        val edgeSettings = extraList[1] as EdgeLightingSettings
        val visEnabled = extraList[2] as Boolean
        val visEffectId = extraList[3] as Int
        val visText = extraList[4] as String

        val showVisText = playbackList[0] as Boolean
        val visColor = playbackList[1] as Long
        val gapless = playbackList[2] as Boolean
        val crossfade = playbackList[3] as Int
        val autoplay = playbackList[4] as Boolean

        val notif = miscList[0] as Boolean
        val keepScreen = miscList[1] as Boolean
        val shake = miscList[2] as Boolean
        val sleepTimer = miscList[3] as Int
        val spinning = miscList[4] as Boolean
        val artStyle = miscList[5] as String

        val customTheme = themeList[0] as CustomThemeSettings
        val currentPalette = themeList[1] as AppThemePalette
        val mode = themeList[2] as com.example.model.AppThemeMode
        val drawerOpen = themeList[3] as Boolean

        MusicUiState(
            songs = lib.songs,
            simpleSongs = lib.simpleSongs,
            filteredSongs = lib.filtered,
            categoryIndex = lib.categoryIndex,
            searchQuery = lib.query,
            isScanning = lib.isScanning,
            selectedTab = tab,
            activeCategory = lib.category,
            categoryEventId = lib.categoryEventId,
            playerState = pState,
            hasStoragePermission = lib.hasPerm,
            selectedTheme = if (customTheme.isEnabled) customTheme.themePreset else theme,
            currentThemePalette = currentPalette,
            edgeLightingSettings = edgeSettings,
            isVisualizerEnabled = visEnabled,
            selectedVisualizerEffectId = visEffectId,
            customVisualizerText = visText,
            showVisualizerText = showVisText,
            visualizerTextColorHex = visColor,
            gaplessPlayback = gapless,
            crossfadeSec = crossfade,
            autoplayHeadset = autoplay,
            notificationControls = notif,
            keepScreenOn = keepScreen,
            shakeToSkip = shake,
            sleepTimerMinutes = sleepTimer,
            spinningVinyl = spinning,
            albumArtStyle = artStyle,
            customThemeSettings = customTheme,
            appThemeMode = mode,
            useSystemMediaNotification = _useSystemMediaNotification.value,
            isDrawerOpen = drawerOpen
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MusicUiState(
            songs = _allSongs.value,
            simpleSongs = _simpleSongs.value,
            filteredSongs = _allSongs.value,
            selectedTab = AppTab.ALL_SONGS,
            isScanning = false,
            selectedTheme = _selectedTheme.value,
            currentThemePalette = _currentThemePalette.value,
            edgeLightingSettings = _edgeLightingSettings.value,
            hasStoragePermission = _hasStoragePermission.value,
            isVisualizerEnabled = _isVisualizerEnabled.value,
            selectedVisualizerEffectId = _selectedVisualizerEffectId.value,
            customVisualizerText = _customVisualizerText.value,
            showVisualizerText = _showVisualizerText.value,
            visualizerTextColorHex = _visualizerTextColorHex.value,
            gaplessPlayback = _gaplessPlayback.value,
            crossfadeSec = _crossfadeSec.value,
            autoplayHeadset = _autoplayHeadset.value,
            notificationControls = _notificationControls.value,
            keepScreenOn = _keepScreenOn.value,
            shakeToSkip = _shakeToSkip.value,
            sleepTimerMinutes = _sleepTimerMinutes.value,
            spinningVinyl = _spinningVinyl.value,
            albumArtStyle = _albumArtStyle.value,
            customThemeSettings = _customThemeSettings.value,
            appThemeMode = _appThemeMode.value,
            useSystemMediaNotification = _useSystemMediaNotification.value
        )
    )

    init {
        // Offload ALL disk preferences, audio settings & JSON deserialization to background thread (Dispatchers.IO)
        viewModelScope.launch(Dispatchers.IO) {
            val savedPerm = prefsManager.loadStoragePermission()
            val savedTheme = prefsManager.loadTheme()
            val savedPaletteId = prefsManager.loadSelectedThemePaletteId()
            val savedPalette = getPaletteById(savedPaletteId)
            val savedEdge = prefsManager.loadEdgeLighting()
            val savedVisEnabled = prefsManager.loadVisualizerEnabled()
            val savedVisEffect = prefsManager.loadVisualizerEffectId()
            val savedVisText = prefsManager.loadCustomVisualizerText()
            val savedShowVisText = prefsManager.loadShowVisualizerText()
            val savedVisColor = prefsManager.loadVisualizerTextColor()
            val savedGapless = prefsManager.loadGaplessPlayback()
            val savedCrossfade = prefsManager.loadCrossfadeSec()
            val savedAutoplay = prefsManager.loadAutoplayHeadset()
            val savedNotif = prefsManager.loadNotificationControls()
            val savedKeepScreen = prefsManager.loadKeepScreenOn()
            val savedShake = prefsManager.loadShakeToSkip()
            val savedSleepTimer = prefsManager.loadSleepTimerMinutes()
            val savedSpinning = prefsManager.loadSpinningVinyl()
            val savedArtStyle = prefsManager.loadAlbumArtStyle()
            val savedCustomTheme = prefsManager.loadCustomThemeSettings()
            val savedThemeMode = prefsManager.loadAppThemeMode()
            val savedUseSystemNotif = prefsManager.loadUseSystemMediaNotification()
            val savedTopBar = prefsManager.loadShowTopBar()
            val savedBottomBar = prefsManager.loadShowBottomBar()
            val savedGauge = prefsManager.loadVolumeGaugeSettings()
            val savedSort = prefsManager.loadSongSortOption()

            val savedEq = prefsManager.loadEqualizer()
            val savedFavs = prefsManager.loadFavorites()
            val savedShuffle = prefsManager.loadLastShuffle()
            val savedRepeat = try {
                com.example.model.RepeatMode.valueOf(prefsManager.loadLastRepeat())
            } catch (t: Throwable) {
                com.example.model.RepeatMode.OFF
            }
            val savedAppVol = prefsManager.loadAppVolume()

            playerManager.restoreSavedSettings(
                equalizerState = savedEq,
                favorites = savedFavs,
                shuffle = savedShuffle,
                repeat = savedRepeat,
                appVolume = savedAppVol
            )

            // Restore playback speed and pitch
            val savedSpeed = prefsManager.loadPlaybackSpeed()
            val savedPitch = prefsManager.loadPlaybackPitch()
            playerManager.setPlaybackSpeed(savedSpeed)
            playerManager.setPlaybackPitch(savedPitch)

            // Restore spatial preferences with 8D auto-rotate off by default
            val restoredSpatial = prefsManager.loadSpatial(playerManager.state.value)
            playerManager.restoreSavedSettings(savedEq, savedFavs)
            playerManager.setAutoRotateSpeed(restoredSpatial.autoRotateSpeedSec)
            playerManager.setAutoRotateDirection(restoredSpatial.autoRotateDirection)
            playerManager.setStereoWidth(restoredSpatial.stereoWidth)
            playerManager.setVirtualizer(restoredSpatial.virtualizerEnabled, restoredSpatial.virtualizerStrength)
            playerManager.setBassBoost(restoredSpatial.bassBoostEnabled, restoredSpatial.bassBoostStrength)
            playerManager.setSpatialEnvironment(restoredSpatial.spatialEnvironment)
            playerManager.setReverbMaster(restoredSpatial.reverbMasterEnabled)
            playerManager.setReverbWetDryMix(restoredSpatial.reverbWetDryMix)
            playerManager.setReverbDecayTime(restoredSpatial.reverbDecayTime)
            playerManager.setDpsMaster(restoredSpatial.dpsEnabled)
            playerManager.setDpsProfile(restoredSpatial.dpsProfile)
            playerManager.setDpsBassBoost(restoredSpatial.dpsBassBoost)
            playerManager.setDpsClarity(restoredSpatial.dpsClarity)
            playerManager.setSoundstageDistance(restoredSpatial.soundstageDistance)
            playerManager.setHeadShadowEnabled(restoredSpatial.headShadowEnabled)
            playerManager.setBinauralWidener(restoredSpatial.binauralWidener)

            // Restore Stereo Delay settings
            playerManager.setDelayEnabled(restoredSpatial.delayEnabled)
            playerManager.setDelayTimeMs(restoredSpatial.delayTimeMs)
            playerManager.setDelayFeedbackPercent(restoredSpatial.delayFeedbackPercent)
            playerManager.setDelayMixPercent(restoredSpatial.delayMixPercent)

            // Auto rotate defaults to false on app launch per Request 5
            playerManager.setAutoRotateEnabled(false)

            withContext(Dispatchers.Main.immediate) {
                _hasStoragePermission.value = savedPerm
                _selectedTheme.value = savedTheme
                _currentThemePalette.value = savedPalette
                _edgeLightingSettings.value = savedEdge
                _isVisualizerEnabled.value = savedVisEnabled
                _selectedVisualizerEffectId.value = savedVisEffect
                _customVisualizerText.value = savedVisText
                _showVisualizerText.value = savedShowVisText
                _visualizerTextColorHex.value = savedVisColor
                _gaplessPlayback.value = savedGapless
                _crossfadeSec.value = savedCrossfade
                _autoplayHeadset.value = savedAutoplay
                _notificationControls.value = savedNotif
                _keepScreenOn.value = savedKeepScreen
                _shakeToSkip.value = savedShake
                _sleepTimerMinutes.value = savedSleepTimer
                _spinningVinyl.value = savedSpinning
                _albumArtStyle.value = savedArtStyle
                _customThemeSettings.value = savedCustomTheme
                _appThemeMode.value = savedThemeMode
                _useSystemMediaNotification.value = savedUseSystemNotif
                _showTopBar.value = true
                prefsManager.saveShowTopBar(true)
                _showBottomBar.value = savedBottomBar
                _volumeGaugeSettings.value = savedGauge
                _songSortOption.value = savedSort
            }
        }

        // Observe playback state: instantly dismiss custom volume HUD when paused or stopped
        viewModelScope.launch {
            playerManager.state.collect { state ->
                if (!state.isPlaying) {
                    _isSpeedometerVisible.value = false
                    speedometerHideJob?.cancel()
                    VolumeOverlayManager.getInstance(getApplication()).dismissImmediate()
                }
            }
        }

        // Combine raw scanned songs with Room metadata (custom titles, artists, custom/auto album art, play counts)
        viewModelScope.launch(Dispatchers.Default) {
            combine(_rawScannedSongs, songRepository.allMetadata) { scanned, metaMap ->
                if (metaMap.isEmpty()) return@combine scanned
                scanned.mapNotNull { song ->
                    val meta = metaMap[song.id]
                    if (meta?.isDeleted == true) {
                        null
                    } else if (meta != null) {
                        song.copy(
                            title = meta.customTitle?.ifBlank { song.title } ?: song.title,
                            artist = meta.customArtist?.ifBlank { song.artist } ?: song.artist,
                            customAlbumArtUri = meta.customAlbumArtUri ?: song.customAlbumArtUri,
                            playCount = meta.playCount
                        )
                    } else {
                        song
                    }
                }
            }.collect { merged ->
                withContext(Dispatchers.Main.immediate) {
                    _allSongs.value = merged
                    playerManager.setPlaylist(merged)
                }
            }
        }

        // Observe reactive Room DB songs flow: automatically updates UI when DB changes
        viewModelScope.launch {
            songRepository.allSongsFlow.collect { dbSongs ->
                withContext(Dispatchers.Main.immediate) {
                    _rawScannedSongs.value = dbSongs
                    _allSongs.value = dbSongs
                    _simpleSongs.value = dbSongs
                    playerManager.setPlaylist(dbSongs)
                }
            }
        }

        // Observe reactive Room DB favorites flow
        viewModelScope.launch {
            songRepository.favoriteIdsFlow.collect { favIds ->
                if (favIds.isNotEmpty() || playerManager.state.value.favoriteIds.isNotEmpty()) {
                    playerManager.setFavoriteIds(favIds)
                    prefsManager.saveFavorites(favIds)
                }
            }
        }

        // Real Elapsed Listening Time Tracker for 'Most Played':
        // - Immediate Trigger at 60 Seconds:
        //   While player.isPlaying is true, increment realPlaytimeSeconds every 1000ms.
        //   The EXACT moment realPlaytimeSeconds >= 60 AND hasCountedCurrentSession == false:
        //   Set hasCountedCurrentSession = true, immediately execute songRepository.incrementPlayCount(currentTrackId)
        //   in a NonCancellable coroutine so seeking/pausing/skipping cannot cancel the database commit.
        // - Support Repeat Mode & Replay:
        //   Detect track repetition / loop (via playSessionId change or track position rewind back to start in repeat mode).
        //   When track restarts for a fresh play, reset realPlaytimeSeconds = 0 and hasCountedCurrentSession = false.
        // - Track Change Cleanup:
        //   When switching to a different song, reset both realPlaytimeSeconds = 0 and hasCountedCurrentSession = false.
        var activeListeningSongId: Long? = null
        var activePlaySessionId: Long = 0L
        var realPlaytimeSeconds: Int = 0
        var hasCountedCurrentSession: Boolean = false
        var lastObservedPositionMs: Long = 0L
        var listeningTimerJob: Job? = null

        fun startListeningTimer(targetSongId: Long) {
            if (listeningTimerJob?.isActive == true) return
            listeningTimerJob = viewModelScope.launch {
                while (isActive) {
                    delay(1000L)
                    val currentState = playerManager.state.value
                    if (currentState.isPlaying && currentState.currentSong?.id == activeListeningSongId) {
                        realPlaytimeSeconds++
                        if (realPlaytimeSeconds >= 60 && !hasCountedCurrentSession) {
                            hasCountedCurrentSession = true
                            val qualifiedSongId = targetSongId
                            // Immediate trigger: commit to Room DB on NonCancellable IO coroutine
                            viewModelScope.launch(Dispatchers.IO + NonCancellable) {
                                songRepository.incrementPlayCount(qualifiedSongId)
                            }
                        }
                    } else if (!currentState.isPlaying) {
                        break
                    }
                }
            }
        }

        viewModelScope.launch {
            playerManager.state.collect { state ->
                val song = state.currentSong
                if (song == null) {
                    listeningTimerJob?.cancel()
                    listeningTimerJob = null
                    activeListeningSongId = null
                    activePlaySessionId = 0L
                    realPlaytimeSeconds = 0
                    hasCountedCurrentSession = false
                    lastObservedPositionMs = 0L
                } else {
                    val isDifferentSong = song.id != activeListeningSongId
                    val isSessionRestarted = state.playSessionId != activePlaySessionId
                    // Detect track repetition / loop: position dropped back to start while repeating
                    val isTrackLooped = lastObservedPositionMs > 8000L && state.currentPositionMs in 0L..1500L

                    if (isDifferentSong || isSessionRestarted || isTrackLooped) {
                        listeningTimerJob?.cancel()
                        listeningTimerJob = null
                        activeListeningSongId = song.id
                        activePlaySessionId = state.playSessionId
                        realPlaytimeSeconds = 0
                        hasCountedCurrentSession = false
                    }
                    lastObservedPositionMs = state.currentPositionMs

                    if (state.isPlaying) {
                        startListeningTimer(song.id)
                    } else {
                        listeningTimerJob?.cancel()
                        listeningTimerJob = null
                    }
                }
            }
        }

        // Background media scanning and cache loading strictly on Dispatchers.IO
        viewModelScope.launch(Dispatchers.IO) {
            val initial = songRepository.getInitialCachedSongsFast()
            if (initial.isNotEmpty()) {
                withContext(Dispatchers.Main.immediate) {
                    _allSongs.value = initial
                    _rawScannedSongs.value = initial
                    _simpleSongs.value = initial
                    playerManager.setPlaylist(initial)
                    ensureTrackLoaded(autoPlay = false)
                }
            }

            // Ensure physical sample audio files exist in app cache
            try {
                com.example.audio.SampleAudioGenerator.ensureSampleTracksExist(getApplication())
            } catch (_: Throwable) {}

            val ctx = getApplication<android.app.Application>()
            val audioPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                android.Manifest.permission.READ_MEDIA_AUDIO
            } else {
                android.Manifest.permission.READ_EXTERNAL_STORAGE
            }
            val hasPerm = androidx.core.content.ContextCompat.checkSelfPermission(ctx, audioPerm) == android.content.pm.PackageManager.PERMISSION_GRANTED
            _hasStoragePermission.value = hasPerm

            if (hasPerm) {
                withContext(Dispatchers.Main.immediate) {
                    _isScanning.value = true
                }
                try {
                    kotlinx.coroutines.withTimeoutOrNull(2000L) {
                        val fresh = songRepository.syncWithMediaStore(forceRescan = false)
                        if (fresh.isNotEmpty() && fresh != initial) {
                            withContext(Dispatchers.Main.immediate) {
                                _allSongs.value = fresh
                                _rawScannedSongs.value = fresh
                                _simpleSongs.value = fresh
                                playerManager.setPlaylist(fresh)
                                ensureTrackLoaded(autoPlay = false)
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.e("MusicViewModel", "Error in init scan: ${e.message}")
                } finally {
                    withContext(Dispatchers.Main.immediate) {
                        _isScanning.value = false
                    }
                }
            } else {
                withContext(Dispatchers.Main.immediate) {
                    _isScanning.value = false
                }
            }
        }

        // Start background auto-check for new songs (checks every 30s quietly on Dispatchers.IO)
        startBackgroundNewSongsCheck()
    }

    private var backgroundCheckJob: Job? = null

    private fun startBackgroundNewSongsCheck() {
        backgroundCheckJob?.cancel()
        backgroundCheckJob = viewModelScope.launch(Dispatchers.IO) {
            while (isActive) {
                delay(30_000) // check every 30s
                try {
                    val updated = songRepository.syncNewSongs()
                    if (updated.isNotEmpty() && updated.size != _allSongs.value.size) {
                        withContext(Dispatchers.Main.immediate) {
                            _allSongs.value = updated
                            _rawScannedSongs.value = updated
                            _simpleSongs.value = updated
                        }
                    }
                } catch (_: Exception) {}
            }
        }
    }

    fun onPermissionResult(granted: Boolean) {
        _hasStoragePermission.value = granted
        prefsManager.saveStoragePermission(granted)
        if (granted) {
            viewModelScope.launch(Dispatchers.IO) {
                withContext(Dispatchers.Main.immediate) {
                    _isScanning.value = true
                }
                try {
                    kotlinx.coroutines.withTimeoutOrNull(2500L) {
                        val fresh = songRepository.syncWithMediaStore(forceRescan = true)
                        if (fresh.isNotEmpty()) {
                            withContext(Dispatchers.Main.immediate) {
                                _allSongs.value = fresh
                                _rawScannedSongs.value = fresh
                                _simpleSongs.value = fresh
                                playerManager.setPlaylist(fresh)
                                ensureTrackLoaded(autoPlay = false)
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.e("MusicViewModel", "Error scanning after permission: ${e.message}")
                } finally {
                    withContext(Dispatchers.Main.immediate) {
                        _isScanning.value = false
                    }
                }
            }
        } else {
            _isScanning.value = false
        }
    }

    fun scanDeviceAudio(forceRescan: Boolean = true) {
        viewModelScope.launch(Dispatchers.IO) {
            if (forceRescan) {
                withContext(Dispatchers.Main.immediate) {
                    _isScanning.value = true
                }
            }
            try {
                kotlinx.coroutines.withTimeoutOrNull(2500L) {
                    val scanned = songRepository.syncWithMediaStore(forceRescan = forceRescan)
                    withContext(Dispatchers.Main.immediate) {
                        if (scanned.isNotEmpty()) {
                            _allSongs.value = scanned
                            _rawScannedSongs.value = scanned
                            _simpleSongs.value = scanned
                            playerManager.setPlaylist(scanned)
                            ensureTrackLoaded(autoPlay = false)
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("MusicViewModel", "Error in scanDeviceAudio: ${e.message}")
            } finally {
                if (forceRescan) {
                    withContext(Dispatchers.Main.immediate) {
                        _isScanning.value = false
                    }
                }
            }
        }
    }

    /**
     * Silent background sync triggered by MediaContentObserver or system events.
     * Incrementally queries only newly added files and updates Room DB without blocking UI.
     */
    fun syncNewSongsSilently() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val updated = songRepository.syncNewSongs()
                if (updated.isNotEmpty()) {
                    withContext(Dispatchers.Main.immediate) {
                        _allSongs.value = updated
                        _rawScannedSongs.value = updated
                        _simpleSongs.value = updated
                        playerManager.setPlaylist(updated)
                        ensureTrackLoaded(autoPlay = false)
                    }
                }
            } catch (t: Throwable) {
                Log.e("MusicViewModel", "Error in syncNewSongsSilently: ${t.message}")
            }
        }
    }

    /**
     * Manual rescan: clears local JSON & DB cache, triggers full MediaStore rescan, and repopulates UI.
     */
    fun rescanLibrary() {
        viewModelScope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main.immediate) {
                _isScanning.value = true
            }
            try {
                kotlinx.coroutines.withTimeoutOrNull(2500L) {
                    val fresh = songRepository.rescanLibrary()
                    withContext(Dispatchers.Main.immediate) {
                        if (fresh.isNotEmpty()) {
                            _allSongs.value = fresh
                            _rawScannedSongs.value = fresh
                            _simpleSongs.value = fresh
                            playerManager.setPlaylist(fresh)
                            ensureTrackLoaded(autoPlay = false)
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("MusicViewModel", "Error in rescanLibrary: ${e.message}")
            } finally {
                withContext(Dispatchers.Main.immediate) {
                    _isScanning.value = false
                }
            }
        }
    }

    /**
     * Programmatically sets floating player state and manages service lifecycle.
     */
    fun setFloatingPlayerEnabled(enabled: Boolean) {
        prefsManager.saveFloatingPlayerEnabled(enabled)
        val context = getApplication<android.app.Application>()
        if (enabled) {
            if (!com.example.audio.FloatingPlayerService.isAppInForeground || com.example.audio.FloatingPlayerService.isPreviewMode) {
                com.example.audio.FloatingPlayerService.start(context)
            }
        } else {
            com.example.audio.FloatingPlayerService.stop(context)
        }
    }

    fun renameSong(songId: Long, newTitle: String, newArtist: String) {
        viewModelScope.launch(Dispatchers.IO) {
            songRepository.renameSong(songId, newTitle, newArtist)
        }
    }

    fun deleteSong(songId: Long) {
        val target = _allSongs.value.find { it.id == songId }
        // 1. Remove cleanly and safely from AudioPlayerManager (stops/switches track without native MediaPlayer crash)
        playerManager.removeSong(songId)

        // 2. Instantly update UI lists (0ms) so the deleted item vanishes from view immediately
        _allSongs.update { list -> list.filter { it.id != songId } }
        _rawScannedSongs.update { list -> list.filter { it.id != songId } }
        _simpleSongs.update { list -> list.filter { it.id != songId } }

        // 3. Delete from Room DB, disk JSON cache, and device storage asynchronously on IO thread
        viewModelScope.launch(Dispatchers.IO) {
            try {
                songRepository.deleteSong(songId)
                if (target != null) {
                    if (target.path.isNotBlank()) {
                        try {
                            val file = java.io.File(target.path)
                            if (file.exists()) file.delete()
                        } catch (_: Throwable) {}
                    }
                    try {
                        if (target.uri != android.net.Uri.EMPTY) {
                            getApplication<Application>().contentResolver.delete(target.uri, null, null)
                        }
                    } catch (_: Throwable) {}
                }
            } catch (t: Throwable) {
                Log.e("MusicViewModel", "Error deleting song: ${t.message}")
            }
        }
    }

    fun setCustomAlbumArt(songId: Long, imageUri: android.net.Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val context = getApplication<Application>()
                val artDir = java.io.File(context.filesDir, "album_art").apply { mkdirs() }
                val targetFile = java.io.File(artDir, "custom_${songId}_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(imageUri)?.use { input ->
                    java.io.FileOutputStream(targetFile).use { output ->
                        input.copyTo(output)
                    }
                }
                val localUriString = android.net.Uri.fromFile(targetFile).toString()
                songRepository.setCustomAlbumArt(songId, localUriString)
            } catch (t: Throwable) {
                Log.e("MusicViewModel", "Failed to save custom album art: ${t.message}")
            }
        }
    }

    fun setActiveCategory(category: LibraryCategory) {
        _activeCategory.value = category
        _categoryEventId.value = System.currentTimeMillis()
        _selectedTab.value = AppTab.ALL_SONGS
        prefsManager.saveLastTab(AppTab.ALL_SONGS.name)
    }

    fun selectTab(tab: AppTab) {
        if (_selectedTab.value == AppTab.NOW_PLAYING && tab == AppTab.ALL_SONGS) {
            requestScrollToCurrentSong()
        }
        _selectedTab.value = tab
        prefsManager.saveLastTab(tab.name)
    }

    // --- Visualizer Controls (Request 7) ---
    fun toggleVisualizer() {
        val newEnabled = !_isVisualizerEnabled.value
        _isVisualizerEnabled.value = newEnabled
        prefsManager.saveVisualizerState(newEnabled, _selectedVisualizerEffectId.value)
    }

    fun selectVisualizerEffect(effectId: Int) {
        _selectedVisualizerEffectId.value = effectId
        prefsManager.saveVisualizerState(_isVisualizerEnabled.value, effectId)
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSongSortOption(option: SongSortOption) {
        _songSortOption.value = option
        prefsManager.saveSongSortOption(option)
    }

    fun playSong(song: Song) {
        val cloudSync = com.example.sync.CloudPartySyncManager.getInstance(getApplication())
        if (cloudSync.cloudState.value.isJoinedCloud) {
            cloudSync.sendPartyAction("SELECT_SONG", 0L, song.title)
            return
        }
        playerManager.playSong(song)
    }

    /**
     * Prepares first or last-played song into view if currently unassigned or upgrading from demo track to real track.
     */
    fun ensureTrackLoaded(autoPlay: Boolean = false) {
        if (playerManager.isPartyGuest() || playerManager.isPartyHost()) return
        val cloudSync = com.example.sync.CloudPartySyncManager.getInstance(getApplication())
        if (cloudSync.cloudState.value.isJoinedCloud || cloudSync.cloudState.value.isHostingCloud) return
        val localSync = com.example.sync.ListenTogetherSyncManager.getInstance(getApplication())
        if (localSync.sessionState.value.isConnectedToHost || localSync.sessionState.value.isHosting) return

        val songs = _allSongs.value
        if (songs.isEmpty()) return
        val lastSongId = prefsManager.loadLastPlayedSongId()
        val savedPos = prefsManager.loadLastPositionMs()
        val targetSong = songs.firstOrNull { it.id == lastSongId }
            ?: songs.firstOrNull { !it.isDemoTrack }
            ?: songs.first()

        val current = playerManager.state.value.currentSong
        if (current == null || (current.isDemoTrack && !targetSong.isDemoTrack)) {
            if (autoPlay) {
                playerManager.playSong(targetSong)
            } else {
                playerManager.loadSongSilently(targetSong, if (targetSong.id == lastSongId) savedPos else 0L)
            }
        }
    }

    fun playAllShuffled() {
        if (_allSongs.value.isNotEmpty()) {
            if (!playerManager.state.value.shuffleEnabled) {
                playerManager.toggleShuffle()
            }
            prefsManager.saveShuffle(true)
            val randomSong = _allSongs.value.random()
            playerManager.playSong(randomSong)
        }
    }

    fun togglePlayPause() {
        val cloudSync = com.example.sync.CloudPartySyncManager.getInstance(getApplication())
        if (cloudSync.cloudState.value.isJoinedCloud) {
            val isPlaying = cloudSync.cloudState.value.isHostPlaying || playerManager.state.value.isPlaying
            cloudSync.sendPartyAction(if (isPlaying) "PAUSE" else "PLAY")
            return
        }
        val localSync = com.example.sync.ListenTogetherSyncManager.getInstance(getApplication())
        if (localSync.sessionState.value.isConnectedToHost) {
            val isPlaying = localSync.sessionState.value.isHostPlaying || playerManager.state.value.isPlaying
            localSync.sendClientAction(if (isPlaying) "PAUSE" else "PLAY")
            return
        }
        playerManager.togglePlayPause()
    }

    fun seekTo(positionMs: Long) {
        val cloudSync = com.example.sync.CloudPartySyncManager.getInstance(getApplication())
        if (cloudSync.cloudState.value.isJoinedCloud) {
            cloudSync.sendPartyAction("SEEK", positionMs)
            return
        }
        val localSync = com.example.sync.ListenTogetherSyncManager.getInstance(getApplication())
        if (localSync.sessionState.value.isConnectedToHost) {
            localSync.sendClientAction("SEEK", positionMs)
            return
        }
        playerManager.seekTo(positionMs)
    }

    fun skipBackward10() {
        val current = playerManager.state.value.currentPositionMs
        val target = (current - 10000L).coerceAtLeast(0L)
        seekTo(target)
    }

    fun skipForward10() {
        val current = playerManager.state.value.currentPositionMs
        val duration = playerManager.state.value.durationMs
        val target = if (duration > 0) (current + 10000L).coerceAtMost(duration) else current + 10000L
        seekTo(target)
    }

    fun playNext() {
        val cloudSync = com.example.sync.CloudPartySyncManager.getInstance(getApplication())
        if (cloudSync.cloudState.value.isJoinedCloud) {
            cloudSync.sendPartyAction("NEXT")
            return
        }
        val localSync = com.example.sync.ListenTogetherSyncManager.getInstance(getApplication())
        if (localSync.sessionState.value.isConnectedToHost) {
            localSync.sendClientAction("NEXT")
            return
        }
        playerManager.playNext()
    }

    fun playPrevious() {
        val cloudSync = com.example.sync.CloudPartySyncManager.getInstance(getApplication())
        if (cloudSync.cloudState.value.isJoinedCloud) {
            cloudSync.sendPartyAction("PREV")
            return
        }
        val localSync = com.example.sync.ListenTogetherSyncManager.getInstance(getApplication())
        if (localSync.sessionState.value.isConnectedToHost) {
            localSync.sendClientAction("PREV")
            return
        }
        playerManager.playPrevious()
    }

    fun startFastForward() {
        playerManager.startFastForward()
    }

    fun stopFastForward() {
        playerManager.stopFastForward()
    }

    fun startRewind() {
        playerManager.startRewind()
    }

    fun stopRewind() {
        playerManager.stopRewind()
    }

    fun toggleShuffle() {
        playerManager.toggleShuffle()
        prefsManager.saveShuffle(playerManager.state.value.shuffleEnabled)
    }

    fun cycleRepeatMode() {
        playerManager.cycleRepeatMode()
        prefsManager.saveRepeat(playerManager.state.value.repeatMode.name)
    }

    fun setAppVolume(volume: Float) {
        playerManager.setAppVolume(volume)
        prefsManager.saveAppVolume(volume)
    }

    fun toggleFavorite(songId: Long): Boolean {
        val result = playerManager.toggleFavorite(songId)
        viewModelScope.launch(Dispatchers.IO) {
            songRepository.toggleFavorite(songId)
        }
        prefsManager.saveFavorites(playerManager.state.value.favoriteIds)
        return result
    }

    fun clearAllFavorites() {
        playerManager.clearAllFavorites()
        viewModelScope.launch(Dispatchers.IO) {
            songRepository.clearAllFavorites()
        }
        prefsManager.saveFavorites(emptySet())
    }

    // --- UI Theme & Edge Lighting ---

    fun selectThemePalette(palette: AppThemePalette) {
        _currentThemePalette.value = palette
        prefsManager.saveSelectedThemePaletteId(palette.id)
    }

    fun setTheme(theme: AppThemePreset) {
        val fixedTheme = com.example.model.AppNaturalTheme.BLUE
        _selectedTheme.value = fixedTheme
        prefsManager.saveTheme(fixedTheme)
        val mode = com.example.model.AppThemeMode.DARK_OLED
        _appThemeMode.value = mode
        prefsManager.saveAppThemeMode(mode)
        val newColorMap = com.example.model.MultiElementColorMap.fromThemePreset(fixedTheme, shuffle = false)
        _customThemeSettings.update { it.copy(themePreset = fixedTheme, colorMap = newColorMap) }
        prefsManager.saveCustomThemeSettings(_customThemeSettings.value)
        val matchingPalette = getPaletteForPreset(fixedTheme)
        selectThemePalette(matchingPalette)

        // Ensure notification player stays 100% color-synchronized with active theme
        if (com.example.audio.MediaPlaybackService.isServiceRunning) {
            com.example.audio.MediaPlaybackService.updateNotificationTheme(
                context = getApplication(),
                accentColor = fixedTheme.primaryColorInt
            )
        }
    }

    fun setCustomThemeEnabled(enabled: Boolean) {
        _customThemeSettings.update { it.copy(isEnabled = enabled) }
        prefsManager.saveCustomThemeSettings(_customThemeSettings.value)
    }

    fun shuffleColors() {
        val currentTheme = _customThemeSettings.value.themePreset
        val shuffledMap = com.example.model.MultiElementColorMap.fromThemePreset(currentTheme, shuffle = true)
        _customThemeSettings.update { it.copy(colorMap = shuffledMap) }
        prefsManager.saveCustomThemeSettings(_customThemeSettings.value)
    }

    fun resetThemeToDefault() {
        resetToDefaultTheme()
    }

    fun resetToDefaultTheme() {
        val defaultTheme = com.example.model.AppNaturalTheme.BLUE
        val defaultMap = com.example.model.MultiElementColorMap()
        _selectedTheme.value = defaultTheme
        prefsManager.saveTheme(defaultTheme)
        val mode = com.example.model.AppThemeMode.DARK_OLED
        _appThemeMode.value = mode
        prefsManager.saveAppThemeMode(mode)
        _customThemeSettings.update {
            it.copy(
                isEnabled = false,
                themePreset = defaultTheme,
                colorMap = defaultMap
            )
        }
        prefsManager.saveCustomThemeSettings(_customThemeSettings.value)
        val matchingPalette = getPaletteForPreset(defaultTheme)
        _currentThemePalette.value = matchingPalette
        prefsManager.saveSelectedThemePaletteId(matchingPalette.id)

        // Ensure notification player stays 100% color-synchronized with active theme
        if (com.example.audio.MediaPlaybackService.isServiceRunning) {
            com.example.audio.MediaPlaybackService.updateNotificationTheme(
                context = getApplication(),
                accentColor = defaultTheme.primaryColorInt
            )
        }
    }

    // --- Acoustic Environment Simplified Direct API ---
    fun setAcousticEnvironment(env: SpatialEnvironment) {
        playerManager.setAcousticEnvironment(env)
        prefsManager.saveSpatial(playerManager.state.value)
    }

    fun setReverbStrength(strength: Float) {
        playerManager.setReverbStrength(strength)
        prefsManager.saveSpatial(playerManager.state.value)
    }

    fun setEdgeLightingEnabled(enabled: Boolean) {
        _edgeLightingSettings.update { it.copy(isEnabled = enabled) }
        prefsManager.saveEdgeLighting(_edgeLightingSettings.value)
        if (MediaPlaybackService.isServiceRunning) {
            val activeTheme = prefsManager.loadTheme()
            MediaPlaybackService.updateNotificationTheme(getApplication<Application>(), activeTheme.primaryColorInt)
        }
    }

    fun setNotificationEdgeLightingEnabled(enabled: Boolean) {
        _edgeLightingSettings.update { it.copy(isNotificationBorderEnabled = enabled) }
        prefsManager.saveEdgeLighting(_edgeLightingSettings.value)
        if (MediaPlaybackService.isServiceRunning) {
            val activeTheme = prefsManager.loadTheme()
            MediaPlaybackService.updateNotificationTheme(getApplication<Application>(), activeTheme.primaryColorInt)
        }
    }

    fun setEdgeLightingShape(shape: com.example.model.EdgeLightingShape) {
        _edgeLightingSettings.update { it.copy(shape = shape) }
        prefsManager.saveEdgeLighting(_edgeLightingSettings.value)
    }

    fun setEdgeLightingStyle(style: EdgeLightingStyle) {
        _edgeLightingSettings.update { it.copy(style = style) }
        prefsManager.saveEdgeLighting(_edgeLightingSettings.value)
    }

    fun setEdgeLightingStrokeWidth(widthDp: Float) {
        _edgeLightingSettings.update { it.copy(strokeWidthDp = widthDp.coerceIn(8.0f, 18.0f)) }
        prefsManager.saveEdgeLighting(_edgeLightingSettings.value)
    }

    fun setEdgeLightingSpeed(speedSec: Float) {
        _edgeLightingSettings.update { it.copy(animationSpeedSec = speedSec.coerceIn(0.5f, 8f)) }
        prefsManager.saveEdgeLighting(_edgeLightingSettings.value)
    }

    fun setEdgeLightingCornerRadius(radiusDp: Float) {
        _edgeLightingSettings.update { it.copy(cornerRadiusDp = radiusDp.coerceIn(0f, 64f)) }
        prefsManager.saveEdgeLighting(_edgeLightingSettings.value)
    }

    fun setEdgeLightingMusicReactive(reactive: Boolean) {
        _edgeLightingSettings.update { it.copy(musicReactive = reactive) }
        prefsManager.saveEdgeLighting(_edgeLightingSettings.value)
    }

    // --- 13-Band DSP Equalizer ---

    fun setEqualizerEnabled(enabled: Boolean) {
        playerManager.setEqualizerEnabled(enabled)
        prefsManager.saveEqualizer(playerManager.state.value.equalizerState)
    }

    fun setEqualizerPreset(presetName: String) {
        playerManager.setEqualizerPreset(presetName)
        prefsManager.saveEqualizer(playerManager.state.value.equalizerState)
    }

    fun setEqualizerBandGain(bandIndex: Int, gainDb: Float) {
        playerManager.setEqualizerBandGain(bandIndex, gainDb)
        prefsManager.saveEqualizer(playerManager.state.value.equalizerState)
    }

    fun setEqualizerPreAmp(preAmpDb: Float) {
        playerManager.setEqualizerPreAmp(preAmpDb)
        prefsManager.saveEqualizer(playerManager.state.value.equalizerState)
    }

    fun setEqualizerBassPunch(punch: Float) {
        playerManager.setEqualizerBassPunch(punch)
        prefsManager.saveEqualizer(playerManager.state.value.equalizerState)
    }

    fun setEqualizerTrebleSparkle(sparkle: Float) {
        playerManager.setEqualizerTrebleSparkle(sparkle)
        prefsManager.saveEqualizer(playerManager.state.value.equalizerState)
    }

    // --- 3D Spatial & Auto-Rotate left to right ---

    fun setAutoRotateEnabled(enabled: Boolean) {
        playerManager.setAutoRotateEnabled(enabled)
        prefsManager.saveSpatial(playerManager.state.value)
    }

    fun setAutoRotateSpeed(speedSec: Float) {
        playerManager.setAutoRotateSpeed(speedSec)
        prefsManager.saveSpatial(playerManager.state.value)
    }

    fun setAutoRotateDirection(direction: AutoRotateDirection) {
        playerManager.setAutoRotateDirection(direction)
        prefsManager.saveSpatial(playerManager.state.value)
    }

    fun setStereoWidth(width: Float) {
        playerManager.setStereoWidth(width)
        prefsManager.saveSpatial(playerManager.state.value)
    }

    fun setManualPan(pan: Float) {
        playerManager.setManualPan(pan)
        prefsManager.saveSpatial(playerManager.state.value)
    }

    fun setVirtualizer(enabled: Boolean, strength: Int) {
        playerManager.setVirtualizer(enabled, strength)
        prefsManager.saveSpatial(playerManager.state.value)
    }

    fun setVirtualizerMaster(enabled: Boolean, strength: Int = playerManager.state.value.virtualizerStrength) {
        playerManager.setVirtualizerMaster(enabled, strength)
        prefsManager.saveSpatial(playerManager.state.value)
    }

    fun setVirtualizerStrength(strength: Int) {
        playerManager.setVirtualizerMaster(playerManager.state.value.virtualizerEnabled, strength)
        prefsManager.saveSpatial(playerManager.state.value)
    }

    fun setVirtualizerMode(mode: String) {
        playerManager.setVirtualizerMode(mode)
        prefsManager.saveSpatial(playerManager.state.value)
    }

    fun setReverbMaster(enabled: Boolean) {
        playerManager.setReverbMaster(enabled)
        prefsManager.saveSpatial(playerManager.state.value)
    }

    fun setReverbWetDryMix(mix: Float) {
        playerManager.setReverbWetDryMix(mix)
        prefsManager.saveSpatial(playerManager.state.value)
    }

    fun setReverbDecayTime(decay: Float) {
        playerManager.setReverbDecayTime(decay)
        prefsManager.saveSpatial(playerManager.state.value)
    }

    fun setReverbPreset(env: SpatialEnvironment) {
        playerManager.setReverbPreset(env)
        prefsManager.saveSpatial(playerManager.state.value)
    }

    fun setRotationSpeedMultiplier(multiplier: Float) {
        playerManager.setRotationSpeedMultiplier(multiplier)
        prefsManager.saveSpatial(playerManager.state.value)
    }

    fun setDpsMaster(enabled: Boolean) {
        playerManager.setDpsMaster(enabled)
        prefsManager.saveSpatial(playerManager.state.value)
    }

    fun setDpsProfile(profile: DpsProfile) {
        playerManager.setDpsProfile(profile)
        prefsManager.saveSpatial(playerManager.state.value)
    }

    fun setDpsBassBoost(bassBoost: Int) {
        playerManager.setDpsBassBoost(bassBoost)
        prefsManager.saveSpatial(playerManager.state.value)
    }

    fun setDpsClarity(clarity: Int) {
        playerManager.setDpsClarity(clarity)
        prefsManager.saveSpatial(playerManager.state.value)
    }

    fun toggleVirtualizer() {
        val next = !playerManager.state.value.virtualizerEnabled
        setVirtualizer(next, playerManager.state.value.virtualizerStrength)
    }

    fun setBassBoost(enabled: Boolean, strength: Int) {
        playerManager.setBassBoost(enabled, strength)
        prefsManager.saveSpatial(playerManager.state.value)
    }

    fun setSpatialEnvironment(env: SpatialEnvironment) {
        playerManager.setSpatialEnvironment(env)
        prefsManager.saveSpatial(playerManager.state.value)
    }

    fun setSoundstageDistance(distance: String) {
        playerManager.setSoundstageDistance(distance)
        prefsManager.saveSpatial(playerManager.state.value)
    }

    fun setElevation(elevation: String) {
        playerManager.setElevation(elevation)
        prefsManager.saveSpatial(playerManager.state.value)
    }

    fun setHeadShadow(enabled: Boolean) {
        playerManager.setHeadShadowEnabled(enabled)
        prefsManager.saveSpatial(playerManager.state.value)
    }

    fun setBinauralWidener(widener: Float) {
        playerManager.setBinauralWidener(widener)
        prefsManager.saveSpatial(playerManager.state.value)
    }

    // --- Stereo Delay / Echo Audio Effect Module ---

    fun setDelayEnabled(enabled: Boolean) {
        playerManager.setDelayEnabled(enabled)
        prefsManager.saveSpatial(playerManager.state.value)
    }

    fun setDelayTimeMs(timeMs: Int) {
        playerManager.setDelayTimeMs(timeMs)
        prefsManager.saveSpatial(playerManager.state.value)
    }

    fun setDelayFeedbackPercent(percent: Int) {
        playerManager.setDelayFeedbackPercent(percent)
        prefsManager.saveSpatial(playerManager.state.value)
    }

    fun setDelayMixPercent(percent: Int) {
        playerManager.setDelayMixPercent(percent)
        prefsManager.saveSpatial(playerManager.state.value)
    }

    fun resetAudioSettings() {
        playerManager.resetAudioSettings()
        prefsManager.saveEqualizer(playerManager.state.value.equalizerState)
        prefsManager.saveSpatial(playerManager.state.value)
    }

    fun resetSpatialEffects() {
        playerManager.resetSpatialEffects()
        prefsManager.saveSpatial(playerManager.state.value)
    }

    fun saveAllSettingsNow() {
        prefsManager.saveTheme(_selectedTheme.value)
        prefsManager.saveEdgeLighting(_edgeLightingSettings.value)
        prefsManager.saveEqualizer(playerManager.state.value.equalizerState)
        prefsManager.saveSpatial(playerManager.state.value)
        prefsManager.saveFavorites(playerManager.state.value.favoriteIds)
        prefsManager.saveLastTab(_selectedTab.value.name)
        val pState = playerManager.state.value
        prefsManager.saveLastPlayback(
            songId = pState.currentSong?.id,
            positionMs = pState.currentPositionMs,
            isDemo = pState.currentSong?.isDemoTrack ?: false,
            shuffle = pState.shuffleEnabled,
            repeatModeName = pState.repeatMode.name
        )
        prefsManager.saveVisualizerState(_isVisualizerEnabled.value, _selectedVisualizerEffectId.value)
        prefsManager.saveCustomVisualizerText(_customVisualizerText.value)
        prefsManager.saveAppVolume(playerManager.state.value.appVolume)
        prefsManager.saveShuffle(playerManager.state.value.shuffleEnabled)
        prefsManager.saveRepeat(playerManager.state.value.repeatMode.name)
        prefsManager.saveShowVisualizerText(_showVisualizerText.value)
        prefsManager.saveVisualizerTextColor(_visualizerTextColorHex.value)
        prefsManager.saveGaplessPlayback(_gaplessPlayback.value)
        prefsManager.saveCrossfadeSec(_crossfadeSec.value)
        prefsManager.saveAutoplayHeadset(_autoplayHeadset.value)
        prefsManager.saveNotificationControls(_notificationControls.value)
        prefsManager.saveKeepScreenOn(_keepScreenOn.value)
        prefsManager.saveShakeToSkip(_shakeToSkip.value)
        prefsManager.saveSleepTimerMinutes(_sleepTimerMinutes.value)
    }

    // Custom Visualizer Branding Text (Request 6)
    fun updateCustomVisualizerText(text: String) {
        val sanitized = text.trim().take(10).ifBlank { SettingsPreferencesManager.DEFAULT_VISUALIZER_TEXT }
        prefsManager.saveCustomVisualizerText(sanitized)
        _customVisualizerText.value = sanitized
    }

    fun resetCustomVisualizerText() {
        val defaultText = SettingsPreferencesManager.DEFAULT_VISUALIZER_TEXT
        prefsManager.saveCustomVisualizerText(defaultText)
        _customVisualizerText.value = defaultText
    }

    // Additional Settings Controls
    fun setShowVisualizerText(show: Boolean) {
        _showVisualizerText.value = show
        prefsManager.saveShowVisualizerText(show)
    }

    fun setVisualizerTextColor(colorHex: Long) {
        _visualizerTextColorHex.value = colorHex
        prefsManager.saveVisualizerTextColor(colorHex)
    }

    fun setGaplessPlayback(enabled: Boolean) {
        _gaplessPlayback.value = enabled
        prefsManager.saveGaplessPlayback(enabled)
    }

    fun setCrossfadeSec(sec: Int) {
        _crossfadeSec.value = sec
        prefsManager.saveCrossfadeSec(sec)
    }

    fun setAutoplayHeadset(enabled: Boolean) {
        _autoplayHeadset.value = enabled
        prefsManager.saveAutoplayHeadset(enabled)
    }

    fun setNotificationControls(enabled: Boolean) {
        _notificationControls.value = enabled
        prefsManager.saveNotificationControls(enabled)
    }

    fun setKeepScreenOn(enabled: Boolean) {
        _keepScreenOn.value = enabled
        prefsManager.saveKeepScreenOn(enabled)
    }

    fun setShakeToSkip(enabled: Boolean) {
        _shakeToSkip.value = enabled
        prefsManager.saveShakeToSkip(enabled)
    }

    fun setSleepTimerMinutes(minutes: Int) {
        _sleepTimerMinutes.value = minutes
        prefsManager.saveSleepTimerMinutes(minutes)
    }

    fun setRandomRotationEnabled(enabled: Boolean) {
        playerManager.setRandomRotationEnabled(enabled)
    }

    fun setPlaybackSpeed(speed: Float) {
        playerManager.setPlaybackSpeed(speed)
        prefsManager.savePlaybackSpeed(speed)
    }

    fun setPlaybackPitch(pitch: Float) {
        playerManager.setPlaybackPitch(pitch)
        prefsManager.savePlaybackPitch(pitch)
    }

    fun setAlbumArtStyle(style: String) {
        _albumArtStyle.value = style
        prefsManager.saveAlbumArtStyle(style)
    }

    fun setSpinningVinyl(enabled: Boolean) {
        _spinningVinyl.value = enabled
        prefsManager.saveSpinningVinyl(enabled)
    }

    fun setCustomThemeSettings(settings: CustomThemeSettings) {
        _customThemeSettings.value = settings
        if (settings.isEnabled) {
            _selectedTheme.value = settings.themePreset
            prefsManager.saveTheme(settings.themePreset)
            if (com.example.audio.MediaPlaybackService.isServiceRunning) {
                com.example.audio.MediaPlaybackService.updateNotificationTheme(
                    context = getApplication(),
                    accentColor = settings.themePreset.primaryColorInt
                )
            }
        }
        prefsManager.saveCustomThemeSettings(settings)
    }

    fun resetAllSettings() {
        prefsManager.resetAllSettings()
        playerManager.resetAudioSettings()
        _selectedTheme.value = com.example.model.AppNaturalTheme.BLUE
        val defaultPalette = getPaletteForPreset(com.example.model.AppNaturalTheme.BLUE)
        _currentThemePalette.value = defaultPalette
        prefsManager.saveSelectedThemePaletteId(defaultPalette.id)
        _appThemeMode.value = com.example.model.AppThemeMode.DARK_OLED
        prefsManager.saveAppThemeMode(com.example.model.AppThemeMode.DARK_OLED)
        if (com.example.audio.MediaPlaybackService.isServiceRunning) {
            com.example.audio.MediaPlaybackService.updateNotificationTheme(
                context = getApplication(),
                accentColor = com.example.model.AppNaturalTheme.BLUE.primaryColorInt
            )
        }
        _edgeLightingSettings.value = EdgeLightingSettings()
        _isVisualizerEnabled.value = true
        _selectedVisualizerEffectId.value = 1
        _customVisualizerText.value = SettingsPreferencesManager.DEFAULT_VISUALIZER_TEXT
        _showVisualizerText.value = true
        _visualizerTextColorHex.value = 0xFF00E5FF
        _gaplessPlayback.value = true
        _crossfadeSec.value = 0
        _autoplayHeadset.value = false
        _notificationControls.value = true
        _keepScreenOn.value = false
        _shakeToSkip.value = false
        _sleepTimerMinutes.value = 0
    }

    override fun onCleared() {
        super.onCleared()
        saveAllSettingsNow()
        if (!playerManager.state.value.isPlaying) {
            playerManager.release()
        }
    }
}
