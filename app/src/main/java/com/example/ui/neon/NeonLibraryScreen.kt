package com.example.ui.neon

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.AlertDialog
import com.example.ui.components.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import com.example.ui.components.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import com.example.ui.components.Text
import com.example.ui.components.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.model.CategoryIndex
import com.example.model.LibraryCategory
import com.example.model.Song
import com.example.model.SongSortOption
import com.example.ui.components.EqualizerBars
import com.example.ui.components.ThemedMusicNoteIcon
import com.example.ui.components.springBounce
import com.example.util.AppImageLoader
import com.example.util.SongLanguage
import com.example.util.SongLanguageClassifier

private enum class NeonHubSection {
    HUB,
    ALL_TRACKS,
    CATEGORY_LIST
}

@Composable
fun NeonLibraryScreen(
    songs: List<Song>,
    filteredSongs: List<Song>,
    sortedSongs: List<Song> = songs,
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
    sortOption: SongSortOption = SongSortOption.DATE_ADDED_DESC,
    onSortOptionSelected: (SongSortOption) -> Unit = {},
    onSearchChange: (String) -> Unit,
    onSongClick: (Song, List<Song>, Boolean) -> Unit,
    onShuffleAllClick: (List<Song>, Boolean) -> Unit,
    onRescanClick: () -> Unit,
    onRequestPermissionClick: () -> Unit,
    onToggleFavorite: (Long) -> Unit = {},
    onRenameSong: (Long, String, String) -> Unit = { _, _, _ -> },
    onDeleteSong: (Long) -> Unit = {},
    onSetCustomAlbumArt: (Long, Uri) -> Unit = { _, _ -> },
    onSetSongLanguage: (Long, SongLanguage?) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    var hubSection by remember { mutableStateOf(NeonHubSection.HUB) }
    var selectedCategory by remember { mutableStateOf(LibraryCategory.SONGS) }
    var selectedGroupFilter by remember { mutableStateOf<String?>(null) }
    var insideLanguagesFolder by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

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

    var songToRename by remember { mutableStateOf<Song?>(null) }
    var renameTitleInput by remember { mutableStateOf("") }
    var renameArtistInput by remember { mutableStateOf("") }
    var songForLanguage by remember { mutableStateOf<Song?>(null) }
    var songToDelete by remember { mutableStateOf<Song?>(null) }

    // Sync external drawer category selection
    LaunchedEffect(categoryEventId) {
        if (categoryEventId > 0L) {
            selectedCategory = activeCategory
            selectedGroupFilter = null
            insideLanguagesFolder = false
            hubSection = if (activeCategory == LibraryCategory.SONGS) {
                NeonHubSection.ALL_TRACKS
            } else {
                NeonHubSection.CATEGORY_LIST
            }
        }
    }

    BackHandler(enabled = hubSection != NeonHubSection.HUB || selectedGroupFilter != null || insideLanguagesFolder || searchQuery.isNotBlank()) {
        when {
            searchQuery.isNotBlank() -> onSearchChange("")
            selectedGroupFilter != null -> selectedGroupFilter = null
            insideLanguagesFolder -> insideLanguagesFolder = false
            else -> {
                hubSection = NeonHubSection.HUB
                selectedCategory = LibraryCategory.SONGS
            }
        }
    }

    val effectiveSongs = remember(filteredSongs, sortedSongs, songs, searchQuery) {
        when {
            filteredSongs.isNotEmpty() || searchQuery.isNotBlank() -> filteredSongs
            sortedSongs.isNotEmpty() -> sortedSongs
            else -> songs
        }
    }

    val artistsList = remember(categoryIndex, effectiveSongs) {
        categoryIndex.artistsList.ifEmpty {
            effectiveSongs.groupBy { it.artist.ifBlank { "Unknown Artist" } }
                .map { (k, v) -> k to v }
                .sortedByDescending { it.second.size }
        }
    }
    val albumsList = remember(categoryIndex, effectiveSongs) {
        categoryIndex.albumsList.ifEmpty {
            effectiveSongs.groupBy { it.album.ifBlank { "Unknown Album" } }
                .map { (k, v) -> k to v }
                .sortedByDescending { it.second.size }
        }
    }
    val genresList = remember(categoryIndex, effectiveSongs) {
        categoryIndex.genresList.ifEmpty {
            effectiveSongs.groupBy { it.genre.ifBlank { "General" } }
                .map { (k, v) -> k to v }
                .sortedByDescending { it.second.size }
        }
    }
    val foldersList = remember(categoryIndex, effectiveSongs) {
        categoryIndex.foldersList.ifEmpty {
            effectiveSongs.groupBy { it.folder.ifBlank { "Music" } }
                .map { (k, v) -> k to v }
                .sortedBy { it.first.lowercase() }
        }
    }
    val languageFoldersList = remember(categoryIndex.languageFoldersList) {
        categoryIndex.languageFoldersList
    }

    val hubListState = rememberLazyListState()
    val groupedListState = rememberLazyListState()
    val listState = rememberLazyListState()

    NeonFrostedBackdrop(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp)
        ) {
            Spacer(modifier = Modifier.height(4.dp))
            NeonGlowingSearchBar(
                query = searchQuery,
                placeholder = "Search library...",
                onQueryChange = onSearchChange,
                testTag = "search_bar_input"
            )
            Spacer(modifier = Modifier.height(14.dp))

            if (!hasStoragePermission && songs.isEmpty() && !isLoadingLibrary && !isScanning) {
                NeonPermissionCard(
                    onRequestPermissionClick = onRequestPermissionClick
                )
                return@Column
            }

            // Show hub cards matching Screenshot 1 when at top-level and no active search
            if (hubSection == NeonHubSection.HUB && searchQuery.isBlank()) {
                val firstArtist = artistsList.firstOrNull()?.first
                val firstGenre = genresList.firstOrNull()?.first

                LazyColumn(
                    state = hubListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "neon_hub_playlists", contentType = "hub_card") {
                        NeonLibraryHubCard(
                            title = "PLAYLISTS",
                            subtitle = if (favoriteIds.isNotEmpty()) {
                                "${favoriteIds.size} saved favorite tracks"
                            } else {
                                "Favorites & quick playlists"
                            },
                            glyph = NeonCategoryGlyphType.PLAYLISTS,
                            testTag = "neon_card_playlists",
                            onClick = {
                                selectedCategory = LibraryCategory.PLAYLISTS
                                selectedGroupFilter = null
                                hubSection = NeonHubSection.CATEGORY_LIST
                            }
                        )
                    }
                    item(key = "neon_hub_artists", contentType = "hub_card") {
                        NeonLibraryHubCard(
                            title = "ARTISTS",
                            subtitle = if (!firstArtist.isNullOrBlank()) {
                                "$firstArtist, and others..."
                            } else {
                                "Browse all artists (${artistsList.size})"
                            },
                            glyph = NeonCategoryGlyphType.ARTISTS,
                            testTag = "neon_card_artists",
                            onClick = {
                                selectedCategory = LibraryCategory.ARTISTS
                                selectedGroupFilter = null
                                hubSection = NeonHubSection.CATEGORY_LIST
                            }
                        )
                    }
                    item(key = "neon_hub_albums", contentType = "hub_card") {
                        NeonLibraryHubCard(
                            title = "ALBUMS",
                            subtitle = "All available albums (${albumsList.size})",
                            glyph = NeonCategoryGlyphType.ALBUMS,
                            testTag = "neon_card_albums",
                            onClick = {
                                selectedCategory = LibraryCategory.ALBUMS
                                selectedGroupFilter = null
                                hubSection = NeonHubSection.CATEGORY_LIST
                            }
                        )
                    }
                    item(key = "neon_hub_favorites", contentType = "hub_card") {
                        NeonLibraryHubCard(
                            title = "FAVORITES",
                            subtitle = if (favoriteIds.isNotEmpty()) {
                                "Your liked tracks (${favoriteIds.size})"
                            } else {
                                "Your liked tracks"
                            },
                            glyph = NeonCategoryGlyphType.FAVORITES,
                            testTag = "neon_card_favorites",
                            onClick = {
                                selectedCategory = LibraryCategory.FAVORITES
                                selectedGroupFilter = null
                                hubSection = NeonHubSection.CATEGORY_LIST
                            }
                        )
                    }
                    item(key = "neon_hub_downloads", contentType = "hub_card") {
                        NeonLibraryHubCard(
                            title = "DOWNLOADS",
                            subtitle = "For offline listening (${songs.size} tracks)",
                            glyph = NeonCategoryGlyphType.DOWNLOADS,
                            testTag = "neon_card_downloads",
                            onClick = {
                                selectedCategory = LibraryCategory.SONGS
                                selectedGroupFilter = null
                                hubSection = NeonHubSection.ALL_TRACKS
                            }
                        )
                    }
                    item(key = "neon_hub_genres", contentType = "hub_card") {
                        NeonLibraryHubCard(
                            title = "GENRES",
                            subtitle = if (!firstGenre.isNullOrBlank()) {
                                "$firstGenre, and others..."
                            } else {
                                "Browse all genres (${genresList.size})"
                            },
                            glyph = NeonCategoryGlyphType.GENRES,
                            testTag = "neon_card_genres",
                            onClick = {
                                selectedCategory = LibraryCategory.GENRE
                                selectedGroupFilter = null
                                hubSection = NeonHubSection.CATEGORY_LIST
                            }
                        )
                    }
                }
            } else {
                // Drill-down Header Row (Back + Title + Shuffle / Rescan / Sort)
                val activeGroupFilter = selectedGroupFilter
                val headerTitle = when {
                    searchQuery.isNotBlank() -> "Search Results (${effectiveSongs.size})"
                    activeGroupFilter != null -> activeGroupFilter
                    insideLanguagesFolder -> SongLanguageClassifier.LANGUAGES_ROOT_FOLDER_NAME
                    hubSection == NeonHubSection.ALL_TRACKS -> "Offline Songs (${effectiveSongs.size})"
                    else -> selectedCategory.title
                }

                val showingGroupedList = searchQuery.isBlank() &&
                    selectedGroupFilter == null &&
                    hubSection == NeonHubSection.CATEGORY_LIST &&
                    selectedCategory in listOf(
                        LibraryCategory.ARTISTS,
                        LibraryCategory.ALBUMS,
                        LibraryCategory.GENRE,
                        LibraryCategory.FOLDERS,
                        LibraryCategory.ALBUM_ARTISTS,
                        LibraryCategory.COMPILATIONS,
                        LibraryCategory.COMPOSERS
                    )
                val groups: List<Pair<String, List<Song>>> = remember(
                    selectedCategory, insideLanguagesFolder, artistsList, albumsList, genresList, foldersList, languageFoldersList, effectiveSongs
                ) {
                    when (selectedCategory) {
                        LibraryCategory.ARTISTS -> artistsList
                        LibraryCategory.ALBUMS, LibraryCategory.COMPILATIONS -> albumsList
                        LibraryCategory.GENRE -> genresList
                        LibraryCategory.FOLDERS -> if (insideLanguagesFolder) languageFoldersList else foldersList
                        LibraryCategory.ALBUM_ARTISTS -> effectiveSongs.groupBy {
                            it.albumArtist.ifBlank { it.artist.ifBlank { "Unknown Artist" } }
                        }.map { it.key to it.value }.sortedByDescending { it.second.size }
                        LibraryCategory.COMPOSERS -> effectiveSongs.groupBy {
                            it.composer.ifBlank { "Unknown Composer" }
                        }.map { it.key to it.value }.sortedByDescending { it.second.size }
                        else -> emptyList()
                    }.distinctBy { it.first }
                }
                val songsToShow = remember(
                    searchQuery, effectiveSongs, selectedCategory, selectedGroupFilter, insideLanguagesFolder, favoriteIds, categoryIndex
                ) {
                    if (searchQuery.isNotBlank()) {
                        effectiveSongs
                    } else if (selectedGroupFilter != null) {
                        when (selectedCategory) {
                            LibraryCategory.ARTISTS -> effectiveSongs.filter {
                                it.artist.ifBlank { "Unknown Artist" } == selectedGroupFilter
                            }
                            LibraryCategory.ALBUMS, LibraryCategory.COMPILATIONS -> effectiveSongs.filter {
                                it.album.ifBlank { "Unknown Album" } == selectedGroupFilter
                            }
                            LibraryCategory.GENRE -> effectiveSongs.filter {
                                it.genre.ifBlank { "General" } == selectedGroupFilter
                            }
                            LibraryCategory.FOLDERS -> if (insideLanguagesFolder) {
                                categoryIndex.languageSongsMap[selectedGroupFilter].orEmpty()
                            } else {
                                effectiveSongs.filter {
                                    it.folder.ifBlank { "Music" } == selectedGroupFilter
                                }
                            }
                            LibraryCategory.ALBUM_ARTISTS -> effectiveSongs.filter {
                                it.albumArtist.ifBlank { it.artist.ifBlank { "Unknown Artist" } } == selectedGroupFilter
                            }
                            LibraryCategory.COMPOSERS -> effectiveSongs.filter {
                                it.composer.ifBlank { "Unknown Composer" } == selectedGroupFilter
                            }
                            else -> effectiveSongs
                        }
                    } else {
                        when (selectedCategory) {
                            LibraryCategory.FAVORITES, LibraryCategory.PLAYLISTS -> effectiveSongs.filter {
                                favoriteIds.contains(it.id)
                            }
                            LibraryCategory.MOST_PLAYED -> effectiveSongs.filter { it.playCount > 0 }
                                .sortedByDescending { it.playCount }
                            else -> effectiveSongs
                        }
                    }.distinctBy { it.id }
                }
                val isScopedQueueContext = selectedCategory != LibraryCategory.SONGS ||
                    selectedGroupFilter != null ||
                    insideLanguagesFolder ||
                    searchQuery.isNotBlank()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                when {
                                    searchQuery.isNotBlank() -> onSearchChange("")
                                    selectedGroupFilter != null -> selectedGroupFilter = null
                                    insideLanguagesFolder -> insideLanguagesFolder = false
                                    else -> {
                                        hubSection = NeonHubSection.HUB
                                        selectedCategory = LibraryCategory.SONGS
                                    }
                                }
                            }
                            .padding(vertical = 4.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = NeonUiColors.PurpleNeon,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = headerTitle,
                            color = NeonUiColors.InkPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                val shuffleQueue = if (showingGroupedList) {
                                    groups.flatMap { it.second }.distinctBy { it.id }.ifEmpty { effectiveSongs }
                                } else {
                                    songsToShow.ifEmpty { effectiveSongs }
                                }
                                onShuffleAllClick(shuffleQueue, isScopedQueueContext)
                            },
                            modifier = Modifier.size(36.dp).testTag("neon_shuffle_all_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shuffle,
                                contentDescription = "Shuffle All",
                                tint = NeonUiColors.PurpleNeon,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onRescanClick,
                            modifier = Modifier.size(36.dp).testTag("neon_rescan_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = if (isScanning) "Scanning" else "Rescan",
                                tint = NeonUiColors.CyanBright,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { sortMenuExpanded = true },
                                modifier = Modifier.size(36.dp).testTag("neon_sort_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Sort,
                                    contentDescription = "Sort",
                                    tint = NeonUiColors.InkSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = sortMenuExpanded,
                                onDismissRequest = { sortMenuExpanded = false }
                            ) {
                                SongSortOption.entries.forEach { opt ->
                                    DropdownMenuItem(
                                        text = { Text(opt.displayName) },
                                        onClick = {
                                            sortMenuExpanded = false
                                            onSortOptionSelected(opt)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                if (showingGroupedList) {
                    val glyph = when (selectedCategory) {
                        LibraryCategory.ARTISTS, LibraryCategory.ALBUM_ARTISTS, LibraryCategory.COMPOSERS -> NeonCategoryGlyphType.ARTISTS
                        LibraryCategory.ALBUMS, LibraryCategory.COMPILATIONS -> NeonCategoryGlyphType.ALBUMS
                        LibraryCategory.FOLDERS -> NeonCategoryGlyphType.FOLDERS
                        else -> NeonCategoryGlyphType.GENRES
                    }

                    val showLanguagesRootCard = selectedCategory == LibraryCategory.FOLDERS && !insideLanguagesFolder
                    if (groups.isEmpty() && !showLanguagesRootCard) {
                        NeonEmptyStateCard(
                            if (isLoadingLibrary || isScanning) {
                                "Loading your music library..."
                            } else {
                                "No items found in ${selectedCategory.title}"
                            }
                        )
                    } else {
                        LazyColumn(
                            state = groupedListState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (showLanguagesRootCard) {
                                item(key = "neon_languages_root", contentType = "group_row") {
                                    NeonLibraryHubCard(
                                        title = SongLanguageClassifier.LANGUAGES_ROOT_FOLDER_NAME,
                                        subtitle = "Hindi • Bhojpuri • Nepali • English (${effectiveSongs.size} tracks)",
                                        glyph = NeonCategoryGlyphType.GENRES,
                                        onClick = { insideLanguagesFolder = true },
                                        testTag = "folders_item_languages"
                                    )
                                }
                            }
                            items(
                                items = groups,
                                key = { it.first },
                                contentType = { "group_row" }
                            ) { (groupName, groupSongs) ->
                                NeonLibraryHubCard(
                                    title = groupName,
                                    subtitle = "${groupSongs.size} ${if (groupSongs.size == 1) "track" else "tracks"}",
                                    glyph = glyph,
                                    onClick = { selectedGroupFilter = groupName }
                                )
                            }
                        }
                    }
                } else {
                    if (songsToShow.isEmpty()) {
                        NeonEmptyStateCard(
                            when {
                                isLoadingLibrary || isScanning -> "Loading your music library..."
                                selectedCategory == LibraryCategory.FAVORITES || selectedCategory == LibraryCategory.PLAYLISTS ->
                                    "No favorite songs yet — tap the heart icon on any track."
                                else -> "No tracks found."
                            }
                        )
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(
                                items = songsToShow,
                                key = { it.id },
                                contentType = { "song_row" }
                            ) { song ->
                                val isCurrent = currentSong?.id == song.id
                                NeonSongRow(
                                    song = song,
                                    isCurrent = isCurrent,
                                    isPlaying = isCurrent && isPlaying,
                                    isFavorite = favoriteIds.contains(song.id),
                                    onClick = { onSongClick(song, songsToShow, isScopedQueueContext) },
                                    onToggleFavorite = { onToggleFavorite(song.id) },
                                    onRenameClick = {
                                        songToRename = song
                                        renameTitleInput = song.title
                                        renameArtistInput = song.artist
                                    },
                                    onChangeArtClick = {
                                        songForAlbumArt = song
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    onSetLanguageClick = { songForLanguage = song },
                                    onDeleteClick = { songToDelete = song }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    songToRename?.let { target ->
        AlertDialog(
            onDismissRequest = { songToRename = null },
            title = { Text("Rename Track") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = renameTitleInput,
                        onValueChange = { renameTitleInput = it },
                        label = { Text("Title") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = renameArtistInput,
                        onValueChange = { renameArtistInput = it },
                        label = { Text("Artist") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRenameSong(
                            target.id,
                            renameTitleInput.ifBlank { target.title },
                            renameArtistInput.ifBlank { target.artist }
                        )
                        songToRename = null
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { songToRename = null }) { Text("Cancel") }
            }
        )
    }

    songForLanguage?.let { target ->
        AlertDialog(
            onDismissRequest = { songForLanguage = null },
            title = { Text("Set Song Language") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = target.title,
                        fontSize = 12.sp,
                        color = NeonUiColors.InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    TextButton(
                        onClick = {
                            onSetSongLanguage(target.id, null)
                            songForLanguage = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Auto Detect (From Title)", modifier = Modifier.fillMaxWidth()) }
                    SongLanguage.entries.forEach { lang ->
                        TextButton(
                            onClick = {
                                onSetSongLanguage(target.id, lang)
                                songForLanguage = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(lang.displayName, modifier = Modifier.fillMaxWidth()) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { songForLanguage = null }) { Text("Cancel") }
            }
        )
    }

    songToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { songToDelete = null },
            title = { Text("Delete Track") },
            text = { Text("Delete \"${target.title}\" from device?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val targetId = target.id
                        songToDelete = null
                        onDeleteSong(targetId)
                    }
                ) { Text("Delete", color = Color(0xFFDC2626)) }
            },
            dismissButton = {
                TextButton(onClick = { songToDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun NeonLibraryHubCard(
    title: String,
    subtitle: String,
    glyph: NeonCategoryGlyphType,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = ""
) {
    val cardShape = RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .springBounce(
                shadowColor = NeonUiColors.PurpleNeon,
                pressedScale = 0.97f,
                restingGlowAlpha = 0.12f,
                pressedGlowAlpha = 0.48f,
                glowSpreadDp = 8.dp,
                cornerRadiusDp = 22.dp
            )
            .shadow(
                elevation = 8.dp,
                shape = cardShape,
                ambientColor = NeonUiColors.PurpleNeon.copy(alpha = 0.25f),
                spotColor = Color(0xFF64748B).copy(alpha = 0.35f)
            )
            .clip(cardShape)
            .background(NeonUiColors.CardGradientBrush)
            .border(1.dp, NeonUiColors.CardHighlightBorder, cardShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp)
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NeonCategoryIconBadge(
                glyphType = glyph,
                size = 56.dp
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = NeonUiColors.InkPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = NeonUiColors.InkSecondary,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = NeonUiColors.InkMuted,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun NeonSongRow(
    song: Song,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRenameClick: () -> Unit,
    onChangeArtClick: () -> Unit,
    onSetLanguageClick: () -> Unit = {},
    onDeleteClick: () -> Unit
) {
    val context = LocalContext.current
    val imageLoader = remember(context) { AppImageLoader.get(context) }
    val artUri = song.albumArtUri
    var artLoadedSuccessfully by remember(artUri) { mutableStateOf(false) }
    var artFailed by remember(artUri) { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }

    val cardShape = RoundedCornerShape(18.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .springBounce(
                shadowColor = if (isCurrent) NeonUiColors.CyanBright else NeonUiColors.PurpleNeon,
                pressedScale = 0.97f,
                restingGlowAlpha = if (isCurrent) 0.20f else 0.08f,
                pressedGlowAlpha = 0.46f,
                glowSpreadDp = 7.dp,
                cornerRadiusDp = 18.dp
            )
            .shadow(if (isCurrent) 8.dp else 4.dp, cardShape)
            .clip(cardShape)
            .background(NeonUiColors.CardGradientBrush)
            .border(
                width = if (isCurrent) 1.5.dp else 1.dp,
                brush = if (isCurrent) NeonUiColors.NeonRimBrush else Brush.linearGradient(
                    listOf(NeonUiColors.CardHighlightBorder, NeonUiColors.CardHighlightBorder)
                ),
                shape = cardShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("song_row_${song.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .then(
                        if (artLoadedSuccessfully) {
                            Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, NeonUiColors.NeonRimBrush, RoundedCornerShape(12.dp))
                        } else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (!artLoadedSuccessfully) {
                    ThemedMusicNoteIcon(
                        size = 26.dp,
                        tint = if (isCurrent) NeonUiColors.CyanBright else NeonUiColors.PurpleNeon,
                        contentDescription = song.title
                    )
                }
                if (artUri != null && artUri != Uri.EMPTY && !artFailed) {
                    val thumbRequest = remember(context, song.id, artUri) {
                        ImageRequest.Builder(context)
                            .data(artUri)
                            .size(128, 128)
                            .crossfade(false)
                            .memoryCacheKey("art_thumb_${song.id}_$artUri")
                            .diskCacheKey("art_disk_${song.id}_$artUri")
                            .build()
                    }
                    AsyncImage(
                        model = thumbRequest,
                        imageLoader = imageLoader,
                        contentDescription = song.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        onSuccess = { res ->
                            val d = res.result.drawable
                            if (d.intrinsicWidth > 4 && d.intrinsicHeight > 4) {
                                artLoadedSuccessfully = true
                            } else {
                                artFailed = true
                            }
                        },
                        onError = {
                            artLoadedSuccessfully = false
                            artFailed = true
                        }
                    )
                }
                if (isPlaying) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                if (artLoadedSuccessfully) Color.Black.copy(alpha = 0.45f) else Color.Transparent,
                                RoundedCornerShape(12.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        EqualizerBars(isPlaying = true, barColor = NeonUiColors.CyanNeon)
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    color = if (isCurrent) NeonUiColors.VioletDeep else NeonUiColors.InkPrimary,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${song.artist.ifBlank { "Unknown Artist" }} • ${formatMs(song.durationMs)}",
                    color = NeonUiColors.InkSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (isFavorite) NeonUiColors.PurpleNeon else NeonUiColors.InkMuted,
                    modifier = Modifier.size(20.dp)
                )
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Track Options",
                        tint = NeonUiColors.InkSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Rename Track") },
                        onClick = {
                            menuExpanded = false
                            onRenameClick()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Change Cover Art") },
                        onClick = {
                            menuExpanded = false
                            onChangeArtClick()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Set Language") },
                        onClick = {
                            menuExpanded = false
                            onSetLanguageClick()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete Track") },
                        onClick = {
                            menuExpanded = false
                            onDeleteClick()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun NeonPermissionCard(onRequestPermissionClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = NeonUiColors.CardTop,
        border = BorderStroke(1.dp, NeonUiColors.CardHighlightBorder),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Storage Permission Required",
                color = NeonUiColors.InkPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Allow audio access to scan and display your offline tracks.",
                color = NeonUiColors.InkSecondary,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onRequestPermissionClick,
                colors = ButtonDefaults.buttonColors(containerColor = NeonUiColors.PurpleNeon)
            ) {
                Text("Grant Permission", color = Color.White)
            }
        }
    }
}

@Composable
private fun NeonEmptyStateCard(message: String) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = NeonUiColors.CardTop,
        border = BorderStroke(1.dp, NeonUiColors.CardHighlightBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier.padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = message,
                color = NeonUiColors.InkSecondary,
                fontSize = 14.sp
            )
        }
    }
}

private fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%02d:%02d".format(mins, secs)
}
