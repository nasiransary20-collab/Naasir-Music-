package com.example.ui.screens

import androidx.activity.compose.BackHandler
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Check
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import com.example.ui.components.TextButton
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.example.ui.components.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import com.example.ui.components.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import com.example.ui.components.LocalBypassAppTextColorOverride
import com.example.ui.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import com.example.ui.components.ThemedMusicNoteIcon
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.draw.shadow
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.ui.platform.LocalContext
import coil.request.ImageRequest
import com.example.model.AppThemePalette
import com.example.model.CategoryIndex
import com.example.model.LibraryCategory
import com.example.model.LocalAppThemePalette
import com.example.model.Song
import com.example.model.SongSortOption
import com.example.ui.components.EqualizerBars
import com.example.ui.components.LocalIsNeoLight
import com.example.ui.components.NeoLightColors
import com.example.ui.components.neoLightCardSurface
import com.example.ui.components.springBounce
import com.example.ui.theme.CardDark
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.PurpleNeon
import com.example.util.AppImageLoader
import com.example.util.SongLanguage
import com.example.util.SongLanguageClassifier

@Composable
fun LibraryScreen(
    songs: List<Song>,
    filteredSongs: List<Song>,
    sortedSongs: List<Song> = songs,
    simpleSongs: List<Song> = emptyList(),
    categoryIndex: CategoryIndex = CategoryIndex(),
    currentSong: Song?,
    isPlaying: Boolean,
    isScanning: Boolean,
    isLoadingLibrary: Boolean = false,
    searchQuery: String,
    hasStoragePermission: Boolean,
    favoriteIds: Set<Long> = emptySet(),
    activeCategory: LibraryCategory = LibraryCategory.SONGS,
    categoryEventId: Long = 0L,
    scrollToCurrentSongTrigger: Long = 0L,
    sortOption: SongSortOption = SongSortOption.DATE_ADDED_DESC,
    onSortOptionSelected: (SongSortOption) -> Unit = {},
    onSelectCategory: (LibraryCategory) -> Unit = {},
    onSearchChange: (String) -> Unit,
    onSongClick: (Song, List<Song>, Boolean) -> Unit,
    onShuffleAllClick: (List<Song>, Boolean) -> Unit,
    onRescanClick: () -> Unit,
    onRequestPermissionClick: () -> Unit,
    onToggleFavorite: (Long) -> Unit = {},
    onRenameSong: (Long, String, String) -> Unit = { _, _, _ -> },
    onDeleteSong: (Long) -> Unit = {},
    onSetCustomAlbumArt: (Long, android.net.Uri) -> Unit = { _, _ -> },
    onSetSongLanguage: (Long, SongLanguage?) -> Unit = { _, _ -> },
    onScrollStateChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf<LibraryCategory>(LibraryCategory.SONGS) }
    var selectedGroupFilter by remember { mutableStateOf<String?>(null) }
    var insideLanguagesFolder by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val palette = LocalAppThemePalette.current
    val isNeoLight = LocalIsNeoLight.current

    // Album art photo picker launcher
    var songForAlbumArt by remember { mutableStateOf<Song?>(null) }
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val song = songForAlbumArt
        if (uri != null && song != null) {
            onSetCustomAlbumArt(song.id, uri)
        }
        songForAlbumArt = null
    }

    // Rename dialog state
    var songToRename by remember { mutableStateOf<Song?>(null) }
    var renameTitleInput by remember { mutableStateOf("") }
    var renameArtistInput by remember { mutableStateOf("") }

    // Language assignment dialog state
    var songForLanguage by remember { mutableStateOf<Song?>(null) }

    // Delete dialog state
    var songToDelete by remember { mutableStateOf<Song?>(null) }

    // Sync active category selected from Navigation Drawer or external action
    LaunchedEffect(categoryEventId) {
        if (categoryEventId > 0L) {
            selectedCategory = activeCategory
            selectedGroupFilter = null
            insideLanguagesFolder = false
        }
    }

    BackHandler(enabled = selectedCategory != LibraryCategory.SONGS || selectedGroupFilter != null || insideLanguagesFolder) {
        when {
            selectedGroupFilter != null -> selectedGroupFilter = null
            insideLanguagesFolder -> insideLanguagesFolder = false
            else -> selectedCategory = LibraryCategory.SONGS
        }
    }

    val currentCat = selectedCategory

    val filteredSimple = remember(simpleSongs, searchQuery) {
        if (searchQuery.isBlank()) {
            simpleSongs
        } else {
            simpleSongs.filter {
                it.title.contains(searchQuery, ignoreCase = true) ||
                it.artist.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    // Displayed songs based on category and sub-filters (memoized to avoid re-filtering on scroll frames)
    val effectiveSongs = remember(filteredSongs, sortedSongs, songs, searchQuery) {
        if (filteredSongs.isNotEmpty() || searchQuery.isNotBlank()) {
            filteredSongs
        } else if (sortedSongs.isNotEmpty()) {
            sortedSongs
        } else {
            songs
        }
    }

    // Deduplicated catalog (pre-deduplicated efficiently by repository/scanner)
    val deduplicatedSongs = effectiveSongs

    // Use Pre-Indexed lists directly for instant 0ms tab switching (fallback to computed if index is building)
    val artistsList = remember(categoryIndex, deduplicatedSongs, selectedCategory) {
        if (selectedCategory == LibraryCategory.ARTISTS) {
            categoryIndex.artistsList.ifEmpty {
                deduplicatedSongs.groupBy { it.artist.ifBlank { "Unknown Artist" } }.map { (artist, songList) ->
                    artist to songList
                }.sortedByDescending { it.second.size }
            }
        } else emptyList()
    }

    val albumsList = remember(categoryIndex, deduplicatedSongs, selectedCategory) {
        if (selectedCategory == LibraryCategory.ALBUMS || selectedCategory == LibraryCategory.COMPILATIONS) {
            categoryIndex.albumsList.ifEmpty {
                deduplicatedSongs.groupBy { it.album.ifBlank { "Unknown Album" } }.map { (album, songList) ->
                    album to songList
                }.sortedByDescending { it.second.size }
            }
        } else emptyList()
    }

    val foldersList = remember(categoryIndex, filteredSongs, effectiveSongs, selectedCategory) {
        if (selectedCategory == LibraryCategory.FOLDERS) {
            categoryIndex.foldersList.ifEmpty {
                val cached = com.example.audio.AudioScanner.cachedFolders
                if (cached.isNotEmpty()) {
                    cached.map { (folder, songList) ->
                        folder to songList
                    }.sortedBy { it.first.lowercase() }
                } else {
                    effectiveSongs.groupBy { it.folder.ifBlank { "Music" } }.map { (folder, songList) ->
                        folder to songList
                    }.sortedBy { it.first.lowercase() }
                }
            }
        } else emptyList()
    }

    val languageFoldersList = remember(categoryIndex.languageFoldersList, selectedCategory) {
        if (selectedCategory == LibraryCategory.FOLDERS) {
            categoryIndex.languageFoldersList
        } else emptyList()
    }

    val genresList = remember(categoryIndex, deduplicatedSongs, selectedCategory) {
        if (selectedCategory == LibraryCategory.GENRE) {
            categoryIndex.genresList.ifEmpty {
                deduplicatedSongs.groupBy { it.genre.ifBlank { "General" } }.map { (genre, songList) ->
                    genre to songList
                }.sortedByDescending { it.second.size }
            }
        } else emptyList()
    }

    val albumArtistsList = remember(categoryIndex, deduplicatedSongs, selectedCategory) {
        if (selectedCategory == LibraryCategory.ALBUM_ARTISTS) {
            categoryIndex.albumArtistsList.ifEmpty {
                deduplicatedSongs.groupBy { it.albumArtist.ifBlank { it.artist.ifBlank { "Unknown Artist" } } }.map { (aa, songList) ->
                    aa to songList
                }.sortedByDescending { it.second.size }
            }
        } else emptyList()
    }

    val composersList = remember(categoryIndex, deduplicatedSongs, selectedCategory) {
        if (selectedCategory == LibraryCategory.COMPOSERS) {
            categoryIndex.composersList.ifEmpty {
                deduplicatedSongs.groupBy { it.composer.ifBlank { "Unknown Composer" } }.map { (comp, songList) ->
                    comp to songList
                }.sortedByDescending { it.second.size }
            }
        } else emptyList()
    }

    val mostPlayedList = remember(categoryIndex, deduplicatedSongs, selectedCategory) {
        if (selectedCategory == LibraryCategory.MOST_PLAYED) {
            categoryIndex.mostPlayedList.ifEmpty {
                deduplicatedSongs
                    .filter { it.playCount > 1 }
                    .sortedWith(
                        compareByDescending<Song> { it.playCount }
                            .thenByDescending { it.dateAdded }
                            .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
                    )
            }
        } else emptyList()
    }

    val displaySongs = remember(selectedCategory, deduplicatedSongs, effectiveSongs, mostPlayedList, favoriteIds, selectedGroupFilter, insideLanguagesFolder, searchQuery, categoryIndex) {
        when (selectedCategory) {
            LibraryCategory.SONGS -> deduplicatedSongs
            LibraryCategory.FAVORITES -> deduplicatedSongs.filter { favoriteIds.contains(it.id) }
            LibraryCategory.MOST_PLAYED -> mostPlayedList
            LibraryCategory.PLAYLISTS -> deduplicatedSongs.filter { favoriteIds.contains(it.id) }
            LibraryCategory.ARTISTS -> if (selectedGroupFilter != null) {
                categoryIndex.artistSongsMap[selectedGroupFilter]
                    ?: deduplicatedSongs.filter { it.artist.ifBlank { "Unknown Artist" } == selectedGroupFilter }
            } else emptyList()
            LibraryCategory.ALBUMS -> if (selectedGroupFilter != null) {
                categoryIndex.albumSongsMap[selectedGroupFilter]
                    ?: deduplicatedSongs.filter { it.album.ifBlank { "Unknown Album" } == selectedGroupFilter }
            } else emptyList()
            LibraryCategory.FOLDERS -> if (selectedGroupFilter != null) {
                if (insideLanguagesFolder) {
                    categoryIndex.languageSongsMap[selectedGroupFilter].orEmpty()
                } else {
                    categoryIndex.folderSongsMap[selectedGroupFilter]
                        ?: com.example.audio.AudioScanner.cachedFolders[selectedGroupFilter]
                        ?: effectiveSongs.filter { it.folder.ifBlank { "Music" } == selectedGroupFilter }
                }
            } else emptyList()
            LibraryCategory.GENRE -> if (selectedGroupFilter != null) {
                categoryIndex.genreSongsMap[selectedGroupFilter]
                    ?: deduplicatedSongs.filter { it.genre.ifBlank { "General" } == selectedGroupFilter }
            } else emptyList()
            LibraryCategory.ALBUM_ARTISTS -> if (selectedGroupFilter != null) deduplicatedSongs.filter { it.albumArtist.ifBlank { it.artist.ifBlank { "Unknown Artist" } } == selectedGroupFilter } else emptyList()
            LibraryCategory.COMPILATIONS -> if (selectedGroupFilter != null) {
                categoryIndex.albumSongsMap[selectedGroupFilter]
                    ?: deduplicatedSongs.filter { it.album.ifBlank { "Unknown Album" } == selectedGroupFilter }
            } else emptyList()
            LibraryCategory.COMPOSERS -> if (selectedGroupFilter != null) deduplicatedSongs.filter { it.composer.ifBlank { "Unknown Composer" } == selectedGroupFilter } else emptyList()
        }
    }
    val rawDisplaySongs = if (displaySongs.isEmpty() && deduplicatedSongs.isNotEmpty() && searchQuery.isBlank() && currentCat == LibraryCategory.SONGS) {
        deduplicatedSongs
    } else {
        displaySongs
    }
    val effectiveDisplaySongs = remember(rawDisplaySongs) {
        rawDisplaySongs.distinctBy { it.id }
    }
    val isScopedQueueContext = selectedCategory != LibraryCategory.SONGS ||
        selectedGroupFilter != null ||
        insideLanguagesFolder ||
        searchQuery.isNotBlank()

    val songListState = androidx.compose.foundation.lazy.rememberLazyListState()
    val groupedListState = androidx.compose.foundation.lazy.rememberLazyListState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .then(if (isNeoLight) Modifier.background(NeoLightColors.BackdropBrush) else Modifier)
            .padding(horizontal = 16.dp)
    ) {
        // Search Input Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
                .testTag("search_bar_input"),
            placeholder = {
                Text(
                    "Search songs, artists, albums...",
                    color = if (isNeoLight) NeoLightColors.InkSecondary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search",
                    tint = if (isNeoLight) NeoLightColors.AccentBlue else MaterialTheme.colorScheme.primary
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear search",
                            tint = if (isNeoLight) NeoLightColors.InkIcon else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(if (isNeoLight) 20.dp else 14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = if (isNeoLight) NeoLightColors.CardTop else MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = if (isNeoLight) NeoLightColors.CardTop else MaterialTheme.colorScheme.surface,
                focusedBorderColor = if (isNeoLight) NeoLightColors.LightBlueOutlineActive else MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = if (isNeoLight) NeoLightColors.LightBlueOutline else MaterialTheme.colorScheme.outline,
                focusedTextColor = if (isNeoLight) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = if (isNeoLight) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.onSurface
            )
        )

        // Main Header & Action Row
        val showBackButton = selectedGroupFilter != null || insideLanguagesFolder || selectedCategory != LibraryCategory.SONGS || searchQuery.isNotEmpty()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (showBackButton) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            when {
                                selectedGroupFilter != null -> selectedGroupFilter = null
                                searchQuery.isNotEmpty() -> onSearchChange("")
                                insideLanguagesFolder -> insideLanguagesFolder = false
                                else -> selectedCategory = LibraryCategory.SONGS
                            }
                        }
                        .padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = if (isNeoLight) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        val activeFilter = selectedGroupFilter
                        Text(
                            text = when {
                                activeFilter != null -> activeFilter
                                insideLanguagesFolder -> SongLanguageClassifier.LANGUAGES_ROOT_FOLDER_NAME
                                searchQuery.isNotEmpty() -> "Search Results"
                                else -> selectedCategory.title
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isNeoLight) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = when {
                                selectedGroupFilter != null && insideLanguagesFolder -> "Back to Languages"
                                selectedGroupFilter != null -> "Back to ${selectedCategory.title}"
                                insideLanguagesFolder -> "Back to ${selectedCategory.title}"
                                else -> "Back to Songs"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isNeoLight) NeoLightColors.AccentBlue else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            } else {
                Text(
                    text = "${effectiveSongs.size} Songs",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isNeoLight) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                // Sort Action Button & DropdownMenu
                Box {
                    IconButton(
                        onClick = { sortMenuExpanded = true },
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("library_sub_sort_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Sort,
                            contentDescription = "Sort Songs",
                            tint = if (isNeoLight) NeoLightColors.AccentBlue else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    SongSortDropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false },
                        selectedOption = sortOption,
                        onOptionSelected = onSortOptionSelected,
                        palette = palette
                    )
                }

                if (effectiveSongs.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            val isGroupedCat = selectedCategory != LibraryCategory.SONGS &&
                                selectedCategory != LibraryCategory.FAVORITES &&
                                selectedCategory != LibraryCategory.MOST_PLAYED &&
                                selectedCategory != LibraryCategory.PLAYLISTS
                            val shuffleQueue = if (isGroupedCat && selectedGroupFilter == null) {
                                when (selectedCategory) {
                                    LibraryCategory.ARTISTS -> artistsList
                                    LibraryCategory.ALBUMS -> albumsList
                                    LibraryCategory.FOLDERS -> if (insideLanguagesFolder) languageFoldersList else foldersList
                                    LibraryCategory.GENRE -> genresList
                                    LibraryCategory.ALBUM_ARTISTS -> albumArtistsList
                                    LibraryCategory.COMPILATIONS -> albumsList
                                    LibraryCategory.COMPOSERS -> composersList
                                    else -> emptyList()
                                }.flatMap { it.second }.distinctBy { it.id }.ifEmpty { effectiveSongs }
                            } else {
                                effectiveDisplaySongs.ifEmpty { effectiveSongs }
                            }
                            onShuffleAllClick(shuffleQueue, isScopedQueueContext)
                        },
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("library_shuffle_all")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shuffle,
                            contentDescription = "Shuffle All",
                            tint = if (isNeoLight) NeoLightColors.AccentBlue else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onRescanClick,
                    enabled = !isScanning,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("library_rescan_button")
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = if (isNeoLight) NeoLightColors.AccentBlue else MaterialTheme.colorScheme.primary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Rescan Media",
                            tint = if (isNeoLight) NeoLightColors.InkIcon else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        val isGroupedCategory = selectedCategory != LibraryCategory.SONGS &&
            selectedCategory != LibraryCategory.FAVORITES &&
            selectedCategory != LibraryCategory.MOST_PLAYED &&
            selectedCategory != LibraryCategory.PLAYLISTS
            val activeGroupList: List<Pair<String, List<Song>>> = when (selectedCategory) {
                LibraryCategory.ARTISTS -> artistsList
                LibraryCategory.ALBUMS -> albumsList
                LibraryCategory.FOLDERS -> if (insideLanguagesFolder) languageFoldersList else foldersList
                LibraryCategory.GENRE -> genresList
                LibraryCategory.ALBUM_ARTISTS -> albumArtistsList
                LibraryCategory.COMPILATIONS -> albumsList
                LibraryCategory.COMPOSERS -> composersList
                else -> emptyList()
            }

        // View 1: Grouped Category Browsing (Artists, Albums, Folders, Genres, etc.)
        if (isGroupedCategory && selectedGroupFilter == null) {
            val showLanguagesRootCard = selectedCategory == LibraryCategory.FOLDERS && !insideLanguagesFolder
            if (activeGroupList.isEmpty() && !showLanguagesRootCard) {
                if (isLoadingLibrary || isScanning) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Loading your music library...",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Please wait a moment",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    EmptyPlaceholder(
                        message = "No ${currentCat.title.lowercase()} available",
                        subMessage = "Scan your audio library to organize music"
                    )
                }
            } else {
                val distinctGroups = remember(activeGroupList) { activeGroupList.distinctBy { it.first } }
                LazyColumn(
                    state = groupedListState,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("grouped_list_${currentCat.name.lowercase()}"),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(if (isNeoLight) 11.dp else 8.dp)
                ) {
                    if (showLanguagesRootCard) {
                        item(key = "folder_languages_root", contentType = "group_row") {
                            val totalLangTracks = deduplicatedSongs.size
                            val langSubtitle = "Hindi • Bhojpuri • Nepali • English • $totalLangTracks ${if (totalLangTracks == 1) "track" else "tracks"}"
                            if (isNeoLight) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .springBounce(
                                            shadowColor = NeoLightColors.LightBlueOutlineActive,
                                            pressedScale = 0.97f,
                                            restingGlowAlpha = 0.12f,
                                            pressedGlowAlpha = 0.44f,
                                            glowSpreadDp = 7.dp,
                                            cornerRadiusDp = 24.dp
                                        )
                                        .neoLightCardSurface(cornerRadius = 24.dp, isHighlighted = true, elevation = 6.dp)
                                        .clickable { insideLanguagesFolder = true }
                                        .padding(horizontal = 12.dp, vertical = 11.dp)
                                        .testTag("folders_item_languages"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(NeoLightColors.IconBoxSelectedBackground),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Language,
                                            contentDescription = null,
                                            tint = NeoLightColors.AccentBlue,
                                            modifier = Modifier.size(25.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(13.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = SongLanguageClassifier.LANGUAGES_ROOT_FOLDER_NAME,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontSize = 15.5.sp,
                                            color = NeoLightColors.InkPrimary,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = langSubtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontSize = 12.sp,
                                            color = NeoLightColors.InkSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = NeoLightColors.AccentBlue,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            } else {
                                val langColor = MaterialTheme.colorScheme.primary
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .springBounce(
                                            shadowColor = langColor,
                                            pressedScale = 0.97f,
                                            restingGlowAlpha = 0.14f,
                                            pressedGlowAlpha = 0.44f,
                                            glowSpreadDp = 7.dp,
                                            cornerRadiusDp = 12.dp
                                        )
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(width = 1.dp, color = langColor.copy(alpha = 0.55f), shape = RoundedCornerShape(12.dp))
                                        .clickable { insideLanguagesFolder = true }
                                        .testTag("folders_item_languages"),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(langColor.copy(alpha = 0.2f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Language,
                                                contentDescription = null,
                                                tint = langColor,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = SongLanguageClassifier.LANGUAGES_ROOT_FOLDER_NAME,
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = langSubtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = langColor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    items(
                        items = distinctGroups,
                        key = { it.first },
                        contentType = { "group_row" }
                    ) { (groupName, songList) ->
                        val groupIcon = when (currentCat) {
                            LibraryCategory.ARTISTS -> Icons.Default.Person
                            LibraryCategory.ALBUMS -> Icons.Default.Album
                            LibraryCategory.FOLDERS -> if (insideLanguagesFolder) Icons.Default.Language else Icons.Default.Folder
                            LibraryCategory.GENRE -> Icons.Default.Category
                            LibraryCategory.ALBUM_ARTISTS -> Icons.Default.People
                            LibraryCategory.COMPILATIONS -> Icons.Default.Album
                            LibraryCategory.COMPOSERS -> Icons.Default.AutoStories
                            else -> Icons.Default.Audiotrack
                        }
                        val isLightTheme = MaterialTheme.colorScheme.background.luminance() > 0.5f
                        val groupColor = when (currentCat) {
                            LibraryCategory.ARTISTS -> if (isLightTheme) Color(0xFF7C3AED) else PurpleNeon
                            LibraryCategory.ALBUMS -> if (isLightTheme) Color(0xFF0284C7) else Color(0xFF38BDF8)
                            LibraryCategory.FOLDERS -> if (isLightTheme) Color(0xFF059669) else Color(0xFF10B981)
                            LibraryCategory.GENRE -> if (isLightTheme) Color(0xFFD97706) else Color(0xFFF59E0B)
                            LibraryCategory.ALBUM_ARTISTS -> if (isLightTheme) Color(0xFF9333EA) else Color(0xFFA855F7)
                            LibraryCategory.COMPILATIONS -> if (isLightTheme) Color(0xFFDB2777) else Color(0xFFEC4899)
                            LibraryCategory.COMPOSERS -> if (isLightTheme) Color(0xFF0891B2) else Color(0xFF06B6D4)
                            else -> MaterialTheme.colorScheme.primary
                        }

                        if (isNeoLight) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .springBounce(
                                        shadowColor = NeoLightColors.LightBlueOutlineActive,
                                        pressedScale = 0.97f,
                                        restingGlowAlpha = 0.08f,
                                        pressedGlowAlpha = 0.42f,
                                        glowSpreadDp = 7.dp,
                                        cornerRadiusDp = 24.dp
                                    )
                                    .neoLightCardSurface(cornerRadius = 24.dp, isHighlighted = false, elevation = 5.dp)
                                    .clickable { selectedGroupFilter = groupName }
                                    .padding(horizontal = 12.dp, vertical = 11.dp)
                                    .testTag("${currentCat.name.lowercase()}_item_$groupName"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(NeoLightColors.IconBoxBackground),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = groupIcon,
                                        contentDescription = null,
                                        tint = NeoLightColors.NotePurple,
                                        modifier = Modifier.size(25.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(13.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = groupName,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontSize = 15.5.sp,
                                        color = NeoLightColors.InkPrimary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${songList.size} ${if (songList.size == 1) "track" else "tracks"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontSize = 12.5.sp,
                                        color = NeoLightColors.InkSecondary
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = NeoLightColors.InkIcon,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        } else {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .springBounce(
                                        shadowColor = groupColor,
                                        pressedScale = 0.97f,
                                        restingGlowAlpha = 0.10f,
                                        pressedGlowAlpha = 0.42f,
                                        glowSpreadDp = 7.dp,
                                        cornerRadiusDp = 12.dp
                                    )
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(width = 1.dp, color = MaterialTheme.colorScheme.outline, shape = RoundedCornerShape(12.dp))
                                    .clickable { selectedGroupFilter = groupName }
                                    .testTag("${currentCat.name.lowercase()}_item_$groupName"),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(groupColor.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = groupIcon,
                                            contentDescription = null,
                                            tint = groupColor,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = groupName,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${songList.size} ${if (songList.size == 1) "track" else "tracks"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.Audiotrack,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        // View 2: Song Lists (Songs, Favorites, or drilled-down Group Filter)
        else {

            var lastScrolledTrigger by remember { mutableLongStateOf(0L) }

            // When returning from Now Playing screen (or requested to reveal current song),
            // auto-scroll immediately so the currently playing song is visible without any manual scrolling
            LaunchedEffect(scrollToCurrentSongTrigger, currentSong?.id, effectiveDisplaySongs.size) {
                if (scrollToCurrentSongTrigger > 0L && scrollToCurrentSongTrigger != lastScrolledTrigger && currentSong != null && effectiveDisplaySongs.isNotEmpty()) {
                    val targetSongIndex = effectiveDisplaySongs.indexOfFirst { it.id == currentSong.id }
                    if (targetSongIndex >= 0) {
                        lastScrolledTrigger = scrollToCurrentSongTrigger
                        val listIndex = if (currentCat == LibraryCategory.MOST_PLAYED) targetSongIndex + 1 else targetSongIndex
                        val scrollIndex = (listIndex - 2).coerceAtLeast(0)
                        songListState.scrollToItem(scrollIndex)
                    }
                }
            }

            var scanLoadingTimeout by remember { mutableStateOf(false) }
            LaunchedEffect(isScanning) {
                if (isScanning) {
                    scanLoadingTimeout = false
                    kotlinx.coroutines.delay(1200L)
                    scanLoadingTimeout = true
                } else {
                    scanLoadingTimeout = false
                }
            }

            if (effectiveDisplaySongs.isEmpty()) {
                if (isLoadingLibrary || (isScanning && !scanLoadingTimeout)) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Loading your music library...",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Please wait a moment",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    val needsPermissionInSongs = !hasStoragePermission &&
                        currentCat == LibraryCategory.SONGS &&
                        searchQuery.isEmpty() &&
                        selectedGroupFilter == null
                    val canRescanInSongs = hasStoragePermission &&
                        currentCat == LibraryCategory.SONGS &&
                        searchQuery.isEmpty() &&
                        selectedGroupFilter == null
                    EmptyPlaceholder(
                        message = when {
                            currentCat == LibraryCategory.MOST_PLAYED -> "No tracks played yet"
                            currentCat == LibraryCategory.FAVORITES || currentCat == LibraryCategory.PLAYLISTS -> "No favorite songs yet"
                            searchQuery.isNotEmpty() -> "No results found for '$searchQuery'"
                            needsPermissionInSongs -> "Storage Permission Needed"
                            else -> "No songs found"
                        },
                        subMessage = when {
                            currentCat == LibraryCategory.MOST_PLAYED -> "Songs will appear here after being played for at least 1 minute"
                            currentCat == LibraryCategory.FAVORITES || currentCat == LibraryCategory.PLAYLISTS -> "Tap the heart icon on any song to save it here"
                            searchQuery.isNotEmpty() -> "No matching songs found"
                            needsPermissionInSongs -> "Grant audio access to load your offline songs"
                            else -> "Tap Rescan to reload your audio library"
                        },
                        hasPermissionButton = needsPermissionInSongs,
                        onRequestPermission = onRequestPermissionClick,
                        hasRescanButton = canRescanInSongs,
                        onRescanClick = onRescanClick
                    )
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyColumn(
                        state = songListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("song_list_view"),
                        contentPadding = PaddingValues(
                            top = if (isNeoLight) 4.dp else 0.dp,
                            bottom = 120.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(if (isNeoLight) 12.dp else 2.dp)
                    ) {
                        if (currentCat == LibraryCategory.MOST_PLAYED) {
                            item(key = "most_played_header") {
                                val isLightTheme = MaterialTheme.colorScheme.background.luminance() > 0.5f
                                val fireAccent = if (isLightTheme) Color(0xFFD97706) else Color(0xFFFF9100)
                                val fireBtnFg = if (fireAccent.luminance() > 0.45f) Color(0xFF080B14) else Color.White
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 4.dp),
                                    colors = CardDefaults.cardColors(containerColor = fireAccent.copy(alpha = 0.12f).compositeOver(MaterialTheme.colorScheme.surface)),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, fireAccent.copy(alpha = 0.35f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.LocalFireDepartment,
                                                contentDescription = null,
                                                tint = fireAccent,
                                                modifier = Modifier.size(24.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = "Most Played Tracks",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = fireAccent
                                                )
                                                Text(
                                                    text = "${effectiveDisplaySongs.size} tracks ranked by play count",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        if (effectiveDisplaySongs.isNotEmpty()) {
                                            Button(
                                                onClick = {
                                                    onSongClick(
                                                        effectiveDisplaySongs.first(),
                                                        effectiveDisplaySongs,
                                                        isScopedQueueContext
                                                    )
                                                },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = fireAccent,
                                                    contentColor = fireBtnFg
                                                ),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.PlayArrow,
                                                    contentDescription = null,
                                                    tint = fireBtnFg,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "Play #1",
                                                    color = fireBtnFg,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        items(
                            items = effectiveDisplaySongs,
                            key = { it.id },
                            contentType = { "song_row" }
                        ) { song ->
                            val isCurrent = currentSong?.id == song.id
                            val isPlayingCurrent = isPlaying && isCurrent
                            val isFav = favoriteIds.contains(song.id)

                            SongItemRow(
                                song = song,
                                isCurrentSong = isCurrent,
                                isPlaying = isPlayingCurrent,
                                isFavorite = isFav,
                                showPlayCount = currentCat == LibraryCategory.MOST_PLAYED,
                                onSongClick = { onSongClick(song, effectiveDisplaySongs, isScopedQueueContext) },
                                onToggleFavorite = { onToggleFavorite(song.id) },
                                onRenameClick = {
                                    songToRename = song
                                    renameTitleInput = song.title
                                    renameArtistInput = song.artist
                                },
                                onPickArtClick = {
                                    songForAlbumArt = song
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onSetLanguageClick = {
                                    songForLanguage = song
                                },
                                onDeleteClick = {
                                    songToDelete = song
                                }
                            )
                        }
                    }

                    // Speed Scroll circular handle on the right edge (only this button, nothing else)
                    if (effectiveDisplaySongs.size > 5) {
                        SpeedScrollHandle(
                            listState = songListState,
                            songs = effectiveDisplaySongs,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 2.dp, top = 20.dp, bottom = 126.dp)
                        )
                    }
                }
            }
        }
    }

    // Rename Song Dialog
    if (songToRename != null) {
        AlertDialog(
            onDismissRequest = { songToRename = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Rename Song", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Edit track title and artist details for your library:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = renameTitleInput,
                        onValueChange = { renameTitleInput = it },
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rename_song_title_input")
                    )
                    OutlinedTextField(
                        value = renameArtistInput,
                        onValueChange = { renameArtistInput = it },
                        label = { Text("Artist") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rename_song_artist_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = songToRename
                        if (target != null && renameTitleInput.isNotBlank()) {
                            onRenameSong(target.id, renameTitleInput, renameArtistInput)
                        }
                        songToRename = null
                    },
                    modifier = Modifier.testTag("save_rename_button")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { songToRename = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Set Song Language Dialog
    songForLanguage?.let { target ->
        AlertDialog(
            onDismissRequest = { songForLanguage = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Language,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Set Song Language", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = target.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    TextButton(
                        onClick = {
                            onSetSongLanguage(target.id, null)
                            songForLanguage = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Auto Detect (From Title)", modifier = Modifier.fillMaxWidth())
                    }
                    SongLanguage.entries.forEach { lang ->
                        TextButton(
                            onClick = {
                                onSetSongLanguage(target.id, lang)
                                songForLanguage = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(lang.displayName, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { songForLanguage = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Delete Song Confirmation Dialog
    if (songToDelete != null) {
        AlertDialog(
            onDismissRequest = { songToDelete = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Delete from Device?", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Text(
                    text = "Are you sure you want to permanently delete \"${songToDelete?.title}\" from your device storage? This cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = songToDelete
                        songToDelete = null
                        if (target != null) {
                            onDeleteSong(target.id)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_delete_button")
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.onError)
                }
            },
            dismissButton = {
                TextButton(onClick = { songToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun CategoryChip(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val selectedContentColor = if (activeColor.luminance() > 0.45f) Color(0xFF080B14) else Color.White
    val unselectedIconColor = if (com.example.model.contrastRatio(activeColor, MaterialTheme.colorScheme.surface) >= 3.2f) {
        activeColor
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    FilterChip(
        selected = isSelected,
        onClick = onClick,
        label = {
            CompositionLocalProvider(LocalBypassAppTextColorOverride provides true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isSelected) selectedContentColor else unselectedIconColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = title,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) selectedContentColor else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = activeColor,
            selectedLabelColor = selectedContentColor,
            containerColor = MaterialTheme.colorScheme.surface,
            labelColor = MaterialTheme.colorScheme.onSurface
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = isSelected,
            borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.78f),
            selectedBorderColor = activeColor,
            borderWidth = 1.dp,
            selectedBorderWidth = 1.5.dp
        ),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .springBounce(
                shadowColor = activeColor,
                pressedScale = 0.93f,
                restingGlowAlpha = if (isSelected) 0.20f else 0.06f,
                pressedGlowAlpha = 0.48f,
                glowSpreadDp = 6.dp,
                cornerRadiusDp = 10.dp
            )
            .testTag(testTag)
    )
}

@Composable
private fun EmptyPlaceholder(
    message: String,
    subMessage: String,
    hasPermissionButton: Boolean = false,
    onRequestPermission: () -> Unit = {},
    hasRescanButton: Boolean = false,
    onRescanClick: () -> Unit = {}
) {
    val isNeoLight = LocalIsNeoLight.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Default.FolderSpecial,
                contentDescription = null,
                tint = if (isNeoLight) NeoLightColors.NotePurple else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (isNeoLight) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subMessage,
                style = MaterialTheme.typography.bodySmall,
                color = if (isNeoLight) NeoLightColors.InkSecondary else MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (hasPermissionButton) {
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = onRequestPermission,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isNeoLight) NeoLightColors.AccentBlue else MaterialTheme.colorScheme.primary
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "Grant Storage Permission",
                        color = if (isNeoLight) Color.White else MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else if (hasRescanButton) {
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = onRescanClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isNeoLight) NeoLightColors.AccentBlue else MaterialTheme.colorScheme.primary
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "Rescan Audio Library",
                        color = if (isNeoLight) Color.White else MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SongItemRow(
    song: Song,
    isCurrentSong: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    showPlayCount: Boolean = false,
    onSongClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRenameClick: () -> Unit,
    onPickArtClick: () -> Unit,
    onSetLanguageClick: () -> Unit = {},
    onDeleteClick: () -> Unit
) {
    val isNeoLight = LocalIsNeoLight.current
    var menuExpanded by remember { mutableStateOf(false) }

    val containerModifier = if (isNeoLight) {
        Modifier
            .fillMaxWidth()
            .springBounce(
                shadowColor = if (isCurrentSong) NeoLightColors.LightBlueOutlineActive else NeoLightColors.LightBlueOutline,
                pressedScale = 0.97f,
                restingGlowAlpha = if (isCurrentSong) 0.16f else 0.06f,
                pressedGlowAlpha = 0.40f,
                glowSpreadDp = 6.dp,
                cornerRadiusDp = 24.dp
            )
            .neoLightCardSurface(
                cornerRadius = 24.dp,
                isHighlighted = isCurrentSong,
                elevation = if (isCurrentSong) 7.dp else 5.dp
            )
            .combinedClickable(
                onClick = onSongClick,
                onLongClick = { menuExpanded = true }
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("song_item_${song.id}")
    } else {
        Modifier
            .fillMaxWidth()
            .springBounce(
                shadowColor = MaterialTheme.colorScheme.primary,
                pressedScale = 0.98f,
                restingGlowAlpha = if (isCurrentSong) 0.12f else 0.0f,
                pressedGlowAlpha = 0.36f,
                glowSpreadDp = 5.dp,
                cornerRadiusDp = 12.dp
            )
            .combinedClickable(
                onClick = onSongClick,
                onLongClick = { menuExpanded = true }
            )
            .background(
                if (isCurrentSong) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                } else {
                    Color.Transparent
                }
            )
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("song_item_${song.id}")
    }

    Box(modifier = containerModifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Track Art Thumbnail or Equalizer animation
            val artUri = song.albumArtUri
            var artLoadFailed by remember(song.id, artUri) { mutableStateOf(false) }
            var artLoadedSuccessfully by remember(song.id, artUri) { mutableStateOf(false) }
            val hasDisplayableArt = artUri != null && !artLoadFailed
            val thumbSize = if (isNeoLight) 52.dp else 46.dp
            val thumbCorner = if (isNeoLight) 14.dp else 8.dp
            Box(
                modifier = Modifier
                    .size(thumbSize)
                    .clip(RoundedCornerShape(thumbCorner))
                    .background(
                        when {
                            isNeoLight && !artLoadedSuccessfully -> NeoLightColors.IconBoxBackground
                            !artLoadedSuccessfully -> Color.Transparent
                            isCurrentSong -> MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (!artLoadedSuccessfully && !isPlaying) {
                    if (isNeoLight) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = "Track",
                            tint = NeoLightColors.NotePurple,
                            modifier = Modifier.size(26.dp)
                        )
                    } else {
                        ThemedMusicNoteIcon(
                            size = 26.dp,
                            tint = MaterialTheme.colorScheme.primary,
                            contentDescription = "Track"
                        )
                    }
                }

                if (hasDisplayableArt) {
                    val context = LocalContext.current
                    val imageLoader = remember(context) { AppImageLoader.get(context) }
                    val imageRequest = remember(artUri) {
                        ImageRequest.Builder(context)
                            .data(artUri)
                            .size(96, 96)
                            .crossfade(false)
                            .memoryCacheKey("art_thumb_${song.id}_${artUri}")
                            .diskCacheKey("art_disk_${song.id}_${artUri}")
                            .build()
                    }
                    AsyncImage(
                        model = imageRequest,
                        imageLoader = imageLoader,
                        contentDescription = song.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        onSuccess = { result ->
                            val drawable = result.result.drawable
                            if (drawable.intrinsicWidth > 4 && drawable.intrinsicHeight > 4) {
                                artLoadedSuccessfully = true
                            } else {
                                artLoadFailed = true
                            }
                        },
                        onError = {
                            artLoadedSuccessfully = false
                            artLoadFailed = true
                        }
                    )
                }

                if (isPlaying) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                if (artLoadedSuccessfully) Color.Black.copy(alpha = 0.42f)
                                else Color.Transparent
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        EqualizerBars(
                            isPlaying = true,
                            barColor = when {
                                artLoadedSuccessfully -> Color.White
                                isNeoLight -> NeoLightColors.AccentBlue
                                else -> MaterialTheme.colorScheme.primary
                            },
                            maxHeight = 18.dp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(if (isNeoLight) 13.dp else 14.dp))

            // Song Title & Artist + Play Count / Duration info
            Column(
                modifier = Modifier
                    .weight(1f)
                    .background(Color.Transparent)
            ) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontSize = if (isNeoLight) 15.5.sp else MaterialTheme.typography.bodyLarge.fontSize,
                    color = when {
                        isNeoLight && isCurrentSong -> NeoLightColors.AccentBlue
                        isNeoLight -> NeoLightColors.InkPrimary
                        isCurrentSong -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    fontWeight = when {
                        isNeoLight -> FontWeight.Bold
                        isCurrentSong -> FontWeight.Bold
                        else -> FontWeight.Medium
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (showPlayCount) {
                        val isLightTheme = MaterialTheme.colorScheme.background.luminance() > 0.5f
                        Text(
                            text = "🔥 ${song.playCount} ${if (song.playCount == 1) "play" else "plays"}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isLightTheme || isNeoLight) Color(0xFFD97706) else Color(0xFFFF9100)
                        )
                        Text(
                            text = " • ",
                            fontSize = 11.sp,
                            color = if (isNeoLight) NeoLightColors.InkSecondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = if (isNeoLight) {
                            "${song.artist.ifBlank { "Unknown Artist" }} • ${song.formattedDuration}"
                        } else {
                            "${song.artist} • ${song.album}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = if (isNeoLight) 12.5.sp else MaterialTheme.typography.bodySmall.fontSize,
                        color = if (isNeoLight) NeoLightColors.InkSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (isNeoLight) {
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("song_fav_${song.id}")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = if (isFavorite) "Remove from Favorites" else "Add to Favorites",
                        tint = if (isFavorite) NeoLightColors.HeartRed else NeoLightColors.InkIcon,
                        modifier = Modifier.size(21.dp)
                    )
                }
            } else {
                // Duration
                Text(
                    text = song.formattedDuration,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }

            // Three-Dots Option Menu Button (and Long-Press Context Menu)
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier
                        .size(if (isNeoLight) 40.dp else 48.dp)
                        .testTag("song_more_options_${song.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Song options",
                        tint = if (isNeoLight) NeoLightColors.InkIcon else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                ) {
                        DropdownMenuItem(
                            text = { Text("Play Song") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onSongClick()
                            },
                            modifier = Modifier.testTag("menu_play_${song.id}")
                        )
                        DropdownMenuItem(
                            text = { Text(if (isFavorite) "Remove from Favorites" else "Add to Favorites") },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = null,
                                    tint = if (isFavorite) Color(0xFFEF4444) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onToggleFavorite()
                            },
                            modifier = Modifier.testTag("menu_fav_${song.id}")
                        )
                        DropdownMenuItem(
                            text = { Text("Rename Song") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onRenameClick()
                            },
                            modifier = Modifier.testTag("menu_rename_${song.id}")
                        )
                        DropdownMenuItem(
                            text = { Text("Add / Change Album Art") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Image,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onPickArtClick()
                            },
                            modifier = Modifier.testTag("menu_art_${song.id}")
                        )
                        DropdownMenuItem(
                            text = { Text("Set Language") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Language,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onSetLanguageClick()
                            },
                            modifier = Modifier.testTag("menu_language_${song.id}")
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Delete Song",
                                    color = MaterialTheme.colorScheme.error
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDeleteClick()
                            },
                            modifier = Modifier.testTag("menu_delete_${song.id}")
                        )
                }
            }
        }
    }
}

@Composable
fun SongSortDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    selectedOption: SongSortOption,
    onOptionSelected: (SongSortOption) -> Unit,
    palette: AppThemePalette,
    modifier: Modifier = Modifier
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
            .testTag("sort_dropdown_menu")
    ) {
        SongSortOption.values().forEach { option ->
            val isSelected = option == selectedOption
            DropdownMenuItem(
                text = {
                    Text(
                        text = option.displayName,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 14.sp
                    )
                },
                onClick = {
                    onOptionSelected(option)
                    onDismissRequest()
                },
                leadingIcon = if (isSelected) {
                    {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else null,
                modifier = Modifier.testTag("sort_option_${option.name}")
            )
        }
    }
}

@Composable
private fun SpeedScrollHandle(
    listState: androidx.compose.foundation.lazy.LazyListState,
    songs: List<Song>,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    var isDragging by remember { mutableStateOf(false) }
    var letterPreview by remember { mutableStateOf("") }
    var trackHeightPx by remember { mutableFloatStateOf(1f) }

    val totalItems = songs.size
    val latestSongs by rememberUpdatedState(songs)
    val latestTotalItems by rememberUpdatedState(totalItems)
    val firstVisible = listState.firstVisibleItemIndex
    val progress = if (totalItems > 1) {
        (firstVisible.toFloat() / (totalItems - 1).toFloat()).coerceIn(0f, 1f)
    } else 0f

    val density = LocalDensity.current
    val buttonSizeDp = 42.dp
    val buttonSizePx = with(density) { buttonSizeDp.toPx() }

    Box(
        modifier = modifier
            .width(48.dp)
            .fillMaxHeight(0.70f)
            .onGloballyPositioned { coordinates ->
                trackHeightPx = coordinates.size.height.toFloat().coerceAtLeast(1f)
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { offset ->
                        val count = latestTotalItems
                        if (count <= 1) return@detectVerticalDragGestures
                        isDragging = true
                        val fraction = (offset.y / trackHeightPx).coerceIn(0f, 1f)
                        val target = (fraction * (count - 1)).toInt().coerceIn(0, count - 1)
                        letterPreview = latestSongs.getOrNull(target)?.title?.firstOrNull()?.uppercaseChar()?.toString() ?: "#"
                        coroutineScope.launch {
                            if (latestTotalItems > 1 && target in 0 until latestTotalItems) {
                                try {
                                    listState.scrollToItem(target)
                                } catch (_: Throwable) {}
                            }
                        }
                    },
                    onDragEnd = { isDragging = false },
                    onDragCancel = { isDragging = false },
                    onVerticalDrag = { change, _ ->
                        val count = latestTotalItems
                        if (count <= 1) {
                            isDragging = false
                            return@detectVerticalDragGestures
                        }
                        change.consume()
                        val fraction = (change.position.y / trackHeightPx).coerceIn(0f, 1f)
                        val target = (fraction * (count - 1)).toInt().coerceIn(0, count - 1)
                        letterPreview = latestSongs.getOrNull(target)?.title?.firstOrNull()?.uppercaseChar()?.toString() ?: "#"
                        coroutineScope.launch {
                            if (latestTotalItems > 1 && target in 0 until latestTotalItems) {
                                try {
                                    listState.scrollToItem(target)
                                } catch (_: Throwable) {}
                            }
                        }
                    }
                )
            }
            .testTag("speed_scroll_handle")
    ) {
        val maxOffset = (trackHeightPx - buttonSizePx).coerceAtLeast(0f)
        val thumbTopOffsetPx = (progress * maxOffset).coerceIn(0f, maxOffset)

        val isNeoLight = LocalIsNeoLight.current
        // Floating letter bubble tooltip while dragging
        if (isDragging && letterPreview.isNotBlank()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(
                        top = with(density) { (thumbTopOffsetPx - 6f).coerceAtLeast(0f).toDp() },
                        end = 52.dp
                    )
                    .size(44.dp)
                    .shadow(6.dp, CircleShape)
                    .clip(CircleShape)
                    .background(if (isNeoLight) NeoLightColors.CardTop else MaterialTheme.colorScheme.surfaceVariant)
                    .border(
                        1.5.dp,
                        if (isNeoLight) NeoLightColors.LightBlueOutlineActive else MaterialTheme.colorScheme.primary,
                        CircleShape
                    )
            ) {
                Text(
                    text = letterPreview,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isNeoLight) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.onSurface,
                    fontSize = 18.sp
                )
            }
        }

        // Circular Speed-Scroll Button adapted to current theme
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = with(density) { thumbTopOffsetPx.toDp() })
                .size(buttonSizeDp)
                .shadow(elevation = 4.dp, shape = CircleShape, spotColor = Color.Black.copy(alpha = 0.45f))
                .clip(CircleShape)
                .background(if (isNeoLight) NeoLightColors.CardTop else MaterialTheme.colorScheme.surfaceVariant)
                .border(
                    BorderStroke(
                        1.2.dp,
                        if (isNeoLight) NeoLightColors.LightBlueOutline else MaterialTheme.colorScheme.outline
                    ),
                    CircleShape
                )
                .testTag("speed_scroll_button")
        ) {
            // Visual elements: Up chevron, Dot, Down chevron
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowUp,
                    contentDescription = "Scroll up",
                    tint = if (isNeoLight) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.height(1.dp))
                Box(
                    modifier = Modifier
                        .size(3.5.dp)
                        .clip(CircleShape)
                        .background(if (isNeoLight) NeoLightColors.AccentBlue else MaterialTheme.colorScheme.primary)
                )
                Spacer(modifier = Modifier.height(1.dp))
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Scroll down",
                    tint = if (isNeoLight) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(16.dp)
                )
            }

            // Interactive top half (tap to scroll up)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.5f)
                    .align(Alignment.TopCenter)
                    .clickable {
                        coroutineScope.launch {
                            val target = (listState.firstVisibleItemIndex - 15).coerceAtLeast(0)
                            listState.animateScrollToItem(target)
                        }
                    }
            )

            // Interactive bottom half (tap to scroll down)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.5f)
                    .align(Alignment.BottomCenter)
                    .clickable {
                        coroutineScope.launch {
                            val maxIdx = (totalItems - 1).coerceAtLeast(0)
                            val target = (listState.firstVisibleItemIndex + 15).coerceAtMost(maxIdx)
                            listState.animateScrollToItem(target)
                        }
                    }
            )
        }
    }
}

