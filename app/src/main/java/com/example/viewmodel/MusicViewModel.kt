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
import com.example.audio.DualDeckState
import com.example.audio.DualPlayerDeckController
import com.example.audio.MediaPlaybackService
import com.example.audio.OrbitTelemetry
import com.example.audio.PlaybackProgress
import com.example.audio.PlayerState
import com.example.audio.SampleAudioGenerator
import com.example.data.DeviceDeleteResult
import com.example.data.SongRepository
import com.example.database.AppDatabase
import com.example.model.AcousticSpace
import com.example.model.AppButtonStyleSettings
import com.example.model.EqPreset
import com.example.model.NavPillSettings
import com.example.model.OrbitalWaveSettings
import com.example.model.AppNaturalTheme
import com.example.model.AppTextEditSettings
import com.example.model.AppThemeMode
import com.example.model.AppThemePalette
import com.example.model.AutoRotateDirection
import com.example.model.ButtonStylePreset
import com.example.model.CategoryIndex
import com.example.model.CustomThemeSettings
import com.example.model.DEFAULT_PALETTE
import com.example.model.EdgeLightingSettings
import com.example.model.EdgeLightingShape
import com.example.model.EdgeLightingStyle
import com.example.model.LibraryCategory
import com.example.model.MultiElementColorMap
import com.example.model.RepeatMode
import com.example.model.Song
import com.example.model.SongSortOption
import com.example.model.VolumeGaugeSettings
import com.example.model.VolumeGaugeTheme
import com.example.model.getPaletteForPreset
import com.example.storage.SettingsPreferencesManager
import com.example.ui.components.ClickAnimationStyle
import com.example.util.SongLanguage
import com.example.util.SongLanguageClassifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Collections

private const val MAX_SEARCH_RESULTS = 300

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
    val playbackQueue: List<Song> = emptyList(),
    val categoryIndex: CategoryIndex = CategoryIndex(),
    val searchQuery: String = "",
    val isScanning: Boolean = false,
    val isLoadingLibrary: Boolean = false,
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
    val albumArtStyle: String = "Green Hive",
    val customThemeSettings: CustomThemeSettings = CustomThemeSettings(),
    val appThemeMode: AppThemeMode = AppThemeMode.LIGHT_WHITE,
    val useSystemMediaNotification: Boolean = true,
    val isDrawerOpen: Boolean = false,
    val greenHiveVisualizationEnabled: Boolean = false,
    val greenHiveVisualizationStyle: Int = 0,
    val appTextEditSettings: AppTextEditSettings = AppTextEditSettings(),
    val appButtonStyleSettings: AppButtonStyleSettings = AppButtonStyleSettings(),
    val springBounceEnabled: Boolean = true,
    val clickAnimationStyle: ClickAnimationStyle = ClickAnimationStyle.SPRING_BOUNCE,
    val orbitalWaveSettings: OrbitalWaveSettings = OrbitalWaveSettings(),
    val navPillSettings: NavPillSettings = NavPillSettings()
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
    private val dualDeckController = DualPlayerDeckController(application, playerManager, prefsManager)
    val dualDeckState: StateFlow<DualDeckState> = dualDeckController.state
    private val audioManager: AudioManager by lazy {
        application.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }

    private val activeDeleteSongIds: MutableSet<Long> = Collections.synchronizedSet(mutableSetOf())
    private var pendingDeleteContext: PendingDeleteContext? = null

    private val _pendingDeletePrompt = MutableStateFlow<PendingDeletePrompt?>(null)
    val pendingDeletePrompt: StateFlow<PendingDeletePrompt?> = _pendingDeletePrompt.asStateFlow()

    private val _songs = MutableStateFlow<List<Song>>(emptyList())
    @Volatile
    private var isCustomQueueActive: Boolean = false
    @Volatile
    private var hasRestoredLastPlayback: Boolean = false
    private val _searchQuery = MutableStateFlow("")
    private val _isScanning = MutableStateFlow(false)
    private val _isLoadingLibrary = MutableStateFlow(true)
    private val _selectedTab = MutableStateFlow(AppTab.ALL_SONGS)
    private val _activeCategory = MutableStateFlow(LibraryCategory.SONGS)
    private val _categoryEventId = MutableStateFlow(0L)
    private val _hasStoragePermission = MutableStateFlow(
        AudioScanner.hasAudioReadPermission(application).also { prefsManager.saveStoragePermission(it) }
    )

    private val _appThemeMode = MutableStateFlow(prefsManager.loadAppThemeMode())
    val appThemeMode: StateFlow<AppThemeMode> = _appThemeMode.asStateFlow()

    private val _selectedTheme = MutableStateFlow(resolveTheme(_appThemeMode.value, application))
    val selectedThemeFlow: StateFlow<AppNaturalTheme> = _selectedTheme.asStateFlow()
    val playbackProgress: StateFlow<PlaybackProgress> = playerManager.progressState
    val orbitTelemetry: StateFlow<OrbitTelemetry> = playerManager.orbitTelemetry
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
    private val _appButtonStyleSettings = MutableStateFlow(prefsManager.loadAppButtonStyleSettings())
    private val _springBounceEnabled = MutableStateFlow(prefsManager.loadSpringBounceEnabled())
    private val _clickAnimationStyle = MutableStateFlow(prefsManager.loadClickAnimationStyle())
    private val _orbitalWaveSettings = MutableStateFlow(prefsManager.loadOrbitalWaveSettings())
    private val _navPillSettings = MutableStateFlow(prefsManager.loadNavPillSettings())
    private val _songLanguageOverrides = MutableStateFlow<Map<Long, String>>(emptyMap())

    private val _scrollToCurrentSongTrigger = MutableStateFlow(0L)
    val scrollToCurrentSongTrigger: StateFlow<Long> = _scrollToCurrentSongTrigger.asStateFlow()

    private val _volumeLevel = MutableStateFlow(getCurrentSystemVolumeFraction())
    val volumeLevel: StateFlow<Float> = _volumeLevel.asStateFlow()

    private val _isSpeedometerVisible = MutableStateFlow(false)
    val isSpeedometerVisible: StateFlow<Boolean> = _isSpeedometerVisible.asStateFlow()

    private val _volumeGaugeSettings = MutableStateFlow(prefsManager.loadVolumeGaugeSettings())
    val volumeGaugeSettings: StateFlow<VolumeGaugeSettings> = _volumeGaugeSettings.asStateFlow()

    private var speedometerHideJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var silentSyncJob: Job? = null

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
        val isDrawerOpen: Boolean,
        val searchQuery: String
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
        val appTextEditSettings: AppTextEditSettings,
        val appButtonStyleSettings: AppButtonStyleSettings,
        val springBounceEnabled: Boolean,
        val clickAnimationStyle: ClickAnimationStyle,
        val orbitalWaveSettings: OrbitalWaveSettings,
        val navPillSettings: NavPillSettings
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

    private data class FilteredSongsPayload(
        val songs: List<Song>,
        val filtered: List<Song>,
        val simpleSongs: List<Song>,
        val query: String
    )

    private val patchedSongsFlow: StateFlow<List<Song>> = combine(
        _songs,
        songRepository.allMetadata.onStart { emit(emptyList()) }
    ) { rawSongs, metaList ->
        val distinctRaw = rawSongs.distinctBy { it.id }
        if (metaList.isEmpty()) return@combine distinctRaw
        val metaMap = metaList.associateBy { it.songId }
        val patched = ArrayList<Song>(distinctRaw.size)
        for (song in distinctRaw) {
            val meta = metaMap[song.id]
            if (meta?.isDeleted == true) continue
            if (meta != null) {
                patched.add(
                    song.copy(
                        title = meta.customTitle?.takeIf { it.isNotBlank() } ?: song.title,
                        artist = meta.customArtist?.takeIf { it.isNotBlank() } ?: song.artist,
                        customAlbumArtUri = meta.customAlbumArtUri ?: song.customAlbumArtUri,
                        playCount = maxOf(song.playCount, meta.playCount)
                    )
                )
            } else {
                patched.add(song)
            }
        }
        patched
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    @OptIn(FlowPreview::class)
    private val debouncedSearchQueryFlow: Flow<String> = _searchQuery
        .debounce { query -> if (query.isBlank()) 0L else 150L }
        .distinctUntilChanged()

    private val filteredSongsFlow: StateFlow<FilteredSongsPayload> = combine(
        patchedSongsFlow,
        debouncedSearchQueryFlow
    ) { songs, query ->
        val filtered = if (query.isBlank()) {
            songs
        } else {
            val q = query.trim().lowercase()
            val matches = ArrayList<Song>(minOf(songs.size, MAX_SEARCH_RESULTS))
            for (song in songs) {
                if (song.title.lowercase().contains(q) ||
                    song.artist.lowercase().contains(q) ||
                    song.album.lowercase().contains(q)
                ) {
                    matches.add(song)
                    if (matches.size >= MAX_SEARCH_RESULTS) break
                }
            }
            matches
        }
        val simpleSongs = songs.filter { it.isDemoTrack }
        FilteredSongsPayload(
            songs = songs,
            filtered = filtered,
            simpleSongs = simpleSongs,
            query = query
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            FilteredSongsPayload(emptyList(), emptyList(), emptyList(), "")
        )

    private val baseCategoryIndexFlow: StateFlow<CategoryIndex> = patchedSongsFlow
        .map { songs -> buildBaseCategoryIndex(songs) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, CategoryIndex())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val languageFoldersFlow: StateFlow<Pair<List<Pair<String, List<Song>>>, Map<String, List<Song>>>> =
        combine(
            patchedSongsFlow,
            _songLanguageOverrides
        ) { songs, overrides ->
            songs to overrides
        }.mapLatest { (songs, overrides) ->
            SongLanguageClassifier.buildLanguageFoldersAsync(songs, overrides)
        }.flowOn(Dispatchers.Default)
            .stateIn(
                viewModelScope,
                SharingStarted.Eagerly,
                emptyList<Pair<String, List<Song>>>() to emptyMap()
            )

    private val categoryIndexFlow: StateFlow<CategoryIndex> = combine(
        baseCategoryIndexFlow,
        languageFoldersFlow
    ) { base, (langFolders, langMap) ->
        base.copy(
            languageFoldersList = langFolders,
            languageSongsMap = langMap
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, CategoryIndex())

    private val scanStatusFlow: Flow<Triple<Boolean, Boolean, Boolean>> = combine(
        _isScanning,
        _hasStoragePermission,
        _isLoadingLibrary
    ) { isScanning, hasPerm, isLoading ->
        Triple(isScanning, hasPerm, isLoading)
    }

    val sortedSongs: StateFlow<List<Song>> = combine(
        filteredSongsFlow,
        _songSortOption
    ) { payload, sortOpt ->
        sortSongList(payload.filtered, sortOpt)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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
            _appTextEditSettings,
            _appButtonStyleSettings,
            _springBounceEnabled,
            _clickAnimationStyle,
            _orbitalWaveSettings,
            _navPillSettings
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
            appTextEditSettings = b[7] as AppTextEditSettings,
            appButtonStyleSettings = b[8] as AppButtonStyleSettings,
            springBounceEnabled = b[9] as Boolean,
            clickAnimationStyle = b[10] as ClickAnimationStyle,
            orbitalWaveSettings = b[11] as OrbitalWaveSettings,
            navPillSettings = b[12] as NavPillSettings
        )
    }

    private val navStateFlow: Flow<NavState> = combine(
        _selectedTab,
        _activeCategory,
        _categoryEventId,
        _isDrawerOpen,
        _searchQuery
    ) { tab, cat, eventId, drawer, query ->
        NavState(tab, cat, eventId, drawer, query)
    }

    private data class LibraryBundle(
        val filteredPayload: FilteredSongsPayload,
        val categoryIndex: CategoryIndex,
        val scanStatus: Triple<Boolean, Boolean, Boolean>,
        val playbackQueue: List<Song>
    )

    private val libraryUiStateFlow: Flow<LibraryBundle> = combine(
        filteredSongsFlow,
        categoryIndexFlow,
        scanStatusFlow,
        playerManager.activePlaylistState
    ) { filteredPayload, catIndex, scanStatus, queue ->
        LibraryBundle(filteredPayload, catIndex, scanStatus, queue)
    }

    val uiState: StateFlow<MusicUiState> = combine(
        libraryUiStateFlow,
        navStateFlow,
        playerManager.state,
        extraSettingsFlow,
        playbackPrefFlow
    ) { bundle, nav, pState, visual, pPrefs ->
        val lib = bundle.filteredPayload
        val catIdx = bundle.categoryIndex
        val scanStatus = bundle.scanStatus
        MusicUiState(
            songs = lib.songs,
            simpleSongs = lib.simpleSongs,
            filteredSongs = lib.filtered,
            playbackQueue = bundle.playbackQueue,
            categoryIndex = catIdx,
            searchQuery = nav.searchQuery,
            isScanning = scanStatus.first,
            isLoadingLibrary = scanStatus.third,
            selectedTab = nav.selectedTab,
            activeCategory = nav.activeCategory,
            categoryEventId = nav.categoryEventId,
            playerState = pState,
            hasStoragePermission = scanStatus.second,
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
            appTextEditSettings = visual.appTextEditSettings,
            appButtonStyleSettings = visual.appButtonStyleSettings,
            springBounceEnabled = visual.springBounceEnabled,
            clickAnimationStyle = visual.clickAnimationStyle,
            orbitalWaveSettings = visual.orbitalWaveSettings,
            navPillSettings = visual.navPillSettings
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        MusicUiState(
            songs = _songs.value,
            filteredSongs = _songs.value,
            isLoadingLibrary = _isLoadingLibrary.value,
            hasStoragePermission = _hasStoragePermission.value,
            playerState = playerManager.state.value,
            selectedTheme = _selectedTheme.value,
            currentThemePalette = _currentThemePalette.value,
            edgeLightingSettings = _edgeLightingSettings.value,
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
            useSystemMediaNotification = _useSystemMediaNotification.value,
            greenHiveVisualizationEnabled = _greenHiveVisualizationEnabled.value,
            greenHiveVisualizationStyle = _greenHiveVisualizationStyle.value,
            appTextEditSettings = _appTextEditSettings.value,
            appButtonStyleSettings = _appButtonStyleSettings.value,
            springBounceEnabled = _springBounceEnabled.value,
            clickAnimationStyle = _clickAnimationStyle.value,
            orbitalWaveSettings = _orbitalWaveSettings.value,
            navPillSettings = _navPillSettings.value
        )
    )

    init {
        restoreSavedPlayerState()
        loadInitialLanguageOverridesAsync()
        loadInitialSongs()
        viewModelScope.launch {
            patchedSongsFlow.collect { songs ->
                dualDeckController.updateSongsCatalog(songs)
            }
        }
        if (_albumArtStyle.value == "Dual player UI") {
            dualDeckController.onEnterDualPlayerUi()
        }
    }

    private fun loadInitialLanguageOverridesAsync() {
        viewModelScope.launch(Dispatchers.IO) {
            val loaded = prefsManager.loadSongLanguageOverrides()
            if (loaded.isNotEmpty()) {
                _songLanguageOverrides.value = loaded
            }
        }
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
        val loadedFavs = prefsManager.loadFavorites()
        val loadedShuffle = prefsManager.loadLastShuffle()
        val loadedRepeat = try {
            RepeatMode.valueOf(prefsManager.loadLastRepeat())
        } catch (_: Throwable) {
            RepeatMode.OFF
        }
        val loadedVol = prefsManager.loadAppVolume()
        val loadedSmartShuffle = prefsManager.loadSmartShuffleEnabled()
        playerManager.restoreSavedSettings(
            favorites = loadedFavs,
            shuffle = loadedShuffle,
            repeat = loadedRepeat,
            appVolume = loadedVol,
            smartShuffle = loadedSmartShuffle
        )
        playerManager.setPlaybackSpeed(prefsManager.loadPlaybackSpeed())
        playerManager.setPlaybackPitch(prefsManager.loadPlaybackPitch())
        playerManager.restoreAudioFx(prefsManager.loadAudioFx())
        playerManager.warmUpEngine()
    }

    private fun tryRestoreLastPlayedSong(songs: List<Song>, isPartialCache: Boolean = false) {
        if (hasRestoredLastPlayback || songs.isEmpty()) return
        if (playerManager.state.value.currentSong != null || playerManager.isPreparingAnyTrack()) {
            hasRestoredLastPlayback = true
            return
        }
        val savedSongId = prefsManager.loadLastPlayedSongId()
        if (savedSongId == null) {
            hasRestoredLastPlayback = true
            return
        }
        val matched = songs.find { it.id == savedSongId }
        if (matched != null) {
            hasRestoredLastPlayback = true
            val savedPositionMs = prefsManager.loadLastPositionMs()
            playerManager.loadSongSilently(matched, savedPositionMs)
        } else if (!isPartialCache) {
            // Full library is loaded and the saved song no longer exists on device
            hasRestoredLastPlayback = true
        }
    }

    private fun syncLibrarySongsWithPlayer(songs: List<Song>, isPartialCache: Boolean = false) {
        playerManager.setAllLibrarySongs(songs)
        if (isCustomQueueActive) {
            playerManager.refreshActivePlaylistMetadata(songs)
        } else {
            playerManager.setPlaylist(songs)
        }
        tryRestoreLastPlayedSong(songs, isPartialCache = isPartialCache)
    }

    private fun loadInitialSongs() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val fastCached = songRepository.getInitialCachedSongsFast()
                if (fastCached.isNotEmpty() && _songs.value.isEmpty()) {
                    _songs.value = fastCached
                    _isLoadingLibrary.value = false
                    syncLibrarySongsWithPlayer(fastCached, isPartialCache = true)
                }

                val hasPerm = AudioScanner.hasAudioReadPermission(getApplication())
                _hasStoragePermission.value = hasPerm
                prefsManager.saveStoragePermission(hasPerm)

                val cached = songRepository.getCachedSongs()
                val onlyDemoCached = cached.isNotEmpty() && cached.all { it.isDemoTrack }

                if (cached.isNotEmpty() && !(hasPerm && onlyDemoCached)) {
                    _songs.value = cached
                    _isLoadingLibrary.value = false
                    syncLibrarySongsWithPlayer(cached, isPartialCache = false)
                    if (hasPerm && !hasActiveDeleteConsent()) {
                        try {
                            val updated = songRepository.syncNewSongs()
                            if (updated.isNotEmpty()) {
                                if (updated != _songs.value) {
                                    _songs.value = updated
                                    syncLibrarySongsWithPlayer(updated, isPartialCache = false)
                                }
                            } else if (_songs.value.any { !it.isDemoTrack } || _songs.value.isEmpty()) {
                                val fallback = SampleAudioGenerator.getDemoSongs(getApplication())
                                _songs.value = fallback
                                syncLibrarySongsWithPlayer(fallback, isPartialCache = false)
                            }
                        } catch (_: Throwable) {}
                    }
                } else if (hasPerm) {
                    scanDeviceAudioInternal(forceRescan = onlyDemoCached)
                } else {
                    val fallback = cached.ifEmpty { SampleAudioGenerator.getDemoSongs(getApplication()) }
                    if (fallback.isNotEmpty()) {
                        _songs.value = fallback
                        _isLoadingLibrary.value = false
                        syncLibrarySongsWithPlayer(fallback, isPartialCache = false)
                    }
                }
            } finally {
                _isLoadingLibrary.value = false
            }
        }
    }

    fun hasActiveDeleteConsent(): Boolean {
        return pendingDeleteContext != null || _pendingDeletePrompt.value != null || activeDeleteSongIds.isNotEmpty()
    }

    private fun buildBaseCategoryIndex(songs: List<Song>): CategoryIndex {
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
        val wasGranted = _hasStoragePermission.value
        val actualGranted = granted || AudioScanner.hasAudioReadPermission(getApplication())
        _hasStoragePermission.value = actualGranted
        prefsManager.saveStoragePermission(actualGranted)
        if (actualGranted) {
            if (!wasGranted || _songs.value.isEmpty() || _songs.value.all { it.isDemoTrack }) {
                scanDeviceAudio(forceRescan = !wasGranted || _songs.value.all { it.isDemoTrack })
            }
        } else if (_songs.value.isEmpty()) {
            viewModelScope.launch(Dispatchers.IO) {
                val cached = songRepository.getCachedSongs()
                val fallback = cached.ifEmpty { SampleAudioGenerator.getDemoSongs(getApplication()) }
                if (fallback.isNotEmpty()) {
                    _songs.value = fallback
                    syncLibrarySongsWithPlayer(fallback)
                }
            }
        }
    }

    fun scanDeviceAudio(forceRescan: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            scanDeviceAudioInternal(forceRescan)
        }
    }

    private suspend fun scanDeviceAudioInternal(forceRescan: Boolean = false) {
        val hasPerm = AudioScanner.hasAudioReadPermission(getApplication())
        _hasStoragePermission.value = hasPerm
        prefsManager.saveStoragePermission(hasPerm)
        _isScanning.value = true
        try {
            val synced = if (hasPerm) {
                songRepository.syncWithMediaStore(forceFullScan = forceRescan)
            } else {
                songRepository.getCachedSongs()
            }
            val finalSongs = when {
                synced.isNotEmpty() -> synced
                _songs.value.any { !it.isDemoTrack } && !forceRescan -> _songs.value
                else -> SampleAudioGenerator.getDemoSongs(getApplication())
            }
            _songs.value = finalSongs
            syncLibrarySongsWithPlayer(finalSongs)
        } finally {
            _isScanning.value = false
            _isLoadingLibrary.value = false
        }
    }

    fun syncNewSongsSilently() {
        val app = getApplication<Application>()
        val wasPerm = _hasStoragePermission.value
        val hasPerm = AudioScanner.hasAudioReadPermission(app)
        if (wasPerm != hasPerm) {
            _hasStoragePermission.value = hasPerm
            prefsManager.saveStoragePermission(hasPerm)
        }
        if (hasActiveDeleteConsent()) return
        if (!hasPerm) {
            if (_songs.value.isEmpty()) {
                viewModelScope.launch(Dispatchers.IO) {
                    val cached = songRepository.getCachedSongs()
                    val fallback = cached.ifEmpty { SampleAudioGenerator.getDemoSongs(app) }
                    if (fallback.isNotEmpty()) {
                        _songs.value = fallback
                        syncLibrarySongsWithPlayer(fallback)
                    }
                }
            }
            return
        }
        if (!wasPerm && (_songs.value.isEmpty() || _songs.value.all { it.isDemoTrack })) {
            scanDeviceAudio(forceRescan = true)
            return
        }
        silentSyncJob?.cancel()
        silentSyncJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                val updated = songRepository.syncNewSongs()
                if (!isActive) return@launch
                if (updated.isNotEmpty()) {
                    if (updated != _songs.value) {
                        _songs.value = updated
                        syncLibrarySongsWithPlayer(updated)
                    }
                } else {
                    val fallback = SampleAudioGenerator.getDemoSongs(app)
                    if (_songs.value != fallback) {
                        _songs.value = fallback
                        syncLibrarySongsWithPlayer(fallback)
                    }
                }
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

    fun playSong(song: Song, queueSongs: List<Song>? = null, isScopedQueue: Boolean = false) {
        if (!queueSongs.isNullOrEmpty()) {
            isCustomQueueActive = isScopedQueue
            playerManager.playSongFromQueue(song = song, queue = queueSongs, autoPlay = true)
        } else {
            playerManager.playSong(song, autoPlay = true)
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                songRepository.recordSongPlayed(song.id)
            } catch (_: Throwable) {}
        }
    }

    fun loadSongPreservingPlaybackState(song: Song) {
        val shouldPlay = playerManager.state.value.isPlaying
        playerManager.playSong(song, autoPlay = shouldPlay)
        if (shouldPlay) {
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    songRepository.recordSongPlayed(song.id)
                } catch (_: Throwable) {}
            }
        }
    }

    fun ensureTrackLoaded(autoPlay: Boolean = false) {
        val current = playerManager.state.value.currentSong
        if (current == null) {
            val savedId = prefsManager.loadLastPlayedSongId()
            val savedMatch = if (savedId != null) _songs.value.find { it.id == savedId } else null
            val targetSong = savedMatch ?: _songs.value.firstOrNull() ?: return
            val targetPos = if (savedMatch != null) prefsManager.loadLastPositionMs() else 0L
            hasRestoredLastPlayback = true
            if (autoPlay) {
                playerManager.playSong(targetSong, autoPlay = true, initialPositionMs = targetPos)
            } else {
                playerManager.loadSongSilently(targetSong, targetPos)
            }
        } else if (autoPlay) {
            playerManager.play()
        }
    }

    fun savePlaybackState(syncCommit: Boolean = false) {
        playerManager.saveCurrentPlaybackState(syncCommit = syncCommit)
    }

    fun togglePlayPause() = playerManager.togglePlayPause()
    fun playNext() = playerManager.playNext()
    fun playPrevious() = playerManager.playPrevious()
    fun seekTo(positionMs: Long) = playerManager.seekTo(positionMs)
    fun skipForward10() {
        val pos = playerManager.currentPositionMsNow
        val dur = playerManager.currentDurationMsNow
        playerManager.seekTo((pos + 10_000L).coerceAtMost(dur))
    }
    fun skipBackward10() {
        val pos = playerManager.currentPositionMsNow
        playerManager.seekTo((pos - 10_000L).coerceAtLeast(0L))
    }
    fun toggleShuffle() = playerManager.toggleShuffle()
    fun setSmartShuffleEnabled(enabled: Boolean) {
        playerManager.setSmartShuffleEnabled(enabled)
        prefsManager.saveSmartShuffleEnabled(enabled)
    }
    fun cycleRepeatMode() = playerManager.cycleRepeatMode()
    fun startFastForward() = playerManager.startFastForward()
    fun stopFastForward() = playerManager.stopFastForward()
    fun startRewind() = playerManager.startRewind()
    fun stopRewind() = playerManager.stopRewind()

    fun playAllShuffled(queueSongs: List<Song>? = null, isScopedQueue: Boolean = false) {
        val list = queueSongs?.takeIf { it.isNotEmpty() } ?: sortedSongs.value.ifEmpty { _songs.value }
        if (list.isEmpty()) return
        isCustomQueueActive = isScopedQueue
        playerManager.playQueueShuffled(list)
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
            val updated = _songs.value.map {
                if (it.id == songId) it.copy(title = newTitle, artist = newArtist) else it
            }
            _songs.value = updated
            playerManager.refreshActivePlaylistMetadata(updated)
        }
    }

    fun setCustomAlbumArt(songId: Long, uri: Uri) {
        val str = uri.toString()
        viewModelScope.launch(Dispatchers.IO) {
            songRepository.setCustomAlbumArt(songId, str)
            val updated = _songs.value.map {
                if (it.id == songId) it.copy(customAlbumArtUri = str) else it
            }
            _songs.value = updated
            playerManager.refreshActivePlaylistMetadata(updated)
            if (playerManager.state.value.currentSong?.id == songId) {
                playerManager.updateCurrentSongAlbumArt(str)
            }
        }
    }

    fun setSongLanguage(songId: Long, language: SongLanguage?) {
        val updated = _songLanguageOverrides.value.toMutableMap()
        if (language == null) {
            updated.remove(songId)
        } else {
            updated[songId] = language.name
        }
        _songLanguageOverrides.value = updated
        viewModelScope.launch(Dispatchers.IO) {
            prefsManager.saveSongLanguageOverrides(updated)
        }
    }

    private fun showToastMainSafe(message: String) {
        viewModelScope.launch(Dispatchers.Main) {
            try {
                Toast.makeText(getApplication(), message, Toast.LENGTH_SHORT).show()
            } catch (_: Throwable) {}
        }
    }

    private suspend fun showToastSafe(message: String) {
        withContext(Dispatchers.Main) {
            try {
                Toast.makeText(getApplication(), message, Toast.LENGTH_SHORT).show()
            } catch (_: Throwable) {}
        }
    }

    fun deleteSong(songId: Long) {
        if (!activeDeleteSongIds.add(songId)) return
        silentSyncJob?.cancel()
        viewModelScope.launch {
            try {
                val targetSong = _songs.value.find { it.id == songId }
                    ?: patchedSongsFlow.value.find { it.id == songId }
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
                        showToastSafe(result.message)
                    }
                }
            } catch (t: Throwable) {
                showToastSafe(t.message ?: "Unable to delete song from device")
            } finally {
                activeDeleteSongIds.remove(songId)
            }
        }
    }

    fun consumePendingDeletePrompt() {
        _pendingDeletePrompt.value = null
    }

    fun onDeleteConsentResult(granted: Boolean, failureReason: String? = null) {
        silentSyncJob?.cancel()
        val ctx = pendingDeleteContext ?: return

        if (!granted) {
            pendingDeleteContext = null
            _pendingDeletePrompt.value = null
            val msg = failureReason ?: "Permission denied to delete ${ctx.song.title}"
            showToastMainSafe(msg)
            return
        }

        // Register in activeDeleteSongIds synchronously BEFORE clearing pendingDeleteContext so
        // MediaContentObserver / MainActivity.onResume() cannot race syncNewSongsSilently().
        activeDeleteSongIds.add(ctx.song.id)
        pendingDeleteContext = null
        _pendingDeletePrompt.value = null

        viewModelScope.launch {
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
                        showToastSafe(outcome.message)
                    }
                    is DeviceDeleteResult.RequiresUserConsent -> {
                        showToastSafe("Additional consent required to delete")
                    }
                }
            } catch (t: Throwable) {
                showToastSafe(t.message ?: "Unable to delete song from device")
            } finally {
                activeDeleteSongIds.remove(ctx.song.id)
            }
        }
    }

    private suspend fun completeSongDeletion(songId: Long, songTitle: String, wasPlayingTarget: Boolean) {
        withContext(Dispatchers.Main.immediate) {
            _songs.value = _songs.value.filter { it.id != songId }
            try {
                playerManager.removeSong(songId, autoAdvanceIfWasPlaying = wasPlayingTarget)
            } catch (_: Throwable) {}
        }
        try {
            withContext(Dispatchers.IO) {
                songRepository.finalizeSongDeletionFromDb(songId)
            }
        } catch (_: Throwable) {}
        showToastSafe("Deleted \"$songTitle\"")
    }

    fun isMusicPlaying(): Boolean = playerManager.state.value.isPlaying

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

    fun updateAppButtonStyleSettings(settings: AppButtonStyleSettings) {
        _appButtonStyleSettings.value = settings
        viewModelScope.launch(Dispatchers.IO) {
            prefsManager.saveAppButtonStyleSettings(settings)
        }
    }

    fun applyButtonStylePreset(preset: ButtonStylePreset) {
        val updated = preset.toSettings(enable = true)
        updateAppButtonStyleSettings(updated)
        setClickAnimationStyle(ClickAnimationStyle.fromId(preset.recommendedClickAnimId))
    }

    fun resetAppButtonStyleSettings() {
        val defaults = AppButtonStyleSettings()
        _appButtonStyleSettings.value = defaults
        viewModelScope.launch(Dispatchers.IO) {
            prefsManager.saveAppButtonStyleSettings(defaults)
        }
    }

    fun setSpringBounceEnabled(enabled: Boolean) {
        _springBounceEnabled.value = enabled
        prefsManager.saveSpringBounceEnabled(enabled)
    }

    fun setClickAnimationStyle(style: ClickAnimationStyle) {
        _clickAnimationStyle.value = style
        prefsManager.saveClickAnimationStyle(style)
    }

    fun setOrbitalWaveSettings(settings: OrbitalWaveSettings) {
        _orbitalWaveSettings.value = settings
        prefsManager.saveOrbitalWaveSettings(settings)
    }

    fun setNavPillSettings(settings: NavPillSettings) {
        _navPillSettings.value = settings
        prefsManager.saveNavPillSettings(settings)
    }

    // --- Volume Gauge ---
    fun setVolumeGaugeSettings(settings: VolumeGaugeSettings) {
        val previous = _volumeGaugeSettings.value
        if (settings.theme != previous.theme) {
            prefsManager.saveVolumeGaugeCassateAutoActive(false)
        }
        _volumeGaugeSettings.value = settings
        prefsManager.saveVolumeGaugeSettings(settings)
    }

    fun onVolumeKeyChanged(isUp: Boolean): Boolean {
        adjustVolumeStep(isUp = isUp, showHud = true)
        return true
    }

    fun adjustVolumeStep(isUp: Boolean, showHud: Boolean = true) {
        try {
            val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, max)
            val stepPct = _volumeGaugeSettings.value.stepSizePercent
            val stepUnits = kotlin.math.max(1, kotlin.math.round((stepPct / 100f) * max).toInt())
            val target = (if (isUp) cur + stepUnits else cur - stepUnits).coerceIn(0, max)
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
            val newFrac = (target.toFloat() / max.toFloat()).coerceIn(0f, 1f)
            _volumeLevel.value = newFrac
            if (showHud) {
                triggerSpeedometerVolumeDisplay(newFrac)
            }
        } catch (_: Throwable) {
            val stepFrac = (_volumeGaugeSettings.value.stepSizePercent.toFloat() / 100f).coerceIn(0.05f, 0.25f)
            val newFrac = (_volumeLevel.value + if (isUp) stepFrac else -stepFrac).coerceIn(0f, 1f)
            _volumeLevel.value = newFrac
            if (showHud) {
                triggerSpeedometerVolumeDisplay(newFrac)
            }
        }
    }

    fun onVolumeGaugeScrub(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        _volumeLevel.value = clamped
        try {
            val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val target = kotlin.math.round(clamped * max).toInt().coerceIn(0, max)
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
        val previousStyle = _albumArtStyle.value
        _albumArtStyle.value = style
        prefsManager.saveAlbumArtStyle(style)

        val currentGauge = _volumeGaugeSettings.value
        if (style == "Cassate UI") {
            if (currentGauge.theme != VolumeGaugeTheme.CASSATE_FADER) {
                prefsManager.saveVolumeGaugePrevBeforeCassate(currentGauge.theme)
                prefsManager.saveVolumeGaugeCassateAutoActive(true)
                val updatedGauge = currentGauge.copy(theme = VolumeGaugeTheme.CASSATE_FADER)
                _volumeGaugeSettings.value = updatedGauge
                prefsManager.saveVolumeGaugeSettings(updatedGauge)
            }
        } else if (previousStyle == "Cassate UI") {
            if (prefsManager.loadVolumeGaugeCassateAutoActive() && currentGauge.theme == VolumeGaugeTheme.CASSATE_FADER) {
                val restoredTheme = prefsManager.loadVolumeGaugePrevBeforeCassate()
                prefsManager.saveVolumeGaugeCassateAutoActive(false)
                val restoredGauge = currentGauge.copy(theme = restoredTheme)
                _volumeGaugeSettings.value = restoredGauge
                prefsManager.saveVolumeGaugeSettings(restoredGauge)
            }
        }

        if (style == "Dual player UI") {
            dualDeckController.onEnterDualPlayerUi()
        } else if (previousStyle == "Dual player UI") {
            dualDeckController.onExitDualPlayerUi()
        }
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
        dualDeckController.setPlaybackParams(speed, prefsManager.loadPlaybackPitch())
    }

    fun setPlaybackPitch(pitch: Float) {
        playerManager.setPlaybackPitch(pitch)
        prefsManager.savePlaybackPitch(pitch)
        dualDeckController.setPlaybackParams(prefsManager.loadPlaybackSpeed(), pitch)
    }

    // --- Dual player UI Delegates ---
    fun setDualSyncSameSong(enabled: Boolean) = dualDeckController.setSyncSameSong(enabled)
    fun setDeckADelayMs(delayMs: Long) = dualDeckController.setDeckADelayMs(delayMs)
    fun setDeckBDelayMs(delayMs: Long) = dualDeckController.setDeckBDelayMs(delayMs)
    fun setBothDecksDelayMs(delayMs: Long) = dualDeckController.setBothDecksDelayMs(delayMs)
    fun triggerDualDelayedPlay() = dualDeckController.triggerDelayedPlayBoth()
    fun dualDeckATogglePlayPause() = dualDeckController.togglePlayPauseDeckA()
    fun dualDeckASeekTo(positionMs: Long) = dualDeckController.seekDeckA(positionMs)
    fun dualDeckANext() = dualDeckController.nextDeckA()
    fun dualDeckAPrevious() = dualDeckController.previousDeckA()
    fun dualDeckASelectSong(song: Song, autoPlay: Boolean = true) = dualDeckController.selectSongForDeckA(song, autoPlay)
    fun dualDeckBTogglePlayPause() = dualDeckController.togglePlayPauseDeckB()
    fun dualDeckBSeekTo(positionMs: Long) = dualDeckController.seekDeckB(positionMs)
    fun dualDeckBNext() = dualDeckController.nextDeckB()
    fun dualDeckBPrevious() = dualDeckController.previousDeckB()
    fun dualDeckBToggleShuffle() = dualDeckController.toggleShuffleDeckB()
    fun dualDeckBCycleRepeat() = dualDeckController.cycleRepeatDeckB()
    fun dualDeckBSelectSong(song: Song, autoPlay: Boolean = true) = dualDeckController.selectSongForDeckB(song, autoPlay)
    fun dualDeckBStartFastForward() = dualDeckController.startFastForwardDeckB()
    fun dualDeckBStopFastForward() = dualDeckController.stopFastForwardDeckB()
    fun dualDeckBStartRewind() = dualDeckController.startRewindDeckB()
    fun dualDeckBStopRewind() = dualDeckController.stopRewindDeckB()

    // --- 360° Rotation Delegates ---
    fun setAutoRotateEnabled(enabled: Boolean) = playerManager.setAutoRotateEnabled(enabled)
    fun setAutoRotateSpeed(speed: Float) = playerManager.setAutoRotateSpeed(speed)
    fun setRotationSpeedMultiplier(mult: Float) = playerManager.setRotationSpeedMultiplier(mult)
    fun setAutoRotateDirection(dir: AutoRotateDirection) = playerManager.setAutoRotateDirection(dir)
    fun setRandomRotationEnabled(enabled: Boolean) = playerManager.setRandomRotationEnabled(enabled)
    fun setStereoWidth(width: Float) = playerManager.setStereoWidth(width)
    fun setManualPan(pan: Float) = playerManager.setManualPan(pan)

    // --- 3D Audio DSP & 10-Band EQ Delegates ---
    private fun persistFx() = prefsManager.saveAudioFx(playerManager.state.value.audioFx)
    fun setFxEnabled(enabled: Boolean) { playerManager.setFxEnabled(enabled); persistFx() }
    fun selectAcousticSpace(space: AcousticSpace) { playerManager.selectAcousticSpace(space); persistFx(); prefsManager.saveSpatial(playerManager.state.value) }
    fun setFxStereoExpand(percent: Float) { playerManager.setFxStereoExpand(percent); persistFx() }
    fun setFxReverbMix(percent: Float) { playerManager.setFxReverbMix(percent); persistFx() }
    fun setFxOrbitIntensity(percent: Float) { playerManager.setFxOrbitIntensity(percent); persistFx(); prefsManager.saveSpatial(playerManager.state.value) }
    fun setFxEchoMix(percent: Float) { playerManager.setFxEchoMix(percent); persistFx() }
    fun setFxAquaDepth(percent: Float) { playerManager.setFxAquaDepth(percent); persistFx() }
    fun setFxPreampDb(db: Float) { playerManager.setFxPreampDb(db); persistFx() }
    fun setFxBassDb(db: Float) { playerManager.setFxBassDb(db); persistFx() }
    fun setFxTrebleDb(db: Float) { playerManager.setFxTrebleDb(db); persistFx() }
    fun setFxLimiterEnabled(enabled: Boolean) { playerManager.setFxLimiterEnabled(enabled); persistFx() }
    fun selectEqPreset(preset: EqPreset) { playerManager.selectEqPreset(preset); persistFx() }
    fun setEqBandGain(index: Int, db: Float) { playerManager.setEqBandGain(index, db); persistFx() }
    fun resetAudioFx() { playerManager.resetAudioFx(); persistFx(); prefsManager.saveSpatial(playerManager.state.value) }

    fun resetSpatialEffects() { playerManager.resetSpatialEffects(); persistFx() }
    fun resetAudioSettings() { playerManager.resetAudioSettings(); persistFx() }
    fun saveAllSettingsNow() {
        prefsManager.saveSpatial(playerManager.state.value)
        persistFx()
    }
    fun resetAllSettings() {
        prefsManager.resetAllSettings()
        setSmartShuffleEnabled(true)
        setSpringBounceEnabled(true)
        setClickAnimationStyle(ClickAnimationStyle.SPRING_BOUNCE)
        resetAudioSettings()
        resetThemeToDefault()
        setAlbumArtStyle("Green Hive")
        resetAppTextEditSettings()
        resetAppButtonStyleSettings()
        setOrbitalWaveSettings(OrbitalWaveSettings())
        setNavPillSettings(NavPillSettings())
        _volumeGaugeSettings.value = prefsManager.loadVolumeGaugeSettings()
    }

    override fun onCleared() {
        super.onCleared()
        dualDeckController.release()
        speedometerHideJob?.cancel()
        sleepTimerJob?.cancel()
        silentSyncJob?.cancel()
    }
}
