package com.example.ui.cassate

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.model.Song
import com.example.ui.components.IconButton
import com.example.ui.components.LocalAppTextEditSettings
import com.example.ui.components.Text
import com.example.ui.components.ThemedMusicNoteIcon
import com.example.ui.components.resolveAppMergedTextStyle
import com.example.util.AppImageLoader
import kotlin.math.roundToInt

private data class CassetteJCardPalette(
    val outerCardTop: Color,
    val outerCardBottom: Color,
    val innerLabelBg: Color?, // Non-null draws an inset white/cream paper card inside a colored J-card shell (e.g. crimson)
    val accentStripeColor: Color?, // Optional retro vertical ribbon (e.g. purple band on dark shell)
    val titleColor: Color,
    val subtitleColor: Color,
    val metaColor: Color,
    val gripDotColor: Color
)

private val JCardThemeCream = CassetteJCardPalette(
    outerCardTop = Color(0xFFEDE8DC),
    outerCardBottom = Color(0xFFDCD5C5),
    innerLabelBg = null,
    accentStripeColor = null,
    titleColor = Color(0xFF15171A),
    subtitleColor = Color(0xFF51565F),
    metaColor = Color(0xFF3E434B),
    gripDotColor = Color(0xFF7D828A)
)

private val JCardThemeCrimson = CassetteJCardPalette(
    outerCardTop = Color(0xFFC83730),
    outerCardBottom = Color(0xFFA72520),
    innerLabelBg = Color(0xFFF3EEE5),
    accentStripeColor = null,
    titleColor = Color(0xFF15171A),
    subtitleColor = Color(0xFF4F4644),
    metaColor = Color(0xFF3C3331),
    gripDotColor = Color(0xFFF2ECE6)
)

private val JCardThemeSkyBlue = CassetteJCardPalette(
    outerCardTop = Color(0xFFB3CFE2),
    outerCardBottom = Color(0xFF91B4CB),
    innerLabelBg = null,
    accentStripeColor = null,
    titleColor = Color(0xFF141B22),
    subtitleColor = Color(0xFF3D4B58),
    metaColor = Color(0xFF2B3743),
    gripDotColor = Color(0xFF4E5E6E)
)

private val JCardThemeMustard = CassetteJCardPalette(
    outerCardTop = Color(0xFFEDC949),
    outerCardBottom = Color(0xFFD9B12E),
    innerLabelBg = null,
    accentStripeColor = null,
    titleColor = Color(0xFF1B1912),
    subtitleColor = Color(0xFF4D4428),
    metaColor = Color(0xFF3B341C),
    gripDotColor = Color(0xFF635730)
)

private val JCardThemeDarkViolet = CassetteJCardPalette(
    outerCardTop = Color(0xFF25272C),
    outerCardBottom = Color(0xFF17181B),
    innerLabelBg = null,
    accentStripeColor = Color(0xFF703F80),
    titleColor = Color(0xFFF3F4F6),
    subtitleColor = Color(0xFFA2A8B2),
    metaColor = Color(0xFFD1D5DC),
    gripDotColor = Color(0xFF9298A2)
)

private val JCardThemeActiveCurrent = CassetteJCardPalette(
    outerCardTop = Color(0xFF26272B),
    outerCardBottom = Color(0xFF18191C),
    innerLabelBg = null,
    accentStripeColor = null,
    titleColor = Color(0xFFF5F6F8),
    subtitleColor = Color(0xFFB3B8C2),
    metaColor = Color(0xFFE0E3E8),
    gripDotColor = CassateColors.AmberGlow
)

private val CassateJCardCycle = listOf(
    JCardThemeCream,
    JCardThemeCrimson,
    JCardThemeSkyBlue,
    JCardThemeMustard,
    JCardThemeCream,
    JCardThemeDarkViolet
)

/**
 * Hamburger-style slide-out drawer for Cassate Now Playing screen.
 * Displays tracks as translucent acrylic cassette J-card cases with album art
 * that can be dragged out onto the deck.
 */
@Composable
internal fun CassateHamburgerDrawerOverlay(
    visible: Boolean,
    songs: List<Song>,
    currentSongId: Long?,
    isPlaying: Boolean,
    draggedSong: Song?,
    isDropZoneActive: Boolean,
    onDrawerWidthMeasured: (Float) -> Unit,
    onDismiss: () -> Unit,
    onSongTap: (Song) -> Unit,
    onDragStart: (Song, Offset) -> Unit,
    onDragMove: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredSongs = remember(songs, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) songs
        else songs.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.artist.contains(q, ignoreCase = true) ||
                it.album.contains(q, ignoreCase = true)
        }
    }

    val isDragging = draggedSong != null
    val drawerAlpha by animateFloatAsState(
        targetValue = if (isDragging) 0.24f else 1f,
        animationSpec = tween(durationMillis = 160),
        label = "cassate_drawer_drag_fade"
    )
    val scrimAlpha by animateFloatAsState(
        targetValue = if (isDragging) 0.16f else 0.56f,
        animationSpec = tween(durationMillis = 160),
        label = "cassate_drawer_scrim_fade"
    )

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(200)),
        exit = fadeOut(tween(180)),
        modifier = modifier.fillMaxSize()
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val drawerWidthDp = (maxWidth * 0.78f).coerceIn(256.dp, 326.dp)

            // Scrim backdrop to dismiss drawer on outside tap
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = scrimAlpha))
                    .clickable(
                        enabled = !isDragging,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
                    .testTag("cassate_drawer_scrim")
            )

            // Sliding brushed-metal Cassette Rack drawer panel
            AnimatedVisibility(
                visible = visible,
                enter = slideInHorizontally(
                    initialOffsetX = { -it },
                    animationSpec = tween(260, easing = FastOutSlowInEasing)
                ),
                exit = slideOutHorizontally(
                    targetOffsetX = { -it },
                    animationSpec = tween(220, easing = FastOutSlowInEasing)
                ),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(drawerWidthDp)
                    .fillMaxHeight()
                    .onGloballyPositioned { coords ->
                        onDrawerWidthMeasured(coords.size.width.toFloat())
                    }
            ) {
                Surface(
                    shape = RoundedCornerShape(topEnd = 22.dp, bottomEnd = 22.dp),
                    color = CassateColors.BrushedCharcoalMid,
                    border = BorderStroke(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            listOf(
                                CassateColors.SteelLight.copy(alpha = 0.40f),
                                CassateColors.SubtleOutline,
                                CassateColors.SteelDark.copy(alpha = 0.55f)
                            )
                        )
                    ),
                    shadowElevation = 20.dp,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = drawerAlpha }
                        .testTag("cassate_hamburger_drawer")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(CassateColors.BackdropBrush)
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        // Drawer Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(CassateColors.SocketWell)
                                        .border(1.dp, CassateColors.AmberGlow.copy(alpha = 0.45f), RoundedCornerShape(9.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Album,
                                        contentDescription = null,
                                        tint = CassateColors.AmberGlow,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "CASSETTE RACK",
                                        color = CassateColors.InkPrimary,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 1.2.sp,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "${filteredSongs.size} TAPES READY",
                                        color = CassateColors.AmberGlow,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.9.sp,
                                        maxLines = 1
                                    )
                                }
                            }

                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("cassate_drawer_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close Cassette List",
                                    tint = CassateColors.SteelLight,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Compact Search Well
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(CassateColors.SocketWell)
                                .border(1.dp, CassateColors.SubtleOutline, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search Cassettes",
                                tint = CassateColors.InkMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Find cassette tape...",
                                        color = CassateColors.InkMuted,
                                        fontSize = 12.sp,
                                        maxLines = 1
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    cursorBrush = SolidColor(CassateColors.AmberGlow),
                                    textStyle = resolveAppMergedTextStyle(
                                        TextStyle(
                                            color = CassateColors.InkPrimary,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        LocalAppTextEditSettings.current,
                                        LocalDensity.current
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("cassate_drawer_search_input")
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.testTag("cassate_drawer_search_clear")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear Search",
                                        tint = CassateColors.InkSecondary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }

                        // Drag hint strip
                        Text(
                            text = if (isPlaying) {
                                "Drag any cassette onto deck to play immediately"
                            } else {
                                "Drag any cassette onto deck to load paused"
                            },
                            color = CassateColors.InkSecondary,
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 7.dp, bottom = 8.dp, start = 2.dp)
                        )

                        // Translucent Acrylic Cassette Case Song List
                        if (filteredSongs.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No matching cassettes",
                                    color = CassateColors.InkMuted,
                                    fontSize = 13.sp
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .testTag("cassate_drawer_song_list"),
                                contentPadding = PaddingValues(bottom = 18.dp),
                                verticalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                itemsIndexed(
                                    items = filteredSongs,
                                    key = { _, s -> s.id }
                                ) { index, song ->
                                    val isCurrent = currentSongId == song.id
                                    val isBeingDragged = draggedSong?.id == song.id
                                    CassateDrawerTapeCard(
                                        song = song,
                                        paletteIndex = index,
                                        sideCode = ('A' + (index % 26)).toString(),
                                        isCurrent = isCurrent,
                                        isPlaying = isCurrent && isPlaying,
                                        isBeingDragged = isBeingDragged,
                                        isDropHighlighted = isBeingDragged && isDropZoneActive,
                                        dragEnabled = true,
                                        onTap = { onSongTap(song) },
                                        onDragStart = { startRoot -> onDragStart(song, startRoot) },
                                        onDragMove = onDragMove,
                                        onDragEnd = onDragEnd,
                                        onDragCancel = onDragCancel
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Clear acrylic cassette jewel-case spine item with left album art thumbnail,
 * retro colored J-card insert, metadata + II LOAD / PLAY badge, and right 6-dot tactile grip.
 */
@Composable
internal fun CassateDrawerTapeCard(
    song: Song,
    paletteIndex: Int,
    sideCode: String,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isBeingDragged: Boolean,
    isDropHighlighted: Boolean,
    dragEnabled: Boolean,
    onTap: () -> Unit,
    onDragStart: (Offset) -> Unit,
    onDragMove: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val latestOnDragStart by rememberUpdatedState(onDragStart)
    val latestOnDragMove by rememberUpdatedState(onDragMove)
    val latestOnDragEnd by rememberUpdatedState(onDragEnd)
    val latestOnDragCancel by rememberUpdatedState(onDragCancel)

    var cardOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var gripOriginInRoot by remember { mutableStateOf(Offset.Zero) }

    val jCardPalette = remember(isCurrent, paletteIndex) {
        if (isCurrent) JCardThemeActiveCurrent
        else CassateJCardCycle[paletteIndex % CassateJCardCycle.size]
    }

    val outerAcrylicShape = RoundedCornerShape(9.dp)
    val innerJCardShape = RoundedCornerShape(5.dp)

    val outerBorderColor = when {
        isDropHighlighted -> CassateColors.AmberBright
        isCurrent -> CassateColors.AmberGlow
        else -> Color(0xFF9EA4AF).copy(alpha = 0.55f)
    }

    // Outer Clear Acrylic Plastic Jewel Case Frame
    Box(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                cardOriginInRoot = coords.positionInRoot()
            }
            .graphicsLayer {
                alpha = if (isBeingDragged) 0.28f else 1f
            }
            .shadow(
                elevation = if (isCurrent) 10.dp else 4.dp,
                shape = outerAcrylicShape,
                ambientColor = if (isCurrent) CassateColors.AmberGlow else Color.Black,
                spotColor = if (isCurrent) CassateColors.AmberGlow else Color.Black
            )
            .clip(outerAcrylicShape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0x52FFFFFF),
                        Color(0x1E8F96A3),
                        Color(0x360C0D10)
                    )
                )
            )
            .border(
                width = if (isCurrent || isDropHighlighted) 1.8.dp else 1.1.dp,
                color = outerBorderColor,
                shape = outerAcrylicShape
            )
            .clickable(enabled = dragEnabled, onClick = onTap)
            .pointerInput(song.id, dragEnabled) {
                if (!dragEnabled) return@pointerInput
                var currentRootOffset = Offset.Zero
                detectDragGesturesAfterLongPress(
                    onDragStart = { localOffset ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        currentRootOffset = cardOriginInRoot + localOffset
                        latestOnDragStart(currentRootOffset)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        currentRootOffset = cardOriginInRoot + change.position
                        latestOnDragMove(currentRootOffset)
                    },
                    onDragEnd = { latestOnDragEnd() },
                    onDragCancel = { latestOnDragCancel() }
                )
            }
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .testTag("cassate_drawer_tape_item_${song.id}")
    ) {
        // Molded clear acrylic top/bottom bevel ridges & edge hinge notches
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            if (w <= 8f || h <= 8f) return@Canvas
            drawLine(
                color = Color.White.copy(alpha = 0.28f),
                start = Offset(4f, 0.5f),
                end = Offset(w - 4f, 0.5f),
                strokeWidth = 1f
            )
            drawLine(
                color = Color.Black.copy(alpha = 0.35f),
                start = Offset(4f, h - 0.5f),
                end = Offset(w - 4f, h - 0.5f),
                strokeWidth = 1f
            )
            // Left & right plastic case lock tabs
            val tabH = h * 0.36f
            val tabTop = (h - tabH) / 2f
            drawRoundRect(
                color = Color.White.copy(alpha = 0.22f),
                topLeft = Offset(0.5f, tabTop),
                size = Size(2.2f, tabH),
                cornerRadius = CornerRadius(1f, 1f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.22f),
                topLeft = Offset(w - 2.7f, tabTop),
                size = Size(2.2f, tabH),
                cornerRadius = CornerRadius(1f, 1f)
            )
        }

        // Colored Retro J-Card Insert Inside Clear Acrylic Frame
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(innerJCardShape)
                .background(
                    Brush.verticalGradient(
                        listOf(jCardPalette.outerCardTop, jCardPalette.outerCardBottom)
                    )
                )
                .border(0.6.dp, Color.Black.copy(alpha = 0.28f), innerJCardShape)
        ) {
            // Optional vertical accent band or vintage paper creases
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                if (w <= 8f || h <= 8f) return@Canvas

                jCardPalette.accentStripeColor?.let { stripeColor ->
                    drawRect(
                        color = stripeColor,
                        topLeft = Offset(w * 0.72f, 0f),
                        size = Size(w * 0.085f, h)
                    )
                }

                // Subtle vintage paper edge grain & horizontal crease line
                drawLine(
                    color = Color.White.copy(alpha = if (isCurrent) 0.08f else 0.24f),
                    start = Offset(0f, 1f),
                    end = Offset(w, 1f),
                    strokeWidth = 1f
                )
                drawLine(
                    color = Color.Black.copy(alpha = 0.14f),
                    start = Offset(0f, h - 1f),
                    end = Offset(w, h - 1f),
                    strokeWidth = 1f
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 7.dp, end = 2.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Content card container (tinted cream inset when outer J-card frame is colored e.g. Crimson)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .then(
                            if (jCardPalette.innerLabelBg != null) {
                                Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(jCardPalette.innerLabelBg)
                                    .padding(horizontal = 5.dp, vertical = 4.dp)
                            } else {
                                Modifier.padding(vertical = 2.dp)
                            }
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left Album Artwork Thumbnail
                    CassateDrawerAlbumArtThumbnail(
                        song = song,
                        sizeDp = 46.dp,
                        isCurrent = isCurrent
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    // Title + Subtitle
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = song.title.ifBlank { "Untitled Track" }.uppercase(),
                            color = jCardPalette.titleColor,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = if (isCurrent) 2 else 1,
                            lineHeight = 14.5.sp,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        val subtitleText = song.album.takeIf {
                            it.isNotBlank() && !it.equals("<unknown>", ignoreCase = true)
                        } ?: song.artist.takeIf {
                            it.isNotBlank() && !it.equals("<unknown>", ignoreCase = true)
                        } ?: "Unknown Artist"
                        Text(
                            text = subtitleText,
                            color = jCardPalette.subtitleColor,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    // Right Metadata Column: II LOAD / PLAY Pill or SIDE X + Duration
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (isCurrent) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(CassateColors.AmberGlow.copy(alpha = 0.22f))
                                    .border(
                                        width = 0.9.dp,
                                        color = CassateColors.AmberGlow,
                                        shape = RoundedCornerShape(4.dp)
                                    )
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.PlayArrow else Icons.Default.Pause,
                                    contentDescription = null,
                                    tint = CassateColors.AmberBright,
                                    modifier = Modifier.size(10.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = if (isPlaying) "PLAY" else "LOAD",
                                    color = CassateColors.InkPrimary,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.4.sp
                                )
                            }
                        } else {
                            Text(
                                text = "SIDE $sideCode",
                                color = jCardPalette.metaColor,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.4.sp,
                                textAlign = TextAlign.End
                            )
                        }

                        Text(
                            text = formatCassateDuration(song.durationMs),
                            color = jCardPalette.metaColor,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.End
                        )
                    }
                }

                // Right 6-Dot Tactile Drag Grip Handle (>= 48dp touch target)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .width(34.dp)
                        .height(50.dp)
                        .onGloballyPositioned { coords ->
                            gripOriginInRoot = coords.positionInRoot()
                        }
                        .pointerInput(song.id, dragEnabled) {
                            if (!dragEnabled) return@pointerInput
                            var currentRootOffset = Offset.Zero
                            detectDragGestures(
                                onDragStart = { localOffset ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    currentRootOffset = gripOriginInRoot + localOffset
                                    latestOnDragStart(currentRootOffset)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    currentRootOffset = gripOriginInRoot + change.position
                                    latestOnDragMove(currentRootOffset)
                                },
                                onDragEnd = { latestOnDragEnd() },
                                onDragCancel = { latestOnDragCancel() }
                            )
                        }
                        .testTag("cassate_tape_drag_handle_${song.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    CassetteSixDotGrip(dotColor = jCardPalette.gripDotColor)
                }
            }
        }
    }
}

@Composable
private fun CassateDrawerAlbumArtThumbnail(
    song: Song,
    sizeDp: Dp,
    isCurrent: Boolean
) {
    val context = LocalContext.current
    val imageLoader = remember(context) { AppImageLoader.get(context) }
    val artUri = song.albumArtUri
    var artLoadedSuccessfully by remember(artUri) { mutableStateOf(false) }
    var artFailed by remember(artUri) { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .size(sizeDp)
            .clip(RoundedCornerShape(4.dp))
            .background(CassateColors.SocketWell)
            .border(
                width = 0.8.dp,
                color = if (isCurrent) CassateColors.AmberGlow.copy(alpha = 0.75f) else Color.Black.copy(alpha = 0.38f),
                shape = RoundedCornerShape(4.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        if (!artLoadedSuccessfully) {
            ThemedMusicNoteIcon(
                size = sizeDp * 0.48f,
                tint = CassateColors.AmberGlow,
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
    }
}

@Composable
private fun CassetteSixDotGrip(dotColor: Color) {
    Canvas(modifier = Modifier.size(width = 14.dp, height = 20.dp)) {
        val r = 2.1.dp.toPx()
        val col1X = size.width * 0.28f
        val col2X = size.width * 0.72f
        val rowYs = listOf(size.height * 0.18f, size.height * 0.50f, size.height * 0.82f)
        for (ry in rowYs) {
            drawCircle(color = dotColor, radius = r, center = Offset(col1X, ry))
            drawCircle(color = dotColor, radius = r, center = Offset(col2X, ry))
        }
    }
}

/**
 * Floating acrylic cassette J-card preview rendered smoothly under the user's finger while dragging to deck.
 */
@Composable
internal fun CassateFloatingDraggedTapeCard(
    song: Song,
    pointerInRoot: Offset,
    containerOriginInRoot: Offset,
    isPlaying: Boolean,
    isOverDropTarget: Boolean,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val cardWidthDp = 248.dp
    val cardHeightDp = 68.dp
    val cardWidthPx = with(density) { cardWidthDp.toPx() }
    val cardHeightPx = with(density) { cardHeightDp.toPx() }

    val localX = (pointerInRoot.x - containerOriginInRoot.x - cardWidthPx * 0.5f).roundToInt()
    val localY = (pointerInRoot.y - containerOriginInRoot.y - cardHeightPx * 0.55f).roundToInt()

    val scale by animateFloatAsState(
        targetValue = if (isOverDropTarget) 0.94f else 1.04f,
        animationSpec = tween(140),
        label = "cassate_drag_preview_scale"
    )
    val tilt by animateFloatAsState(
        targetValue = if (isOverDropTarget) -1.5f else -4.0f,
        animationSpec = tween(140),
        label = "cassate_drag_preview_tilt"
    )

    Column(
        modifier = modifier
            .offset { IntOffset(localX, localY) }
            .width(cardWidthDp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationZ = tilt
            }
            .testTag("cassate_floating_drag_preview"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(9.dp),
            color = Color(0xFF1D1F24),
            border = BorderStroke(
                width = 1.8.dp,
                color = if (isOverDropTarget) CassateColors.AmberBright else CassateColors.SteelLight
            ),
            shadowElevation = 18.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(cardHeightDp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF282B31), Color(0xFF18191D))
                        )
                    )
                    .padding(horizontal = 9.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CassateDrawerAlbumArtThumbnail(
                    song = song,
                    sizeDp = 46.dp,
                    isCurrent = true
                )
                Spacer(modifier = Modifier.width(9.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title.ifBlank { "Untitled Track" }.uppercase(),
                        color = CassateColors.InkPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = song.artist.ifBlank { "Unknown Artist" },
                        color = CassateColors.InkSecondary,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = formatCassateDuration(song.durationMs),
                    color = CassateColors.AmberGlow,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(5.dp))

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (isOverDropTarget) CassateColors.CopperAmber else Color(0xFF202328),
            border = BorderStroke(
                1.dp,
                if (isOverDropTarget) CassateColors.AmberBright else CassateColors.SubtleOutline
            ),
            shadowElevation = 6.dp
        ) {
            Text(
                text = when {
                    isOverDropTarget && isPlaying -> "DROP TO LOAD & PLAY"
                    isOverDropTarget && !isPlaying -> "DROP TO LOAD PAUSED"
                    else -> "DRAG TO CASSETTE DECK"
                },
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
            )
        }
    }
}
