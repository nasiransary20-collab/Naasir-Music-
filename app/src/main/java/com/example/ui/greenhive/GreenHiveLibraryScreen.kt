package com.example.ui.greenhive

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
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

@Composable
fun GreenHiveLibraryScreen(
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
    onSelectCategory: (LibraryCategory) -> Unit = {},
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
    var selectedCategory by remember { mutableStateOf(activeCategory) }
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

    LaunchedEffect(categoryEventId) {
        if (categoryEventId > 0L) {
            selectedCategory = activeCategory
            selectedGroupFilter = null
            insideLanguagesFolder = false
        }
    }

    BackHandler(enabled = selectedGroupFilter != null || insideLanguagesFolder || searchQuery.isNotBlank() || selectedCategory != LibraryCategory.SONGS) {
        when {
            searchQuery.isNotBlank() -> onSearchChange("")
            selectedGroupFilter != null -> selectedGroupFilter = null
            insideLanguagesFolder -> insideLanguagesFolder = false
            else -> {
                selectedCategory = LibraryCategory.SONGS
                onSelectCategory(LibraryCategory.SONGS)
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
                .map { it.key to it.value }
                .sortedByDescending { it.second.size }
        }
    }
    val albumsList = remember(categoryIndex, effectiveSongs) {
        categoryIndex.albumsList.ifEmpty {
            effectiveSongs.groupBy { it.album.ifBlank { "Unknown Album" } }
                .map { it.key to it.value }
                .sortedByDescending { it.second.size }
        }
    }
    val genresList = remember(categoryIndex, effectiveSongs) {
        categoryIndex.genresList.ifEmpty {
            effectiveSongs.groupBy { it.genre.ifBlank { "General" } }
                .map { it.key to it.value }
                .sortedByDescending { it.second.size }
        }
    }
    val foldersList = remember(categoryIndex, effectiveSongs) {
        categoryIndex.foldersList.ifEmpty {
            effectiveSongs.groupBy { it.folder.ifBlank { "Music" } }
                .map { it.key to it.value }
                .sortedBy { it.first.lowercase() }
        }
    }
    val languageFoldersList = remember(categoryIndex.languageFoldersList) {
        categoryIndex.languageFoldersList
    }

    val groupedListState = rememberLazyListState()
    val listState = rememberLazyListState()

    GreenHiveBackdrop(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(4.dp))
            GreenHiveSearchBar(
                query = searchQuery,
                placeholder = "Search hive library...",
                onQueryChange = onSearchChange,
                testTag = "search_bar_input"
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (!hasStoragePermission && songs.isEmpty() && !isLoadingLibrary && !isScanning) {
                GreenHivePermissionCard(onRequestPermissionClick = onRequestPermissionClick)
                return@Column
            }

            // Horizontal category filter chips
            val filterChips = remember {
                listOf(
                    LibraryCategory.SONGS to "All Songs",
                    LibraryCategory.FAVORITES to "Favorites",
                    LibraryCategory.ARTISTS to "Artists",
                    LibraryCategory.ALBUMS to "Albums",
                    LibraryCategory.FOLDERS to "Folders",
                    LibraryCategory.GENRE to "Genres"
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filterChips.forEach { (cat, label) ->
                    val isSelected = selectedCategory == cat && selectedGroupFilter == null
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isSelected) GreenHiveColors.AcidLime else GreenHiveColors.CardOliveTop,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) GreenHiveColors.AcidLime else GreenHiveColors.AcidLime.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .springBounce(
                                shadowColor = GreenHiveColors.AcidLime,
                                pressedScale = 0.93f,
                                restingGlowAlpha = if (isSelected) 0.22f else 0.06f,
                                pressedGlowAlpha = 0.48f,
                                glowSpreadDp = 6.dp,
                                cornerRadiusDp = 20.dp
                            )
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                selectedCategory = cat
                                selectedGroupFilter = null
                                insideLanguagesFolder = false
                                onSelectCategory(cat)
                            }
                    ) {
                        Text(
                            text = label,
                            color = if (isSelected) GreenHiveColors.DarkOliveInk else GreenHiveColors.InkPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val showingGroupedList = searchQuery.isBlank() &&
                selectedGroupFilter == null &&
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

            // Controls Row: Title / Back + Shuffle All / Rescan / Sort
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .then(
                            if (selectedGroupFilter != null || insideLanguagesFolder || searchQuery.isNotBlank()) {
                                Modifier.clickable {
                                    when {
                                        searchQuery.isNotBlank() -> onSearchChange("")
                                        selectedGroupFilter != null -> selectedGroupFilter = null
                                        insideLanguagesFolder -> insideLanguagesFolder = false
                                    }
                                }
                            } else Modifier
                        )
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (selectedGroupFilter != null || insideLanguagesFolder) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = GreenHiveColors.AcidLime,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    val activeFilter = selectedGroupFilter
                    Text(
                        text = when {
                            searchQuery.isNotBlank() -> "Search (${effectiveSongs.size})"
                            activeFilter != null -> activeFilter
                            insideLanguagesFolder -> SongLanguageClassifier.LANGUAGES_ROOT_FOLDER_NAME
                            selectedCategory == LibraryCategory.SONGS -> "${effectiveSongs.size} Tracks"
                            else -> selectedCategory.title
                        },
                        color = GreenHiveColors.InkPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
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
                        modifier = Modifier.size(36.dp).testTag("green_hive_shuffle_all_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shuffle,
                            contentDescription = "Shuffle All",
                            tint = GreenHiveColors.AcidLime,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onRescanClick,
                        modifier = Modifier.size(36.dp).testTag("green_hive_rescan_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = if (isScanning) "Scanning" else "Rescan",
                            tint = GreenHiveColors.InkPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { sortMenuExpanded = true },
                            modifier = Modifier.size(36.dp).testTag("green_hive_sort_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Sort,
                                contentDescription = "Sort",
                                tint = GreenHiveColors.InkSecondary,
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
                val groupIcon = when (selectedCategory) {
                    LibraryCategory.ARTISTS, LibraryCategory.ALBUM_ARTISTS, LibraryCategory.COMPOSERS -> Icons.Default.Person
                    LibraryCategory.ALBUMS, LibraryCategory.COMPILATIONS -> Icons.Default.Album
                    LibraryCategory.FOLDERS -> if (insideLanguagesFolder) Icons.Default.Language else Icons.Default.Folder
                    else -> Icons.Default.Category
                }

                val showLanguagesRootCard = selectedCategory == LibraryCategory.FOLDERS && !insideLanguagesFolder
                if (groups.isEmpty() && !showLanguagesRootCard) {
                    GreenHiveEmptyStateCard(
                        if (isLoadingLibrary || isScanning) {
                            "Loading hive library..."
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
                            item(key = "hive_languages_root", contentType = "group_row") {
                                GreenHiveHierarchyCard(
                                    title = SongLanguageClassifier.LANGUAGES_ROOT_FOLDER_NAME,
                                    subtitle = "Hindi • Bhojpuri • Nepali • English (${effectiveSongs.size} tracks)",
                                    icon = Icons.Default.Language,
                                    onClick = { insideLanguagesFolder = true }
                                )
                            }
                        }
                        items(
                            items = groups,
                            key = { it.first },
                            contentType = { "group_row" }
                        ) { (groupName, groupSongs) ->
                            GreenHiveHierarchyCard(
                                title = groupName,
                                subtitle = "${groupSongs.size} ${if (groupSongs.size == 1) "track" else "tracks"}",
                                icon = groupIcon,
                                onClick = { selectedGroupFilter = groupName }
                            )
                        }
                    }
                }
            } else {
                if (songsToShow.isEmpty()) {
                    GreenHiveEmptyStateCard(
                        when {
                            isLoadingLibrary || isScanning -> "Loading hive library..."
                            selectedCategory == LibraryCategory.FAVORITES || selectedCategory == LibraryCategory.PLAYLISTS ->
                                "No favorite tracks yet — tap the heart icon on any track."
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
                            GreenHiveSongRow(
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
                        color = GreenHiveColors.InkSecondary,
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
                ) { Text("Delete", color = Color(0xFFEF4444)) }
            },
            dismissButton = {
                TextButton(onClick = { songToDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun GreenHiveSongRow(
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
                shadowColor = GreenHiveColors.AcidLime,
                pressedScale = 0.97f,
                restingGlowAlpha = if (isCurrent) 0.20f else 0.08f,
                pressedGlowAlpha = 0.46f,
                glowSpreadDp = 7.dp,
                cornerRadiusDp = 18.dp
            )
            .shadow(if (isCurrent) 8.dp else 3.dp, cardShape, ambientColor = GreenHiveColors.AcidLime.copy(alpha = 0.25f))
            .clip(cardShape)
            .background(if (isCurrent) GreenHiveColors.SelectedCardBrush else GreenHiveColors.CardGradientBrush)
            .border(
                width = if (isCurrent) 1.5.dp else 1.dp,
                brush = if (isCurrent) GreenHiveColors.LimeRimBrush else Brush.linearGradient(
                    listOf(GreenHiveColors.SageBorder, GreenHiveColors.SubtleGlassRim)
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
                                .border(1.dp, GreenHiveColors.AcidLime.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                        } else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (!artLoadedSuccessfully) {
                    ThemedMusicNoteIcon(
                        size = 26.dp,
                        tint = GreenHiveColors.AcidLime,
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
                        EqualizerBars(isPlaying = true, barColor = GreenHiveColors.AcidLime)
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    color = if (isCurrent) GreenHiveColors.AcidLime else GreenHiveColors.InkPrimary,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${song.artist.ifBlank { "Unknown Artist" }} • ${formatHiveLibMs(song.durationMs)}",
                    color = GreenHiveColors.InkSecondary,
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
                    tint = if (isFavorite) GreenHiveColors.AcidLime else GreenHiveColors.InkMuted,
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
                        tint = GreenHiveColors.InkSecondary,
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
private fun GreenHivePermissionCard(onRequestPermissionClick: () -> Unit) {
    GreenHiveControlBox(isHighlighted = true) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Storage Permission Required",
                color = GreenHiveColors.InkPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Allow audio access to scan and display your offline tracks.",
                color = GreenHiveColors.InkSecondary,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onRequestPermissionClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GreenHiveColors.AcidLime,
                    contentColor = GreenHiveColors.DarkOliveInk
                )
            ) {
                Text("Grant Permission", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun GreenHiveEmptyStateCard(message: String) {
    GreenHiveControlBox {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = message,
                color = GreenHiveColors.InkSecondary,
                fontSize = 14.sp
            )
        }
    }
}

private fun formatHiveLibMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%02d:%02d".format(mins, secs)
}
