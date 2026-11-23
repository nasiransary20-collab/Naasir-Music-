package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.content.IntentSender
import android.content.res.Configuration
import android.media.AudioManager
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioPlayerManager
import com.example.audio.AudioScanner
import com.example.audio.MediaPlaybackService
import com.example.audio.PlayerState
import com.example.audio.SampleAudioGenerator
import com.example.data.DeviceDeleteResult
import com.example.data.SongRepository
import com.example.database.AppDatabase
import com.example.model.AppNaturalTheme
import com.example.model.AppTextEditSettings
import com.example.model.AppThemeMode
import com.example.model.AppThemePalette
import com.example.model.AutoRotateDirection
import com.example.model.CategoryIndex
import com.example.model.CustomThemeSettings
import com.example.model.DEFAULT_PALETTE
import com.example.model.DpsProfile
import com.example.model.EdgeLightingSettings
import com.example.model.EdgeLightingShape
import com.example.model.EdgeLightingStyle
import com.example.model.LibraryCategory
import com.example.model.MultiElementColorMap
import com.example.model.Naasir3dPreset
import com.example.model.RepeatMode
import com.example.model.ReverbPreset
import com.example.model.Song
import com.example.model.SongSortOption
import com.example.model.SpatialEnvironment
import com.example.model.VolumeGaugeSettings
import com.example.model.getPaletteForPreset
import com.example.storage.SettingsPreferencesManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Collections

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
    val selectedTheme: AppNaturalTheme = AppNaturalTheme.WHITE,
    val currentThemePalette: AppThemePalette = DEFAULT_PALETTE,
    val edgeLightingSettings: EdgeLightingSettings = EdgeLightingSettings(),
    val isVisualizerEnabled: Boolean = true,
    val selectedVisualizerEffectId: Int = 1,
    val customVisualizerText: String = SettingsPreferencesManager.DEFAULT_VISUALIZER_TEXT,
    val showVisualizerText: Boolean = true,
    val visualizerTextColorHex: Long = 0xFF00E5FFL,
    val gaplessPlayback: Boolean = true,
    val crossfadeSec: Int = 0,
    val autoplayHeadset: Boolean = true,
    val notificationControls: Boolean = true,
    val keepScreenOn: Boolean = false,
    val shakeToSkip: Boolean = false,
    val sleepTimerMinutes: Int = 0,
    val spinningVinyl: Boolean = false,
    val albumArtStyle: String = "Classic Cover",
    val customThemeSettings: CustomThemeSettings = CustomThemeSettings(),
    val appThemeMode: AppThemeMode = AppThemeMode.LIGHT_WHITE,
    val useSystemMediaNotification: Boolean = true,
    val isDrawerOpen: Boolean = false,
    val greenHiveVisualizationEnabled: Boolean = false,
    val greenHiveVisualizationStyle: Int = 0,
    val appTextEditSettings: AppTextEditSettings = AppTextEditSettings()
)

class MusicViewModel(application: Application) : AndroidViewModel(application) {

    data class PendingDeletePrompt(
        val requestId: Long,
        val intentSender: IntentSender,
        val songTitle: String
    )

    private data class PendingDeleteContext(
        val song: Song,
        val resolvedUri: Uri,
        val wasPlayingTarget: Boolean,
        val requiresRetryDelete: Boolean
    )

    private val appDb = AppDatabase.getDatabase(application)
    private val prefsManager = SettingsPreferencesManager(application)
    private val songRepository = SongRepository(
        dao = appDb.songMetadataDao(),
        songDao = appDb.songDao(),
        favoriteDao = appDb.favoriteDao(),
        playlistDao = appDb.playlistDao(),
        context = application
    )
    private val playerManager = AudioPlayerManager.getInstance(application)
    private val audioManager = application.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val activeDeleteSongIds: MutableSet<Long> = Collections.synchronizedSet(mutableSetOf())
    private var pendingDeleteContext: PendingDeleteContext? = null

    private val _pendingDeletePrompt = MutableStateFlow<PendingDeletePrompt?>(null)
    val pendingDeletePrompt: StateFlow<PendingDeletePrompt?> = _pendingDeletePrompt.asStateFlow()

    private val _songs = MutableStateFlow<List<Song>>(songRepository.getInitialCachedSongsFast())
    private val _searchQuery = MutableStateFlow("")
    private val _isScanning = MutableStateFlow(false)
    private val _selectedTab = MutableStateFlow(AppTab.ALL_SONGS)
    private val _activeCategory = MutableStateFlow(LibraryCategory.SONGS)
    private val _categoryEventId = MutableStateFlow(0L)
    private val _hasStoragePermission = MutableStateFlow(prefsManager.loadStoragePermission())

    private val _appThemeMode = MutableStateFlow(prefsManager.loadAppThemeMode())
    val appThemeMode: StateFlow<AppThemeMode> = _appThemeMode.asStateFlow()

    private val _selectedTheme = MutableStateFlow(resolveTheme(_appThemeMode.value, application))
    private val _customThemeSettings = MutableStateFlow(prefsManager.loadCustomThemeSettings())
    private val _currentThemePalette = MutableStateFlow(getPaletteForPreset(_selectedTheme.value))
    val currentThemePalette: StateFlow<AppThemePalette> = _currentThemePalette.asStateFlow()

    private val _edgeLightingSettings = MutableStateFlow(prefsManager.loadEdgeLighting())
    private val _isVisualizerEnabled = MutableStateFlow(prefsManager.loadVisualizerEnabled())
    private val _selectedVisualizerEffectId = MutableStateFlow(prefsManager.loadVisualizerEffectId())
    private val _customVisualizerText = MutableStateFlow(prefsManager.loadCustomVisualizerText())
    private val _showVisualizerText = MutableStateFlow(prefsManager.loadShowVisualizerText())
    private val _visualizerTextColorHex = MutableStateFlow(prefsManager.loadVisualizerTextColor())
    private val _gaplessPlayback = MutableStateFlow(prefsManager.loadGaplessPlayback())
    private val _crossfadeSec = MutableStateFlow(prefsManager.loadCrossfadeSec())
    private val _autoplayHeadset = MutableStateFlow(prefsManager.loadAutoplayHeadset())
    private val _notificationControls = MutableStateFlow(prefsManager.loadNotificationControls())
    private val _useSystemMediaNotification = MutableStateFlow(prefsManager.loadUseSystemMediaNotification())
    val useSystemMediaNotification: StateFlow<Boolean> = _useSystemMediaNotification.asStateFlow()
    private val _keepScreenOn = MutableStateFlow(prefsManager.loadKeepScreenOn())
    private val _shakeToSkip = MutableStateFlow(prefsManager.loadShakeToSkip())
    private val _sleepTimerMinutes = MutableStateFlow(prefsManager.loadSleepTimerMinutes())
    private val _spinningVinyl = MutableStateFlow(prefsManager.loadSpinningVinyl())
    private val _albumArtStyle = MutableStateFlow(prefsManager.loadAlbumArtStyle())
    private val _isDrawerOpen = MutableStateFlow(false)
    val isDrawerOpen: StateFlow<Boolean> = _isDrawerOpen.asStateFlow()

    private val _songSortOption = MutableStateFlow(prefsManager.loadSongSortOption())
    val songSortOption: StateFlow<SongSortOption> = _songSortOption.asStateFlow()

    private val _showTopBar = MutableStateFlow(prefsManager.loadShowTopBar())
    val showTopBar: StateFlow<Boolean> = _showTopBar.asStateFlow()

    private val _showBottomBar = MutableStateFlow(prefsManager.loadShowBottomBar())
    val showBottomBar: StateFlow<Boolean> = _showBottomBar.asStateFlow()

    private val _isSeekBarWavy = MutableStateFlow(prefsManager.loadSeekBarWavy())
    val isSeekBarWavy: StateFlow<Boolean> = _isSeekBarWavy.asStateFlow()

    private val _greenHiveVisualizationEnabled = MutableStateFlow(prefsManager.loadGreenHiveVisualizationEnabled())
    private val _greenHiveVisualizationStyle = MutableStateFlow(prefsManager.loadGreenHiveVisualizationStyle())
    private val _appTextEditSettings = MutableStateFlow(prefsManager.loadAppTextEditSettings())

    private val _scrollToCurrentSongTrigger = MutableStateFlow(0L)
    val scrollToCurrentSongTrigger: StateFlow<Long> = _scrollToCurrentSongTrigger.asStateFlow()

    private val _volumeLevel = MutableStateFlow(getCurrentSystemVolumeFraction())
    val volumeLevel: StateFlow<Float> = _volumeLevel.asStateFlow()

    private val _isSpeedometerVisible = MutableStateFlow(false)
    val isSpeedometerVisible: StateFlow<Boolean> = _isSpeedometerVisible.asStateFlow()

    private val _volumeGaugeSettings = MutableStateFlow(prefsManager.loadVolumeGaugeSettings())
    val volumeGaugeSettings: StateFlow<VolumeGaugeSettings> = _volumeGaugeSettings.asStateFlow()

    private var speedometerHideJob: Job? = null
    private var backgroundCheckJob: Job? = null
    private var sleepTimerJob: Job? = null

    private data class SongsAndFilter(
        val songs: List<Song>,
        val query: String,
        val isScanning: Boolean,
        val hasStoragePermission: Boolean
    )

    private data class NavState(
        val selectedTab: AppTab,
        val activeCategory: LibraryCategory,
        val categoryEventId: Long,
        val isDrawerOpen: Boolean
    )

    private data class VisualThemeBundle(
        val selectedTheme: AppNaturalTheme,
        val palette: AppThemePalette,
        val customThemeSettings: CustomThemeSettings,
        val appThemeMode: AppThemeMode,
        val edgeLightingSettings: EdgeLightingSettings,
        val isVisualizerEnabled: Boolean,
        val selectedVisualizerEffectId: Int,
        val customVisualizerText: String,
        val showVisualizerText: Boolean,
        val visualizerTextColorHex: Long,
        val greenHiveVizEnabled: Boolean,
        val greenHiveVizStyle: Int,
        val appTextEditSettings: AppTextEditSettings
    )

    private data class PlaybackPrefsBundle(
        val gaplessPlayback: Boolean,
        val crossfadeSec: Int,
        val autoplayHeadset: Boolean,
        val notificationControls: Boolean,
        val useSystemMediaNotification: Boolean,
        val keepScreenOn: Boolean,
        val shakeToSkip: Boolean,
        val sleepTimerMinutes: Int,
        val spinningVinyl: Boolean,
        val albumArtStyle: String
    )

    private val songsAndFilterFlow: Flow<SongsAndFilter> = combine(
        _songs,
        _searchQuery,
        _isScanning,
        _hasStoragePermission
    ) { songs, query, isScanning, hasPermission ->
        SongsAndFilter(songs, query, isScanning, hasPermission)
    }

    private val libraryDataFlow: Flow<Pair<SongsAndFilter, List<Song>>> = combine(
        songsAndFilterFlow,
        songRepository.allMetadata
    ) { saf, metaList ->
        val metaMap = metaList.associateBy { it.songId }
        val patchedSongs = saf.songs
            .filter { song -> metaMap[song.id]?.isDeleted != true }
            .map { song ->
                val meta = metaMap[song.id]
                if (meta != null) {
                    song.copy(
                        title = meta.customTitle?.takeIf { it.isNotBlank() } ?: song.title,
                        artist = meta.customArtist?.takeIf { it.isNotBlank() } ?: song.artist,
                        customAlbumArtUri = meta.customAlbumArtUri ?: song.customAlbumArtUri,
                        playCount = maxOf(song.playCount, meta.playCount)
                    )
                } else {
                    song
                }
            }
        val filtered = if (saf.query.isBlank()) {
            patchedSongs
        } else {
            val q = saf.query.trim().lowercase()
            patchedSongs.filter {
                it.title.lowercase().contains(q) ||
                    it.artist.lowercase().contains(q) ||
                    it.album.lowercase().contains(q)
            }
        }
        saf.copy(songs = patchedSongs) to filtered
    }

    val sortedSongs: StateFlow<List<Song>> = combine(
        libraryDataFlow,
        _songSortOption
    ) { (_, filtered), sortOpt ->
        sortSongList(filtered, sortOpt)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val playbackPrefFlow: Flow<PlaybackPrefsBundle> = combine(
        combine(_gaplessPlayback, _crossfadeSec, _autoplayHeadset, _notificationControls, _useSystemMediaNotification) { g, c, a, n, u ->
            arrayOf(g, c, a, n, u)
        },
        combine(_keepScreenOn, _shakeToSkip, _sleepTimerMinutes, _spinningVinyl, _albumArtStyle) { k, sh, sl, sp, al ->
            arrayOf(k, sh, sl, sp, al)
        }
    ) { arr1, arr2 ->
        PlaybackPrefsBundle(
            gaplessPlayback = arr1[0] as Boolean,
            crossfadeSec = arr1[1] as Int,
            autoplayHeadset = arr1[2] as Boolean,
            notificationControls = arr1[3] as Boolean,
            useSystemMediaNotification = arr1[4] as Boolean,
            keepScreenOn = arr2[0] as Boolean,
            shakeToSkip = arr2[1] as Boolean,
            sleepTimerMinutes = arr2[2] as Int,
            spinningVinyl = arr2[3] as Boolean,
            albumArtStyle = arr2[4] as String
        )
    }

    private val extraSettingsFlow: Flow<VisualThemeBundle> = combine(
        combine(_selectedTheme, _currentThemePalette, _customThemeSettings, _appThemeMode, _edgeLightingSettings) { th, pal, cus, mode, edge ->
            arrayOf(th, pal, cus, mode, edge)
        },
        combine(
            _isVisualizerEnabled,
            _selectedVisualizerEffectId,
            _customVisualizerText,
            _showVisualizerText,
            _visualizerTextColorHex,
            _greenHiveVisualizationEnabled,
            _greenHiveVisualizationStyle,
            _appTextEditSettings
        ) { arr ->
            arr
        }
    ) { a, b ->
        VisualThemeBundle(
            selectedTheme = a[0] as AppNaturalTheme,
            palette = a[1] as AppThemePalette,
            customThemeSettings = a[2] as CustomThemeSettings,
            appThemeMode = a[3] as AppThemeMode,
            edgeLightingSettings = a[4] as EdgeLightingSettings,
            isVisualizerEnabled = b[0] as Boolean,
            selectedVisualizerEffectId = b[1] as Int,
            customVisualizerText = b[2] as String,
            showVisualizerText = b[3] as Boolean,
            visualizerTextColorHex = b[4] as Long,
            greenHiveVizEnabled = b[5] as Boolean,
            greenHiveVizStyle = b[6] as Int,
            appTextEditSettings = b[7] as AppTextEditSettings
        )
    }

    private val navStateFlow: Flow<NavState> = combine(
        _selectedTab,
        _activeCategory,
        _categoryEventId,
        _isDrawerOpen
    ) { tab, cat, eventId, drawer ->
        NavState(tab, cat, eventId, drawer)
    }

    val uiState: StateFlow<MusicUiState> = combine(
        libraryDataFlow,
        navStateFlow,
        playerManager.state,
        extraSettingsFlow,
        playbackPrefFlow
    ) { (saf, filtered), nav, pState, visual, pPrefs ->
        val categoryIdx = buildCategoryIndex(saf.songs)
        val favSet = pState.favoriteIds
        MusicUiState(
            songs = saf.songs,
            simpleSongs = saf.songs.filter { it.isDemoTrack },
            filteredSongs = filtered,
            categoryIndex = categoryIdx,
            searchQuery = saf.query,
            isScanning = saf.isScanning,
            selectedTab = nav.selectedTab,
            activeCategory = nav.activeCategory,
            categoryEventId = nav.categoryEventId,
            playerState = pState,
            hasStoragePermission = saf.hasStoragePermission,
            selectedTheme = visual.selectedTheme,
            currentThemePalette = visual.palette,
            edgeLightingSettings = visual.edgeLightingSettings,
            isVisualizerEnabled = visual.isVisualizerEnabled,
            selectedVisualizerEffectId = visual.selectedVisualizerEffectId,
            customVisualizerText = visual.customVisualizerText,
            showVisualizerText = visual.showVisualizerText,
            visualizerTextColorHex = visual.visualizerTextColorHex,
            gaplessPlayback = pPrefs.gaplessPlayback,
            crossfadeSec = pPrefs.crossfadeSec,
            autoplayHeadset = pPrefs.autoplayHeadset,
            notificationControls = pPrefs.notificationControls,
            keepScreenOn = pPrefs.keepScreenOn,
            shakeToSkip = pPrefs.shakeToSkip,
            sleepTimerMinutes = pPrefs.sleepTimerMinutes,
            spinningVinyl = pPrefs.spinningVinyl,
            albumArtStyle = pPrefs.albumArtStyle,
            customThemeSettings = visual.customThemeSettings,
            appThemeMode = visual.appThemeMode,
            useSystemMediaNotification = pPrefs.useSystemMediaNotification,
            isDrawerOpen = nav.isDrawerOpen,
            greenHiveVisualizationEnabled = visual.greenHiveVizEnabled,
            greenHiveVisualizationStyle = visual.greenHiveVizStyle,
            appTextEditSettings = visual.appTextEditSettings
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, MusicUiState())

    init {
        restoreSavedPlayerState()
        loadInitialSongs()
        startBackgroundNewSongsCheck()
    }

    private fun resolveTheme(mode: AppThemeMode, app: Application): AppNaturalTheme {
        return when (mode) {
            AppThemeMode.DARK_OLED -> AppNaturalTheme.DARK
            AppThemeMode.LIGHT_WHITE -> AppNaturalTheme.WHITE
            AppThemeMode.SYSTEM_DEFAULT -> {
                val nightFlags = app.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                if (nightFlags == Configuration.UI_MODE_NIGHT_YES) AppNaturalTheme.DARK else AppNaturalTheme.WHITE
            }
        }
    }

    private fun restoreSavedPlayerState() {
        val loadedEq = prefsManager.loadEqualizer()
        val loadedFavs = prefsManager.loadFavorites()
        val loadedShuffle = prefsManager.loadLastShuffle()
        val loadedRepeat = try {
            RepeatMode.valueOf(prefsManager.loadLastRepeat())
        } catch (_: Throwable) {
            RepeatMode.OFF
        }
        val loadedVol = prefsManager.loadAppVolume()
        playerManager.restoreSavedSettings(
            equalizerState = loadedEq,
            favorites = loadedFavs,
            shuffle = loadedShuffle,
            repeat = loadedRepeat,
            appVolume = loadedVol
        )
        playerManager.setPlaybackSpeed(prefsManager.loadPlaybackSpeed())
        playerManager.setPlaybackPitch(prefsManager.loadPlaybackPitch())
        playerManager.warmUpEngine()
    }

    private fun loadInitialSongs() {
        viewModelScope.launch(Dispatchers.IO) {
            val cached = songRepository.getCachedSongs()
            if (cached.isNotEmpty()) {
                _songs.value = cached
                playerManager.setPlaylist(cached)
            } else if (_hasStoragePermission.value) {
                scanDeviceAudio(forceRescan = false)
            } else {
                val demo = SampleAudioGenerator.getDemoSongs(getApplication())
                if (demo.isNotEmpty()) {
                    _songs.value = demo
                    playerManager.setPlaylist(demo)
                }
            }
        }
    }

    private fun startBackgroundNewSongsCheck() {
        backgroundCheckJob?.cancel()
        backgroundCheckJob = viewModelScope.launch(Dispatchers.IO) {
            while (isActive) {
                delay(45_000L)
                if (_hasStoragePermission.value && !hasActiveDeleteConsent()) {
                    try {
                        val updated = songRepository.syncNewSongs()
                        if (updated != _songs.value && (updated.isNotEmpty() || _songs.value.isNotEmpty())) {
                            _songs.value = updated
                            playerManager.setPlaylist(updated)
                        }
                    } catch (_: Throwable) {}
                }
            }
        }
    }

    fun hasActiveDeleteConsent(): Boolean {
        return pendingDeleteContext != null || _pendingDeletePrompt.value != null || activeDeleteSongIds.isNotEmpty()
    }

    private fun buildCategoryIndex(songs: List<Song>): CategoryIndex {
        val artistsMap = songs.groupBy { it.artist.ifBlank { "Unknown Artist" } }
        val albumsMap = songs.groupBy { it.album.ifBlank { "Local Music" } }
        val foldersMap = songs.groupBy { it.folder.ifBlank { "Music" } }
        val genresMap = songs.groupBy { it.genre.ifBlank { "Unknown Genre" } }
        val albumArtistsMap = songs.groupBy { it.albumArtist.ifBlank { "Unknown Artist" } }
        val composersMap = songs.groupBy { it.composer.ifBlank { "Unknown Composer" } }
        val mostPlayed = songs.filter { it.playCount > 0 }.sortedByDescending { it.playCount }

        return CategoryIndex(
            artistsList = artistsMap.entries.sortedBy { it.key.lowercase() }.map { it.key to it.value },
            albumsList = albumsMap.entries.sortedBy { it.key.lowercase() }.map { it.key to it.value },
            foldersList = foldersMap.entries.sortedBy { it.key.lowercase() }.map { it.key to it.value },
            genresList = genresMap.entries.sortedBy { it.key.lowercase() }.map { it.key to it.value },
            albumArtistsList = albumArtistsMap.entries.sortedBy { it.key.lowercase() }.map { it.key to it.value },
            composersList = composersMap.entries.sortedBy { it.key.lowercase() }.map { it.key to it.value },
            mostPlayedList = mostPlayed,
            artistSongsMap = artistsMap,
            albumSongsMap = albumsMap,
            folderSongsMap = foldersMap,
            genreSongsMap = genresMap
        )
    }

    private fun sortSongList(list: List<Song>, option: SongSortOption): List<Song> {
        return when (option) {
            SongSortOption.DATE_ADDED_DESC -> list.sortedByDescending { it.dateAdded }
            SongSortOption.MOST_PLAYED -> list.sortedByDescending { it.playCount }
            SongSortOption.TITLE_A_TO_Z -> list.sortedBy { it.title.lowercase() }
            SongSortOption.TITLE_Z_TO_A -> list.sortedByDescending { it.title.lowercase() }
            SongSortOption.DURATION_LONGEST_FIRST -> list.sortedByDescending { it.durationMs }
            SongSortOption.ARTIST_NAME -> list.sortedBy { it.artist.lowercase() }
        }
    }

    fun getCurrentSystemVolumeFraction(): Float {
        return try {
            val cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            (cur.toFloat() / max.toFloat()).coerceIn(0f, 1f)
        } catch (_: Throwable) {
            0.5f
        }
    }

    fun onPermissionResult(granted: Boolean) {
        _hasStoragePermission.value = granted
        prefsManager.saveStoragePermission(granted)
        if (granted) {
            scanDeviceAudio(forceRescan = false)
        }
    }

    fun scanDeviceAudio(forceRescan: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            _isScanning.value = true
            try {
                val synced = songRepository.syncWithMediaStore(forceFullScan = forceRescan)
                val finalSongs = if (synced.isEmpty()) {
                    SampleAudioGenerator.getDemoSongs(getApplication())
                } else {
                    synced
                }
                _songs.value = finalSongs
                playerManager.setPlaylist(finalSongs)
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun syncNewSongsSilently() {
        if (!_hasStoragePermission.value || hasActiveDeleteConsent()) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val updated = songRepository.syncNewSongs()
                _songs.value = updated
                playerManager.setPlaylist(updated)
            } catch (_: Throwable) {}
        }
    }

    fun rescanLibrary() = scanDeviceAudio(forceRescan = true)

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun setActiveCategory(category: LibraryCategory) {
        _activeCategory.value = category
        _categoryEventId.value = System.currentTimeMillis()
    }

    fun openDrawer() {
        _isDrawerOpen.value = true
    }

    fun closeDrawer() {
        _isDrawerOpen.value = false
    }

    fun setDrawerOpen(open: Boolean) {
        _isDrawerOpen.value = open
    }

    fun requestScrollToCurrentSong() {
        _scrollToCurrentSongTrigger.value = System.currentTimeMillis()
    }

    fun setSongSortOption(option: SongSortOption) {
        _songSortOption.value = option
        prefsManager.saveSongSortOption(option)
    }

    fun playSong(song: Song) {
        playerManager.playSong(song, autoPlay = true)
        viewModelScope.launch(Dispatchers.IO) {
            try {
                songRepository.recordSongPlayed(song.id)
            } catch (_: Throwable) {}
        }
    }

    fun ensureTrackLoaded(autoPlay: Boolean = false) {
        val cur = playerManager.state.value.currentSong ?: _songs.value.firstOrNull() ?: return
        if (playerManager.state.value.currentSong == null) {
            playerManager.loadSongSilently(cur, 0L)
        } else if (autoPlay) {
            playerManager.play()
        }
    }

    fun togglePlayPause() = playerManager.togglePlayPause()
    fun playNext() = playerManager.playNext()
    fun playPrevious() = playerManager.playPrevious()
    fun seekTo(positionMs: Long) = playerManager.seekTo(positionMs)
    fun skipForward10() {
        val pos = playerManager.state.value.currentPositionMs
        val dur = playerManager.state.value.durationMs
        playerManager.seekTo((pos + 10_000L).coerceAtMost(dur))
    }
    fun skipBackward10() {
        val pos = playerManager.state.value.currentPositionMs
        playerManager.seekTo((pos - 10_000L).coerceAtLeast(0L))
    }
    fun toggleShuffle() = playerManager.toggleShuffle()
    fun cycleRepeatMode() = playerManager.cycleRepeatMode()
    fun startFastForward() = playerManager.startFastForward()
    fun stopFastForward() = playerManager.stopFastForward()
    fun startRewind() = playerManager.startRewind()
    fun stopRewind() = playerManager.stopRewind()

    fun playAllShuffled() {
        val list = sortedSongs.value.ifEmpty { _songs.value }
        if (list.isEmpty()) return
        if (!playerManager.state.value.shuffleEnabled) {
            playerManager.toggleShuffle()
        }
        playerManager.playSong(list.random(), autoPlay = true)
    }

    fun toggleFavorite(songId: Long): Boolean {
        val res = playerManager.toggleFavorite(songId)
        viewModelScope.launch(Dispatchers.IO) {
            try {
                songRepository.toggleFavorite(songId)
            } catch (_: Throwable) {}
        }
        return res
    }

    fun clearAllFavorites() {
        playerManager.clearAllFavorites()
        viewModelScope.launch(Dispatchers.IO) {
            try {
                songRepository.clearAllFavorites()
            } catch (_: Throwable) {}
        }
    }

    fun renameSong(songId: Long, newTitle: String, newArtist: String) {
        viewModelScope.launch(Dispatchers.IO) {
            songRepository.renameSong(songId, newTitle, newArtist)
            _songs.value = _songs.value.map {
                if (it.id == songId) it.copy(title = newTitle, artist = newArtist) else it
            }
        }
    }

    fun setCustomAlbumArt(songId: Long, uri: Uri) {
        val str = uri.toString()
        viewModelScope.launch(Dispatchers.IO) {
            songRepository.setCustomAlbumArt(songId, str)
            _songs.value = _songs.value.map {
                if (it.id == songId) it.copy(customAlbumArtUri = str) else it
            }
            if (playerManager.state.value.currentSong?.id == songId) {
                playerManager.updateCurrentSongAlbumArt(str)
            }
        }
    }

    fun deleteSong(songId: Long) {
        if (!activeDeleteSongIds.add(songId)) return
        viewModelScope.launch {
            try {
                val targetSong = _songs.value.find { it.id == songId }
                    ?: playerManager.state.value.currentSong?.takeIf { it.id == songId }
                    ?: return@launch

                val wasPlayingTarget = playerManager.releaseMediaPlayerIfHolding(songId)

                when (val result = withContext(Dispatchers.IO) { songRepository.deleteSongFromDevice(targetSong) }) {
                    is DeviceDeleteResult.Deleted -> {
                        completeSongDeletion(
                            songId = songId,
                            songTitle = targetSong.title,
                            wasPlayingTarget = wasPlayingTarget
                        )
                    }
                    is DeviceDeleteResult.RequiresUserConsent -> {
                        pendingDeleteContext = PendingDeleteContext(
                            song = targetSong,
                            resolvedUri = result.resolvedUri,
                            wasPlayingTarget = wasPlayingTarget,
                            requiresRetryDelete = result.requiresRetryDelete
                        )
                        _pendingDeletePrompt.value = PendingDeletePrompt(
                            requestId = System.currentTimeMillis(),
                            intentSender = result.intentSender,
                            songTitle = result.songTitle
                        )
                    }
                    is DeviceDeleteResult.Failed -> {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(getApplication(), result.message, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            } catch (t: Throwable) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        getApplication(),
                        t.message ?: "Unable to delete song from device",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } finally {
                activeDeleteSongIds.remove(songId)
            }
        }
    }

    fun consumePendingDeletePrompt() {
        _pendingDeletePrompt.value = null
    }

    fun onDeleteConsentResult(granted: Boolean, failureReason: String? = null) {
        val ctx = pendingDeleteContext ?: return
        pendingDeleteContext = null
        _pendingDeletePrompt.value = null

        if (!granted) {
            val msg = failureReason ?: "Permission denied to delete ${ctx.song.title}"
            Toast.makeText(getApplication(), msg, Toast.LENGTH_SHORT).show()
            return
        }

        viewModelScope.launch {
            activeDeleteSongIds.add(ctx.song.id)
            try {
                val outcome = withContext(Dispatchers.IO) {
                    if (ctx.requiresRetryDelete) {
                        songRepository.retryDeleteAfterConsent(ctx.song, ctx.resolvedUri)
                    } else {
                        songRepository.cleanupAfterSystemDelete(ctx.song)
                        DeviceDeleteResult.Deleted
                    }
                }
                when (outcome) {
                    is DeviceDeleteResult.Deleted -> {
                        completeSongDeletion(
                            songId = ctx.song.id,
                            songTitle = ctx.song.title,
                            wasPlayingTarget = ctx.wasPlayingTarget
                        )
                    }
                    is DeviceDeleteResult.Failed -> {
                        Toast.makeText(getApplication(), outcome.message, Toast.LENGTH_SHORT).show()
                    }
                    is DeviceDeleteResult.RequiresUserConsent -> {
                        Toast.makeText(getApplication(), "Additional consent required to delete", Toast.LENGTH_SHORT).show()
                    }
                }
            } finally {
                activeDeleteSongIds.remove(ctx.song.id)
            }
        }
    }

    private suspend fun completeSongDeletion(songId: Long, songTitle: String, wasPlayingTarget: Boolean) {
        withContext(Dispatchers.IO) {
            songRepository.finalizeSongDeletionFromDb(songId)
        }
        _songs.value = _songs.value.filter { it.id != songId }
        playerManager.removeSong(songId, autoAdvanceIfWasPlaying = wasPlayingTarget)
        withContext(Dispatchers.Main) {
            Toast.makeText(getApplication(), "Deleted \"$songTitle\"", Toast.LENGTH_SHORT).show()
        }
    }

    fun isMusicPlaying(): Boolean = playerManager.state.value.isPlaying
    fun isPartyGuest(): Boolean = playerManager.isPartyGuest()
    fun isPartyHost(): Boolean = playerManager.isPartyHost()

    // --- Theme & Visual Controls ---
    fun setTheme(theme: AppNaturalTheme) {
        _selectedTheme.value = theme
        _currentThemePalette.value = getPaletteForPreset(theme)
        prefsManager.saveTheme(theme)
        MediaPlaybackService.updateNotificationTheme(getApplication(), theme.primaryColorInt)
    }

    fun setAppThemeMode(mode: AppThemeMode) {
        _appThemeMode.value = mode
        prefsManager.saveAppThemeMode(mode)
        setTheme(resolveTheme(mode, getApplication()))
    }

    fun selectThemePalette(palette: AppThemePalette) {
        _currentThemePalette.value = palette
        prefsManager.saveSelectedThemePaletteId(palette.id)
    }

    fun setCustomThemeSettings(settings: CustomThemeSettings) {
        _customThemeSettings.value = settings
        prefsManager.saveCustomThemeSettings(settings)
    }

    fun setCustomThemeEnabled(enabled: Boolean) {
        setCustomThemeSettings(_customThemeSettings.value.copy(isEnabled = enabled))
    }

    fun shuffleColors() {
        val current = _customThemeSettings.value
        val shuffledMap = MultiElementColorMap.fromThemePreset(_selectedTheme.value, shuffle = true)
        setCustomThemeSettings(current.copy(isEnabled = true, colorMap = shuffledMap))
    }

    fun resetThemeToDefault() {
        val def = CustomThemeSettings()
        setCustomThemeSettings(def)
        setTheme(AppNaturalTheme.WHITE)
    }

    fun resetToDefaultTheme() = resetThemeToDefault()

    // --- Edge Lighting & Visualizer ---
    fun setEdgeLightingEnabled(enabled: Boolean) {
        val updated = _edgeLightingSettings.value.copy(isEnabled = enabled)
        _edgeLightingSettings.value = updated
        prefsManager.saveEdgeLighting(updated)
    }

    fun setNotificationEdgeLightingEnabled(enabled: Boolean) {
        val updated = _edgeLightingSettings.value.copy(isNotificationBorderEnabled = enabled)
        _edgeLightingSettings.value = updated
        prefsManager.saveNotificationEdgeLightingEnabled(enabled)
        prefsManager.saveEdgeLighting(updated)
    }

    fun setEdgeLightingStyle(style: EdgeLightingStyle) {
        val updated = _edgeLightingSettings.value.copy(style = style)
        _edgeLightingSettings.value = updated
        prefsManager.saveEdgeLighting(updated)
    }

    fun setEdgeLightingShape(shape: EdgeLightingShape) {
        val updated = _edgeLightingSettings.value.copy(shape = shape)
        _edgeLightingSettings.value = updated
        prefsManager.saveEdgeLighting(updated)
    }

    fun setEdgeLightingSpeed(speed: Float) {
        val updated = _edgeLightingSettings.value.copy(animationSpeedSec = speed)
        _edgeLightingSettings.value = updated
        prefsManager.saveEdgeLighting(updated)
    }

    fun setEdgeLightingStrokeWidth(width: Float) {
        val updated = _edgeLightingSettings.value.copy(strokeWidthDp = width)
        _edgeLightingSettings.value = updated
        prefsManager.saveEdgeLighting(updated)
    }

    fun setEdgeLightingCornerRadius(radius: Float) {
        val updated = _edgeLightingSettings.value.copy(cornerRadiusDp = radius)
        _edgeLightingSettings.value = updated
        prefsManager.saveEdgeLighting(updated)
    }

    fun setEdgeLightingMusicReactive(reactive: Boolean) {
        val updated = _edgeLightingSettings.value.copy(musicReactive = reactive)
        _edgeLightingSettings.value = updated
        prefsManager.saveEdgeLighting(updated)
    }

    fun toggleVisualizer() {
        val newVal = !_isVisualizerEnabled.value
        _isVisualizerEnabled.value = newVal
        prefsManager.saveVisualizerState(newVal, _selectedVisualizerEffectId.value)
    }

    fun selectVisualizerEffect(effectId: Int) {
        _selectedVisualizerEffectId.value = effectId
        prefsManager.saveVisualizerState(_isVisualizerEnabled.value, effectId)
    }

    fun updateCustomVisualizerText(text: String) {
        val clean = text.ifBlank { SettingsPreferencesManager.DEFAULT_VISUALIZER_TEXT }
        _customVisualizerText.value = clean
        prefsManager.saveCustomVisualizerText(clean)
    }

    fun resetCustomVisualizerText() = updateCustomVisualizerText(SettingsPreferencesManager.DEFAULT_VISUALIZER_TEXT)

    fun setShowVisualizerText(show: Boolean) {
        _showVisualizerText.value = show
        prefsManager.saveShowVisualizerText(show)
    }

    fun setVisualizerTextColor(colorHex: Long) {
        _visualizerTextColorHex.value = colorHex
        prefsManager.saveVisualizerTextColor(colorHex)
    }

    fun setGreenHiveVisualizationEnabled(enabled: Boolean) {
        _greenHiveVisualizationEnabled.value = enabled
        prefsManager.saveGreenHiveVisualizationEnabled(enabled)
    }

    fun setGreenHiveVisualizationStyle(styleIndex: Int) {
        val clamped = styleIndex.coerceIn(0, 4)
        _greenHiveVisualizationStyle.value = clamped
        prefsManager.saveGreenHiveVisualizationStyle(clamped)
    }

    fun updateAppTextEditSettings(settings: AppTextEditSettings) {
        _appTextEditSettings.value = settings
        prefsManager.saveAppTextEditSettings(settings)
    }

    fun resetAppTextEditSettings() {
        val defaults = AppTextEditSettings()
        _appTextEditSettings.value = defaults
        prefsManager.saveAppTextEditSettings(defaults)
    }

    // --- Volume Gauge ---
    fun setVolumeGaugeSettings(settings: VolumeGaugeSettings) {
        _volumeGaugeSettings.value = settings
        prefsManager.saveVolumeGaugeSettings(settings)
    }

    fun onVolumeKeyChanged(isUp: Boolean): Boolean {
        val stepFrac = (_volumeGaugeSettings.value.stepSizePercent.toFloat() / 100f).coerceIn(0.01f, 0.25f)
        val delta = if (isUp) stepFrac else -stepFrac
        val newFrac = (_volumeLevel.value + delta).coerceIn(0f, 1f)
        onVolumeGaugeScrub(newFrac)
        triggerSpeedometerVolumeDisplay(newFrac)
        return true
    }

    fun onVolumeGaugeScrub(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        _volumeLevel.value = clamped
        try {
            val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val target = (clamped * max).toInt().coerceIn(0, max)
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        } catch (_: Throwable) {}
    }

    fun triggerSpeedometerVolumeDisplay(fraction: Float) {
        _volumeLevel.value = fraction.coerceIn(0f, 1f)
        _isSpeedometerVisible.value = true
        scheduleSpeedometerAutoHide()
    }

    fun holdSpeedometerVisible() {
        speedometerHideJob?.cancel()
        _isSpeedometerVisible.value = true
    }

    fun releaseSpeedometerTouch() {
        scheduleSpeedometerAutoHide()
    }

    private fun scheduleSpeedometerAutoHide() {
        speedometerHideJob?.cancel()
        speedometerHideJob = viewModelScope.launch {
            val delayMs = (_volumeGaugeSettings.value.autoDismissDelaySec * 1000L).toLong().coerceIn(800L, 10_000L)
            delay(delayMs)
            _isSpeedometerVisible.value = false
        }
    }

    // --- UI Toggles ---
    fun setShowTopBar(show: Boolean) {
        _showTopBar.value = show
        prefsManager.saveShowTopBar(show)
    }

    fun setShowBottomBar(show: Boolean) {
        _showBottomBar.value = show
        prefsManager.saveShowBottomBar(show)
    }

    fun setSeekBarWavy(wavy: Boolean) {
        _isSeekBarWavy.value = wavy
        prefsManager.saveSeekBarWavy(wavy)
    }

    fun setAlbumArtStyle(style: String) {
        _albumArtStyle.value = style
        prefsManager.saveAlbumArtStyle(style)
    }

    fun setSpinningVinyl(spinning: Boolean) {
        _spinningVinyl.value = spinning
        prefsManager.saveSpinningVinyl(spinning)
    }

    fun setFloatingPlayerEnabled(enabled: Boolean) {
        prefsManager.saveFloatingPlayerEnabled(enabled)
    }

    // --- Playback Preferences ---
    fun setAppVolume(vol: Float) {
        playerManager.setAppVolume(vol)
        prefsManager.saveAppVolume(vol)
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

    fun setUseSystemMediaNotification(enabled: Boolean) {
        _useSystemMediaNotification.value = enabled
        prefsManager.saveUseSystemMediaNotification(enabled)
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
        sleepTimerJob?.cancel()
        if (minutes > 0) {
            sleepTimerJob = viewModelScope.launch {
                delay(minutes * 60_000L)
                playerManager.pause()
                _sleepTimerMinutes.value = 0
                prefsManager.saveSleepTimerMinutes(0)
            }
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        playerManager.setPlaybackSpeed(speed)
        prefsManager.savePlaybackSpeed(speed)
    }

    fun setPlaybackPitch(pitch: Float) {
        playerManager.setPlaybackPitch(pitch)
        prefsManager.savePlaybackPitch(pitch)
    }

    // --- Equalizer & Spatial DSP Delegates ---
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

    fun setAutoRotateEnabled(enabled: Boolean) = playerManager.setAutoRotateEnabled(enabled)
    fun setAutoRotateSpeed(speed: Float) = playerManager.setAutoRotateSpeed(speed)
    fun setRotationSpeedMultiplier(mult: Float) = playerManager.setRotationSpeedMultiplier(mult)
    fun setAutoRotateDirection(dir: AutoRotateDirection) = playerManager.setAutoRotateDirection(dir)
    fun setRandomRotationEnabled(enabled: Boolean) = playerManager.setRandomRotationEnabled(enabled)
    fun setStereoWidth(width: Float) = playerManager.setStereoWidth(width)
    fun setManualPan(pan: Float) = playerManager.setManualPan(pan)

    fun setVirtualizer(enabled: Boolean, strength: Int) = playerManager.setVirtualizer(enabled, strength)
    fun setVirtualizerMaster(enabled: Boolean, strength: Int = playerManager.state.value.virtualizerStrength) =
        playerManager.setVirtualizerMaster(enabled, strength)
    fun setVirtualizerStrength(strength: Int) = playerManager.setVirtualizer(playerManager.state.value.virtualizerEnabled, strength)
    fun setVirtualizerMode(mode: String) = playerManager.setVirtualizerMode(mode)
    fun toggleVirtualizer() = playerManager.toggleVirtualizer()

    fun setBassBoost(enabled: Boolean, strength: Int) = playerManager.setBassBoost(enabled, strength)
    fun setSpatialEnvironment(env: SpatialEnvironment) = playerManager.setSpatialEnvironment(env)
    fun setAcousticEnvironment(env: SpatialEnvironment) = playerManager.setAcousticEnvironment(env)
    fun setReverbMaster(enabled: Boolean) = playerManager.setReverbMaster(enabled)
    fun setReverbWetDryMix(mix: Float) = playerManager.setReverbWetDryMix(mix)
    fun setReverbDecayTime(decay: Float) = playerManager.setReverbDecayTime(decay)
    fun setReverbStrength(strength: Float) = playerManager.setReverbStrength(strength)
    fun setReverbPreset(env: SpatialEnvironment) = playerManager.setReverbPreset(env)
    fun setReverbPreset(preset: ReverbPreset) = playerManager.setReverbPreset(preset)

    fun setDpsMaster(enabled: Boolean) = playerManager.setDpsMaster(enabled)
    fun setDpsProfile(profile: DpsProfile) = playerManager.setDpsProfile(profile)
    fun setDpsBassBoost(boostPercent: Int) = playerManager.setDpsBassBoost(boostPercent)
    fun setDpsClarity(clarityPercent: Int) = playerManager.setDpsClarity(clarityPercent)

    fun setSoundstageDistance(distance: String) = playerManager.setSoundstageDistance(distance)
    fun setElevation(elevation: String) = playerManager.setElevation(elevation)
    fun setHeadShadow(enabled: Boolean) = playerManager.setHeadShadowEnabled(enabled)
    fun setBinauralWidener(widener: Float) = playerManager.setBinauralWidener(widener)

    fun setDelayEnabled(enabled: Boolean) = playerManager.setDelayEnabled(enabled)
    fun setDelayTimeMs(timeMs: Int) = playerManager.setDelayTimeMs(timeMs)
    fun setDelayFeedbackPercent(percent: Int) = playerManager.setDelayFeedbackPercent(percent)
    fun setDelayMixPercent(percent: Int) = playerManager.setDelayMixPercent(percent)

    fun setNaasir3dEnabled(enabled: Boolean) = playerManager.setNaasir3dEnabled(enabled)
    fun setNaasir3dPreset(preset: Naasir3dPreset) = playerManager.setNaasir3dPreset(preset)
    fun setNaasir3dDamp(value: Float) = playerManager.setNaasir3dDamp(value)
    fun setNaasir3dFilter(value: Float) = playerManager.setNaasir3dFilter(value)
    fun setNaasir3dFade(value: Float) = playerManager.setNaasir3dFade(value)
    fun setNaasir3dPreDelay(value: Float) = playerManager.setNaasir3dPreDelay(value)
    fun setNaasir3dPreDelayMix(value: Float) = playerManager.setNaasir3dPreDelayMix(value)
    fun setNaasir3dSize(value: Float) = playerManager.setNaasir3dSize(value)
    fun setNaasir3dMix(value: Float) = playerManager.setNaasir3dMix(value)
    fun saveNaasir3dSettings() = prefsManager.saveSpatial(playerManager.state.value)
    fun resetNaasir3dDefaults() = playerManager.resetNaasir3dDefaults()

    fun setDvcEnabled(enabled: Boolean) = playerManager.setDvcEnabled(enabled)
    fun setDvcHeadroomDb(headroomDb: Float) = playerManager.setDvcHeadroomDb(headroomDb)
    fun set64BitAudioEngineEnabled(enabled: Boolean) = playerManager.set64BitAudioEngineEnabled(enabled)
    fun setAaudioEngineEnabled(enabled: Boolean) = playerManager.setAaudioEngineEnabled(enabled)
    fun setBypassMixer(bypass: Boolean) = playerManager.setBypassMixer(bypass)
    fun setAaudioBufferMultiplier(multiplier: Int) = playerManager.setAaudioBufferMultiplier(multiplier)
    fun setOboeExclusiveMode(enabled: Boolean) = playerManager.setOboeExclusiveMode(enabled)
    fun setBitPerfectOutput(enabled: Boolean) = playerManager.setBitPerfectOutput(enabled)

    fun resetSpatialEffects() = playerManager.resetSpatialEffects()
    fun resetAudioSettings() = playerManager.resetAudioSettings()
    fun saveAllSettingsNow() = prefsManager.saveSpatial(playerManager.state.value)
    fun resetAllSettings() {
        prefsManager.resetAllSettings()
        resetAudioSettings()
        resetThemeToDefault()
        resetAppTextEditSettings()
    }

    override fun onCleared() {
        super.onCleared()
        backgroundCheckJob?.cancel()
        speedometerHideJob?.cancel()
        sleepTimerJob?.cancel()
    }
}
