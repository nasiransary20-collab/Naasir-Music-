package com.example.ui.greenhive

import android.graphics.Bitmap
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.text.TextPaint
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode as AnimRepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import com.example.ui.components.holdableTransportGesture
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import com.example.ui.components.IconButton
import androidx.compose.material3.Surface
import com.example.ui.components.LocalAppButtonStyleSettings
import com.example.ui.components.Text
import com.example.ui.components.resolveOrbShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Size as CoilSize
import coil.transform.Transformation
import androidx.core.content.res.ResourcesCompat
import com.example.model.AppTextFontStyle
import com.example.model.AppTextWeightMode
import com.example.model.OrbitalWaveColor
import com.example.model.OrbitalWaveSettings
import com.example.model.OrbitalWaveStyle
import com.example.model.RepeatMode
import com.example.model.Song
import com.example.ui.components.AnimationFramePacer
import com.example.ui.components.LocalAppTextEditSettings
import com.example.ui.components.NaasirMusicLogo
import com.example.ui.components.Text
import com.example.ui.components.ThemedMusicNoteIcon
import com.example.ui.components.rememberIsLifecycleActive
import com.example.ui.components.springBounce
import com.example.util.AppImageLoader

import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

val LocalOrbitalWaveSettings = staticCompositionLocalOf { OrbitalWaveSettings() }

@Composable
fun GreenHiveNowPlayingScreen(
    currentSong: Song?,
    isPlaying: Boolean,
    currentPositionMs: Long,
    durationMs: Long,
    shuffleEnabled: Boolean,
    repeatMode: RepeatMode,
    isFavorite: Boolean,
    allSongs: List<Song> = emptyList(),
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onSongSelect: (Song) -> Unit,
    onEnsureTrackLoaded: () -> Unit = {},
    isFastForwarding: Boolean = false,
    isRewinding: Boolean = false,
    onStartFastForward: () -> Unit = {},
    onStopFastForward: () -> Unit = {},
    onStartRewind: () -> Unit = {},
    onStopRewind: () -> Unit = {},
    onBack: () -> Unit = {},
    onOpenDrawer: () -> Unit = {},
    onOpenEqualizer: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    isBottomBarVisible: Boolean = false,
    isVisualizationEnabled: Boolean = false,
    visualizationStyle: Int = 0,
    audioSessionId: Int = 0,
    isSeekBarWavy: Boolean = true,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    LaunchedEffect(currentSong?.id) {
        if (currentSong == null && allSongs.isNotEmpty()) {
            onEnsureTrackLoaded()
        }
    }

    if (currentSong == null && allSongs.isEmpty()) {
        GreenHiveBackdrop(modifier = modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxSize()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .height(44.dp)
                        .align(Alignment.TopStart)
                ) {
                    IconButton(
                        onClick = onOpenDrawer,
                        modifier = Modifier
                            .size(40.dp)
                            .springBounce(
                                isCircle = true,
                                shadowColor = GreenHiveColors.AcidLime,
                                pressedScale = 0.86f,
                                restingGlowAlpha = 0.14f,
                                pressedGlowAlpha = 0.54f,
                                glowSpreadDp = 7.dp
                            )
                            .testTag("top_bar_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "Open Navigation Menu",
                            tint = GreenHiveColors.AcidLime,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clickable { onOpenDrawer() }
                            .testTag("green_hive_brand_header")
                    ) {
                        NaasirMusicLogo(
                            size = 30.dp,
                            animatedWavePulse = true,
                            glowIntensity = 0.45f
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Naasir Music",
                            color = GreenHiveColors.InkPrimary,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ThemedMusicNoteIcon(
                        size = 72.dp,
                        tint = GreenHiveColors.AcidLime,
                        contentDescription = "No songs"
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "No tracks loaded",
                        color = GreenHiveColors.InkPrimary,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Select a track from your library to begin",
                        color = GreenHiveColors.InkSecondary,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        return
    }

    val context = LocalContext.current
    val imageLoader = remember(context) { AppImageLoader.get(context) }
    val artUri = currentSong?.albumArtUri
    var artSucceeded by remember(artUri) { mutableStateOf(false) }
    var artFailed by remember(artUri) { mutableStateOf(false) }
    var artAspectRatio by remember(artUri) { mutableFloatStateOf(1f) }
    var swipeDragX by remember { mutableFloatStateOf(0f) }
    var moreMenuExpanded by remember { mutableStateOf(false) }

    val effectiveDuration = durationMs.coerceAtLeast(currentSong?.durationMs ?: 0L).coerceAtLeast(1L)
    val baseRatio = (currentPositionMs.toFloat() / effectiveDuration.toFloat()).coerceIn(0f, 1f)
    var isDraggingSeek by remember { mutableStateOf(false) }
    var dragSeekRatio by remember { mutableFloatStateOf(baseRatio) }
    val displayRatio = if (isDraggingSeek) dragSeekRatio else baseRatio
    val displayPosMs = if (isDraggingSeek) (dragSeekRatio * effectiveDuration).toLong() else currentPositionMs

    // Calculate radial wheel slots (-2, -1, 0, +1, +2) around currentSong
    val currentIndex = remember(currentSong?.id, allSongs) {
        val idx = allSongs.indexOfFirst { it.id == currentSong?.id }
        if (idx >= 0) idx else 0
    }

    GreenHiveBackdrop(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Dedicated Top Bar positioned directly below status bar matching exact Neon UI layout
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .height(44.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    IconButton(
                        onClick = onOpenDrawer,
                        modifier = Modifier
                            .size(40.dp)
                            .springBounce(
                                isCircle = true,
                                shadowColor = GreenHiveColors.AcidLime,
                                pressedScale = 0.86f,
                                restingGlowAlpha = 0.14f,
                                pressedGlowAlpha = 0.54f,
                                glowSpreadDp = 7.dp
                            )
                            .testTag("top_bar_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "Open Navigation Menu",
                            tint = GreenHiveColors.AcidLime,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clickable { onOpenDrawer() }
                            .testTag("green_hive_brand_header")
                    ) {
                        NaasirMusicLogo(
                            size = 30.dp,
                            animatedWavePulse = true,
                            glowIntensity = 0.45f
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Naasir Music",
                            color = GreenHiveColors.InkPrimary,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (!isBottomBarVisible) {
                    Box {
                        GreenHiveGlassCircleButton(
                            onClick = { moreMenuExpanded = true },
                            size = 40.dp,
                            modifier = Modifier.testTag("green_hive_more_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreHoriz,
                                contentDescription = "More Options",
                                tint = GreenHiveColors.InkPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = moreMenuExpanded,
                            onDismissRequest = { moreMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Navigation Menu") },
                                leadingIcon = { Icon(Icons.Default.Menu, contentDescription = null) },
                                onClick = {
                                    moreMenuExpanded = false
                                    onOpenDrawer()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("360° Rotation") },
                                leadingIcon = { Icon(Icons.Default.GraphicEq, contentDescription = null) },
                                onClick = {
                                    moreMenuExpanded = false
                                    onOpenEqualizer()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (isFavorite) "Remove Favorite" else "Add to Favorites") },
                                leadingIcon = {
                                    Icon(
                                        if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    moreMenuExpanded = false
                                    currentSong?.id?.let { onToggleFavorite(it) }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Settings") },
                                leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null) },
                                onClick = {
                                    moreMenuExpanded = false
                                    onOpenSettings()
                                }
                            )
                        }
                    }
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(GreenHiveColors.DeepOliveBg)
            ) {
        val totalHeight = maxHeight
        val totalWidth = maxWidth
        val density = LocalDensity.current
        val totalWidthPx = with(density) { totalWidth.toPx() }
        val totalHeightPx = with(density) { totalHeight.toPx() }

        // Dome geometry shared across hero fade, curved title, dome deck & arc seek bar
        val domeApexFraction = if (isBottomBarVisible) 0.50f else 0.545f
        val domeApexY = totalHeightPx * domeApexFraction
        val domeRadiusPx = totalWidthPx * 1.12f
        val domeCenterY = domeApexY + domeRadiusPx
        val domeCenterX = totalWidthPx * 0.5f

        // 1. Top Full-Bleed Hero Art (or pure olive backdrop + plain music note when no cover art)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(totalHeight * if (isBottomBarVisible) 0.63f else 0.68f)
                .align(Alignment.TopCenter)
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { swipeDragX = 0f },
                        onDragEnd = {
                            if (swipeDragX < -90f) onNext() else if (swipeDragX > 90f) onPrevious()
                            swipeDragX = 0f
                        },
                        onDragCancel = { swipeDragX = 0f },
                        onHorizontalDrag = { _, dragAmount -> swipeDragX += dragAmount }
                    )
                }
                .testTag("now_playing_album_art_card"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                GreenHiveColors.CardOliveTop,
                                GreenHiveColors.OliveCanvasMid,
                                GreenHiveColors.DeepOliveBg
                            )
                        )
                    )
            )

            if (isVisualizationEnabled) {
                val heroFraction = if (isBottomBarVisible) 0.63f else 0.68f
                val heroHeightPx = (totalHeightPx * heroFraction).coerceAtLeast(1f)
                val edgeAngleRad = kotlin.math.asin((domeCenterX / domeRadiusPx).coerceIn(-0.99f, 0.99f))
                val domeEdgeY = domeCenterY - domeRadiusPx * cos(edgeAngleRad)
                GreenHiveVisualizerHero(
                    styleIndex = visualizationStyle,
                    isPlaying = isPlaying,
                    audioSessionId = audioSessionId,
                    currentPositionMs = displayPosMs,
                    domeApexFractionInHero = (domeApexY / heroHeightPx).coerceIn(0.45f, 0.92f),
                    domeEdgeFractionInHero = (domeEdgeY / heroHeightPx).coerceIn(0.55f, 0.98f)
                )
            } else {
                if (!artSucceeded) {
                    // Standing rule: plain music note with zero white patti/background strip when no art exists
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = 72.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        ThemedMusicNoteIcon(
                            size = 172.dp,
                            tint = GreenHiveColors.AcidLime,
                            contentDescription = currentSong?.title ?: "Music"
                        )
                    }
                }

                if (artUri != null && artUri != Uri.EMPTY && !artFailed) {
                    val isWideArt = artSucceeded && artAspectRatio > 1.22f
                    val heroImageRequest = remember(context, artUri) {
                        ImageRequest.Builder(context)
                            .data(artUri)
                            .size(720, 720)
                            .allowHardware(false)
                            .transformations(GreenHiveLetterboxCropTransformation)
                            .crossfade(true)
                            .build()
                    }
                    AsyncImage(
                        model = heroImageRequest,
                        imageLoader = imageLoader,
                        contentDescription = currentSong?.title ?: "Album Art",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (isWideArt) Modifier.blur(28.dp) else Modifier),
                        onSuccess = { res ->
                            val d = res.result.drawable
                            if (d.intrinsicWidth > 4 && d.intrinsicHeight > 4) {
                                artAspectRatio = d.intrinsicWidth.toFloat() / d.intrinsicHeight.toFloat()
                                artSucceeded = true
                            } else {
                                artFailed = true
                            }
                        },
                        onError = {
                            artSucceeded = false
                            artFailed = true
                        }
                    )
                    if (isWideArt) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(GreenHiveColors.DeepOliveBg.copy(alpha = 0.24f))
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(totalHeight * (domeApexFraction * 0.94f))
                                .align(Alignment.TopCenter)
                                .clipToBounds(),
                            contentAlignment = Alignment.Center
                        ) {
                            val wideForegroundRequest = remember(context, artUri) {
                                ImageRequest.Builder(context)
                                    .data(artUri)
                                    .size(720, 720)
                                    .allowHardware(false)
                                    .transformations(GreenHiveLetterboxCropTransformation)
                                    .crossfade(false)
                                    .build()
                            }
                            AsyncImage(
                                model = wideForegroundRequest,
                                imageLoader = imageLoader,
                                contentDescription = null,
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                                    .drawWithContent {
                                        drawContent()
                                        drawRect(
                                            brush = Brush.verticalGradient(
                                                0.00f to Color.Transparent,
                                                0.08f to Color.Black,
                                                0.86f to Color.Black,
                                                1.00f to Color.Transparent
                                            ),
                                            blendMode = BlendMode.DstIn
                                        )
                                    }
                            )
                        }
                    }
                }
            }

            // Warm olive-golden vignette overlay blending into the curved dome (skipped above dome when visualization is active so visualizer flows cleanly from behind the arc to the top)
            if (!isVisualizationEnabled) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.00f to Color.Black.copy(alpha = 0.16f),
                                    0.45f to GreenHiveColors.OliveCanvasMid.copy(alpha = 0.22f),
                                    0.72f to GreenHiveColors.CardOliveTop.copy(alpha = 0.78f),
                                    0.90f to GreenHiveColors.OliveCanvasMid.copy(alpha = 0.96f),
                                    1.00f to GreenHiveColors.DeepOliveBg
                                )
                            )
                        )
                )
            }
        }

        // 2. Curved Round Title & Artist Banner following the exact arch line above the seek bar
        // Matching AutoScrollText timing: 3s pause -> 38 px/s scroll -> 3s pause -> 500ms smooth return -> repeat
        val textEdit = LocalAppTextEditSettings.current
        val currentTrackNumber = remember(currentIndex, allSongs) {
            if (allSongs.isNotEmpty()) String.format("%02d", currentIndex + 1) else "01"
        }
        val rawCurvedTitle = currentSong?.title?.ifBlank { "Audio Track" } ?: "Audio Track"
        val rawCurvedSubtitle = "$currentTrackNumber  •  ${currentSong?.artist?.ifBlank { "Unknown Artist" }?.uppercase() ?: "NAASIR MUSIC"}"
        val curvedTitle = if (textEdit.isEnabled && textEdit.isAllCaps) rawCurvedTitle.uppercase() else rawCurvedTitle
        val curvedSubtitle = if (textEdit.isEnabled && textEdit.isAllCaps) rawCurvedSubtitle.uppercase() else rawCurvedSubtitle

        val customTypeface = remember(context, textEdit.isEnabled, textEdit.fontStyleIndex, textEdit.weightModeIndex, textEdit.isItalic) {
            val baseTf = if (textEdit.isEnabled) {
                val resId = AppTextFontStyle.fromIndex(textEdit.fontStyleIndex).fontResId
                if (resId != null) {
                    try { ResourcesCompat.getFont(context, resId) ?: Typeface.DEFAULT } catch (_: Throwable) { Typeface.DEFAULT }
                } else {
                    Typeface.DEFAULT
                }
            } else {
                Typeface.DEFAULT
            }
            val isBoldWeight = if (textEdit.isEnabled && textEdit.weightModeIndex > 0) {
                textEdit.weightModeIndex >= AppTextWeightMode.SEMI_BOLD.index
            } else {
                true
            }
            val tfStyle = when {
                isBoldWeight && textEdit.isEnabled && textEdit.isItalic -> Typeface.BOLD_ITALIC
                textEdit.isEnabled && textEdit.isItalic -> Typeface.ITALIC
                isBoldWeight -> Typeface.BOLD
                else -> Typeface.NORMAL
            }
            Typeface.create(baseTf, tfStyle)
        }

        val edgeMarginPx = with(density) { 24.dp.toPx() }
        val artistRadiusPx = domeRadiusPx + with(density) { 36.dp.toPx() }
        val titleRadiusPx = domeRadiusPx + with(density) { 13.dp.toPx() }
        val titleTextSizePx = with(density) { 18.sp.toPx() }
        val artistTextSizePx = with(density) { 11.5.sp.toPx() }
        val shadowOffsetYPx = with(density) { 1.5.dp.toPx() }
        val smoothTextFlags = AndroidPaint.ANTI_ALIAS_FLAG or
            AndroidPaint.SUBPIXEL_TEXT_FLAG or
            AndroidPaint.LINEAR_TEXT_FLAG

        val effectiveOutlinePx = with(density) {
            val dpVal = if (textEdit.isEnabled && textEdit.outlineEnabled) (textEdit.outlineWidthDp * 2f) else 4.2f
            dpVal.dp.toPx()
        }
        val effectiveArtistOutlinePx = with(density) {
            val dpVal = if (textEdit.isEnabled && textEdit.outlineEnabled) (textEdit.outlineWidthDp * 1.7f) else 3.2f
            dpVal.dp.toPx()
        }
        val useNativeOutline = (textEdit.isEnabled && textEdit.outlineEnabled) || isVisualizationEnabled
        val outlineColorInt = if (textEdit.isEnabled && textEdit.outlineEnabled) {
            textEdit.outlineColorHex.toInt()
        } else {
            android.graphics.Color.argb(232, 8, 12, 3)
        }
        val resolvedTitleColorInt = if (textEdit.isEnabled && textEdit.useCustomTextColor) {
            Color(textEdit.textColorHex).copy(alpha = textEdit.opacity).toArgb()
        } else {
            Color.White.copy(alpha = if (textEdit.isEnabled) textEdit.opacity else 1f).toArgb()
        }
        val resolvedArtistColorInt = if (textEdit.isEnabled && textEdit.useCustomTextColor) {
            Color(textEdit.textColorHex).copy(alpha = (0.88f * textEdit.opacity).coerceIn(0.25f, 1f)).toArgb()
        } else {
            GreenHiveColors.AcidLime.copy(alpha = if (textEdit.isEnabled) textEdit.opacity else 1f).toArgb()
        }
        val extraLetterSpacingEm = if (textEdit.isEnabled && kotlin.math.abs(textEdit.letterSpacingSp) > 0.04f) {
            textEdit.letterSpacingSp / 16f
        } else {
            0f
        }
        val customShadowBlurPx = with(density) { textEdit.shadowBlurDp.dp.toPx() }.coerceAtLeast(1f)
        val customShadowX = with(density) { textEdit.shadowOffsetXDp.dp.toPx() }
        val customShadowY = with(density) { textEdit.shadowOffsetYDp.dp.toPx() }

        val titleStrokePaint = remember(titleTextSizePx, effectiveOutlinePx, customTypeface, outlineColorInt, extraLetterSpacingEm) {
            TextPaint(smoothTextFlags).apply {
                color = outlineColorInt
                textSize = titleTextSizePx
                typeface = customTypeface
                letterSpacing = extraLetterSpacingEm
                style = AndroidPaint.Style.STROKE
                strokeWidth = effectiveOutlinePx
                strokeJoin = AndroidPaint.Join.ROUND
                strokeCap = AndroidPaint.Cap.ROUND
                hinting = AndroidPaint.HINTING_OFF
            }
        }
        val artistStrokePaint = remember(artistTextSizePx, effectiveArtistOutlinePx, customTypeface, outlineColorInt, extraLetterSpacingEm) {
            TextPaint(smoothTextFlags).apply {
                color = outlineColorInt
                textSize = artistTextSizePx
                typeface = customTypeface
                letterSpacing = 0.08f + extraLetterSpacingEm
                style = AndroidPaint.Style.STROKE
                strokeWidth = effectiveArtistOutlinePx
                strokeJoin = AndroidPaint.Join.ROUND
                strokeCap = AndroidPaint.Cap.ROUND
                hinting = AndroidPaint.HINTING_OFF
            }
        }
        val titlePaint = remember(titleTextSizePx, customTypeface, resolvedTitleColorInt, extraLetterSpacingEm, textEdit.isEnabled, textEdit.shadowEnabled, customShadowBlurPx, customShadowX, customShadowY, textEdit.shadowColorHex) {
            TextPaint(smoothTextFlags).apply {
                color = resolvedTitleColorInt
                textSize = titleTextSizePx
                typeface = customTypeface
                letterSpacing = extraLetterSpacingEm
                hinting = AndroidPaint.HINTING_OFF
                if (textEdit.isEnabled && textEdit.shadowEnabled) {
                    setShadowLayer(customShadowBlurPx, customShadowX, customShadowY, textEdit.shadowColorHex.toInt())
                }
            }
        }
        val titleShadowPaint = remember(titleTextSizePx, customTypeface, extraLetterSpacingEm) {
            TextPaint(smoothTextFlags).apply {
                color = android.graphics.Color.argb(150, 10, 14, 3)
                textSize = titleTextSizePx
                typeface = customTypeface
                letterSpacing = extraLetterSpacingEm
                hinting = AndroidPaint.HINTING_OFF
            }
        }
        val artistPaint = remember(artistTextSizePx, customTypeface, resolvedArtistColorInt, extraLetterSpacingEm, textEdit.isEnabled, textEdit.shadowEnabled, customShadowBlurPx, customShadowX, customShadowY, textEdit.shadowColorHex) {
            TextPaint(smoothTextFlags).apply {
                color = resolvedArtistColorInt
                textSize = artistTextSizePx
                typeface = customTypeface
                letterSpacing = 0.08f + extraLetterSpacingEm
                hinting = AndroidPaint.HINTING_OFF
                if (textEdit.isEnabled && textEdit.shadowEnabled) {
                    setShadowLayer(customShadowBlurPx, customShadowX, customShadowY, textEdit.shadowColorHex.toInt())
                }
            }
        }
        val artistShadowPaint = remember(artistTextSizePx, customTypeface, extraLetterSpacingEm) {
            TextPaint(smoothTextFlags).apply {
                color = android.graphics.Color.argb(135, 10, 14, 3)
                textSize = artistTextSizePx
                typeface = customTypeface
                letterSpacing = 0.08f + extraLetterSpacingEm
                hinting = AndroidPaint.HINTING_OFF
            }
        }

        val halfSpanX = (domeCenterX - edgeMarginPx).coerceAtLeast(1f)
        val titleHalfRad = kotlin.math.asin((halfSpanX / titleRadiusPx).coerceIn(-0.96f, 0.96f))
        val artistHalfRad = kotlin.math.asin((halfSpanX / artistRadiusPx).coerceIn(-0.96f, 0.96f))
        val titleArcLenPx = 2f * titleRadiusPx * titleHalfRad
        val artistArcLenPx = 2f * artistRadiusPx * artistHalfRad

        val titleWidthPx = remember(curvedTitle, titlePaint) { titlePaint.measureText(curvedTitle) }
        val artistWidthPx = remember(curvedSubtitle, artistPaint) { artistPaint.measureText(curvedSubtitle) }

        val titleOverflowing = titleWidthPx > titleArcLenPx
        val artistOverflowing = artistWidthPx > artistArcLenPx

        val titleScrollOffset = rememberCurvedAutoScrollOffset(
            text = curvedTitle,
            maxScrollOffset = if (titleOverflowing) (titleWidthPx - titleArcLenPx) else 0f
        )
        val artistScrollOffset = rememberCurvedAutoScrollOffset(
            text = curvedSubtitle,
            maxScrollOffset = if (artistOverflowing) (artistWidthPx - artistArcLenPx) else 0f
        )

        Box(modifier = Modifier.fillMaxSize()) {
            // Accessibility & test semantics nodes matching curved header text
            Box(
                modifier = Modifier
                    .size(1.dp)
                    .semantics { contentDescription = curvedTitle }
                    .testTag("now_playing_title_box")
            )
            Box(
                modifier = Modifier
                    .size(1.dp)
                    .semantics { contentDescription = curvedSubtitle }
                    .testTag("now_playing_subtitle_box")
            )

            val edgeFadePx = with(density) { 14.dp.toPx() }
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        val w = size.width.coerceAtLeast(1f)
                        val leftStartFrac = (edgeMarginPx / w).coerceIn(0f, 0.45f)
                        val leftEndFrac = ((edgeMarginPx + edgeFadePx) / w).coerceIn(leftStartFrac + 0.001f, 0.49f)
                        val rightStartFrac = ((w - edgeMarginPx - edgeFadePx) / w).coerceIn(0.51f, 0.999f)
                        val rightEndFrac = ((w - edgeMarginPx) / w).coerceIn(rightStartFrac + 0.001f, 1f)
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Transparent,
                                    leftStartFrac to Color.Transparent,
                                    leftEndFrac to Color.Black,
                                    rightStartFrac to Color.Black,
                                    rightEndFrac to Color.Transparent,
                                    1.0f to Color.Transparent
                                )
                            ),
                            blendMode = BlendMode.DstIn
                        )
                    }
            ) {
                val artistRunwayPx = artistWidthPx + 240f
                val artistHalfDeg = Math.toDegrees(artistHalfRad.toDouble()).toFloat()
                val artistArcPath = buildExtendedCurvedArcPath(
                    centerX = domeCenterX,
                    centerY = domeCenterY,
                    radiusPx = artistRadiusPx,
                    halfRad = artistHalfRad,
                    halfDeg = artistHalfDeg,
                    runwayPx = artistRunwayPx
                )

                val titleRunwayPx = titleWidthPx + 240f
                val titleHalfDeg = Math.toDegrees(titleHalfRad.toDouble()).toFloat()
                val titleArcPath = buildExtendedCurvedArcPath(
                    centerX = domeCenterX,
                    centerY = domeCenterY,
                    radiusPx = titleRadiusPx,
                    halfRad = titleHalfRad,
                    halfDeg = titleHalfDeg,
                    runwayPx = titleRunwayPx
                )

                if (isVisualizationEnabled) {
                    val scrimMaxA = kotlin.math.asin((domeCenterX / domeRadiusPx).coerceIn(-0.99f, 0.99f))
                    val scrimRadius = domeRadiusPx + 24.dp.toPx()
                    val scrimPath = Path().apply {
                        val steps = 64
                        for (i in 0..steps) {
                            val t = i.toFloat() / steps
                            val a = -scrimMaxA + (2f * scrimMaxA) * t
                            val px = domeCenterX + scrimRadius * sin(a)
                            val py = domeCenterY - scrimRadius * cos(a)
                            if (i == 0) moveTo(px, py) else lineTo(px, py)
                        }
                    }
                    drawPath(
                        path = scrimPath,
                        color = Color(0xFF0A0F03).copy(alpha = 0.34f),
                        style = Stroke(width = 62.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawPath(
                        path = scrimPath,
                        color = Color(0xFF0A0F03).copy(alpha = 0.38f),
                        style = Stroke(width = 40.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                drawIntoCanvas { canvas ->
                    val native = canvas.nativeCanvas
                    val saveCount = native.save()
                    native.clipRect(edgeMarginPx, 0f, size.width - edgeMarginPx, size.height)

                    if (artistOverflowing) {
                        val artistHOffset = artistRunwayPx - artistScrollOffset
                        artistShadowPaint.textAlign = AndroidPaint.Align.LEFT
                        artistStrokePaint.textAlign = AndroidPaint.Align.LEFT
                        artistPaint.textAlign = AndroidPaint.Align.LEFT
                        native.drawTextOnPath(curvedSubtitle, artistArcPath, artistHOffset, shadowOffsetYPx * 0.7f, artistShadowPaint)
                        if (useNativeOutline) {
                            native.drawTextOnPath(curvedSubtitle, artistArcPath, artistHOffset, 0f, artistStrokePaint)
                        }
                        native.drawTextOnPath(curvedSubtitle, artistArcPath, artistHOffset, 0f, artistPaint)
                    } else {
                        artistShadowPaint.textAlign = AndroidPaint.Align.CENTER
                        artistStrokePaint.textAlign = AndroidPaint.Align.CENTER
                        artistPaint.textAlign = AndroidPaint.Align.CENTER
                        native.drawTextOnPath(curvedSubtitle, artistArcPath, 0f, shadowOffsetYPx * 0.7f, artistShadowPaint)
                        if (useNativeOutline) {
                            native.drawTextOnPath(curvedSubtitle, artistArcPath, 0f, 0f, artistStrokePaint)
                        }
                        native.drawTextOnPath(curvedSubtitle, artistArcPath, 0f, 0f, artistPaint)
                    }

                    if (titleOverflowing) {
                        val titleHOffset = titleRunwayPx - titleScrollOffset
                        titleShadowPaint.textAlign = AndroidPaint.Align.LEFT
                        titleStrokePaint.textAlign = AndroidPaint.Align.LEFT
                        titlePaint.textAlign = AndroidPaint.Align.LEFT
                        native.drawTextOnPath(curvedTitle, titleArcPath, titleHOffset, shadowOffsetYPx, titleShadowPaint)
                        if (useNativeOutline) {
                            native.drawTextOnPath(curvedTitle, titleArcPath, titleHOffset, 0f, titleStrokePaint)
                        }
                        native.drawTextOnPath(curvedTitle, titleArcPath, titleHOffset, 0f, titlePaint)
                    } else {
                        titleShadowPaint.textAlign = AndroidPaint.Align.CENTER
                        titleStrokePaint.textAlign = AndroidPaint.Align.CENTER
                        titlePaint.textAlign = AndroidPaint.Align.CENTER
                        native.drawTextOnPath(curvedTitle, titleArcPath, 0f, shadowOffsetYPx, titleShadowPaint)
                        if (useNativeOutline) {
                            native.drawTextOnPath(curvedTitle, titleArcPath, 0f, 0f, titleStrokePaint)
                        }
                        native.drawTextOnPath(curvedTitle, titleArcPath, 0f, 0f, titlePaint)
                    }

                    native.restoreToCount(saveCount)
                }
            }
        }

        // 3. Curved Olive Moss Dome Background + Radial Glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            val domePath = Path().apply {
                val leftEdgeAngleRad = kotlin.math.asin((domeCenterX / domeRadiusPx).coerceIn(-0.99f, 0.99f))
                val steps = 64
                val startAngle = -leftEdgeAngleRad
                val endAngle = leftEdgeAngleRad
                for (i in 0..steps) {
                    val t = i.toFloat() / steps
                    val a = startAngle + (endAngle - startAngle) * t
                    val px = domeCenterX + domeRadiusPx * sin(a)
                    val py = domeCenterY - domeRadiusPx * cos(a)
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }

            // Deep olive / Morning botanical dome body
            drawPath(
                path = domePath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        GreenHiveColors.CardOliveTop,
                        GreenHiveColors.OliveCanvasMid,
                        GreenHiveColors.DeepOliveBg
                    ),
                    startY = domeApexY,
                    endY = size.height
                )
            )

            // Warm olive-moss radial aura behind heart & Play orb matching screenshot glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        GreenHiveColors.OliveMossBright.copy(alpha = 0.56f),
                        GreenHiveColors.OliveMossGlow.copy(alpha = 0.28f),
                        Color.Transparent
                    ),
                    center = Offset(domeCenterX, domeApexY + (size.height - domeApexY) * 0.42f),
                    radius = size.width * 0.58f
                ),
                center = Offset(domeCenterX, domeApexY + (size.height - domeApexY) * 0.42f),
                radius = size.width * 0.58f
            )

            // Subtle luminous olive hairline rim along the top dome curve
            val rimPath = Path().apply {
                val maxA = kotlin.math.asin((domeCenterX / domeRadiusPx).coerceIn(-0.99f, 0.99f))
                val steps = 64
                for (i in 0..steps) {
                    val t = i.toFloat() / steps
                    val a = -maxA + (2f * maxA) * t
                    val px = domeCenterX + domeRadiusPx * sin(a)
                    val py = domeCenterY - domeRadiusPx * cos(a)
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
            }
            drawPath(
                path = rimPath,
                brush = Brush.horizontalGradient(
                    listOf(
                        Color.Transparent,
                        GreenHiveColors.AcidLime.copy(alpha = 0.40f),
                        Color.Transparent
                    )
                ),
                style = Stroke(width = 1.4.dp.toPx())
            )
        }

        // 4. Bottom Dome Interactive Section: Curved Arc Seek Bar + Heart + Timestamp + Shuffle/Repeat + Wing Prev/Next + White/Lime Play Vortex
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(totalHeight * (1f - domeApexFraction))
                .align(Alignment.BottomCenter)
                .padding(bottom = if (isBottomBarVisible) 6.dp else 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Interactive Curved Arc Seek Bar + Centered Heart + Left/Right Timers & Centered Song Count
            val songCountText = if (allSongs.isNotEmpty()) {
                "${currentIndex + 1} / ${allSongs.size}"
            } else {
                "0 / 0"
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                GreenHiveCurvedArcSeekBar(
                    progressRatio = displayRatio,
                    enabled = true,
                    isWavy = isSeekBarWavy,
                    isPlaying = isPlaying,
                    onRatioChanging = { ratio ->
                        isDraggingSeek = true
                        dragSeekRatio = ratio
                    },
                    onRatioCommitted = { ratio ->
                        onSeekTo((ratio * effectiveDuration).toLong())
                        isDraggingSeek = false
                    },
                    onTapRatio = { ratio ->
                        onSeekTo((ratio * effectiveDuration).toLong())
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .padding(horizontal = 24.dp)
                        .testTag("track_progress_slider")
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = GreenHiveColors.CardOliveTop.copy(alpha = 0.78f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, GreenHiveColors.AcidLime.copy(alpha = 0.36f)),
                    modifier = Modifier
                        .padding(top = 20.dp)
                        .testTag("green_hive_song_count")
                ) {
                    Text(
                        text = songCountText,
                        color = GreenHiveColors.InkPrimary,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.3.sp,
                        style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 52.dp, start = 24.dp, end = 24.dp)
                ) {
                    Text(
                        text = formatHiveMs(displayPosMs),
                        color = GreenHiveColors.InkPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.4.sp,
                        style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .testTag("current_playback_timestamp")
                    )

                    IconButton(
                        onClick = { currentSong?.id?.let { onToggleFavorite(it) } },
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(40.dp)
                            .springBounce(
                                isCircle = true,
                                shadowColor = if (isFavorite) Color(0xFFEF4444) else GreenHiveColors.AcidLime,
                                pressedScale = 0.82f,
                                restingGlowAlpha = if (isFavorite) 0.32f else 0.10f,
                                pressedGlowAlpha = 0.64f,
                                glowSpreadDp = 8.dp
                            )
                            .testTag("now_playing_heart_button")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = if (isFavorite) "Remove from Favorites" else "Add to Favorites",
                            tint = if (isFavorite) Color(0xFFEF4444) else GreenHiveColors.AcidLime,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Text(
                        text = formatHiveMs(effectiveDuration),
                        color = GreenHiveColors.InkPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.4.sp,
                        style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .testTag("total_duration_timestamp")
                    )
                }
            }

            // Shuffle + Repeat
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 42.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GreenHiveCircleControlButton(
                    size = 48.dp,
                    isActive = shuffleEnabled,
                    enabled = true,
                    onClick = onToggleShuffle,
                    testTag = "shuffle_button"
                ) {
                    Icon(
                        imageVector = Icons.Default.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (shuffleEnabled) GreenHiveColors.AcidLime else GreenHiveColors.InkPrimary.copy(alpha = 0.88f),
                        modifier = Modifier.size(21.dp)
                    )
                }

                GreenHiveCircleControlButton(
                    size = 48.dp,
                    isActive = repeatMode != RepeatMode.OFF,
                    enabled = true,
                    onClick = onCycleRepeat,
                    testTag = "repeat_button"
                ) {
                    Icon(
                        imageVector = if (repeatMode == RepeatMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                        contentDescription = "Repeat: ${repeatMode.name}",
                        tint = if (repeatMode != RepeatMode.OFF) GreenHiveColors.AcidLime else GreenHiveColors.InkPrimary.copy(alpha = 0.88f),
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            // Bottom Wing Previous/Next Lobes + Center White/Lime Swirling Vortex Play/Pause Orb
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isBottomBarVisible) 128.dp else 142.dp)
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                // Dark Sculpted Wing Bar connecting Previous & Next seamlessly behind the central orb
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(74.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    GreenHiveColors.CardOliveTop,
                                    GreenHiveColors.OliveCanvasMid,
                                    GreenHiveColors.CardOliveTop
                                )
                            )
                        )
                        .border(1.dp, GreenHiveColors.SageBorder, RoundedCornerShape(50)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Left Wing: Previous (tap=Prev, hold=Rewind)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(74.dp)
                            .springBounce(
                                shadowColor = GreenHiveColors.AcidLime,
                                pressedScale = 0.94f,
                                restingGlowAlpha = if (isRewinding) 0.22f else 0.06f,
                                pressedGlowAlpha = 0.42f,
                                glowSpreadDp = 7.dp,
                                cornerRadiusDp = 37.dp
                            )
                            .clip(RoundedCornerShape(topStart = 37.dp, bottomStart = 37.dp))
                            .holdableTransportGesture(
                                onClick = onPrevious,
                                onHoldStart = onStartRewind,
                                onHoldEnd = onStopRewind
                            )
                            .testTag("previous_button"),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipPrevious,
                            contentDescription = "Previous Track",
                            tint = if (isRewinding) GreenHiveColors.AcidLime else GreenHiveColors.InkPrimary,
                            modifier = Modifier
                                .padding(start = 30.dp)
                                .size(26.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(122.dp))

                    // Right Wing: Next (tap=Next, hold=Fast-Forward)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(74.dp)
                            .springBounce(
                                shadowColor = GreenHiveColors.AcidLime,
                                pressedScale = 0.94f,
                                restingGlowAlpha = if (isFastForwarding) 0.22f else 0.06f,
                                pressedGlowAlpha = 0.42f,
                                glowSpreadDp = 7.dp,
                                cornerRadiusDp = 37.dp
                            )
                            .clip(RoundedCornerShape(topEnd = 37.dp, bottomEnd = 37.dp))
                            .holdableTransportGesture(
                                onClick = onNext,
                                onHoldStart = onStartFastForward,
                                onHoldEnd = onStopFastForward
                            )
                            .testTag("next_button"),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = "Next Track",
                            tint = if (isFastForwarding) GreenHiveColors.AcidLime else GreenHiveColors.InkPrimary,
                            modifier = Modifier
                                .padding(end = 30.dp)
                                .size(26.dp)
                        )
                    }
                }

                // Center Orbital Play/Pause Vortex Ring + Acid Lime Top Arc Block + Pure White Play Disc
                GreenHiveOrbitalPlayButton(
                    isPlaying = isPlaying,
                    enabled = true,
                    onClick = onTogglePlayPause
                )
            }
        }
            }
        }
    }
}

@Composable
private fun GreenHiveCurvedArcSeekBar(
    progressRatio: Float,
    enabled: Boolean,
    isWavy: Boolean = true,
    isPlaying: Boolean = true,
    onRatioChanging: (Float) -> Unit,
    onRatioCommitted: (Float) -> Unit,
    onTapRatio: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val lifecycleActive = rememberIsLifecycleActive()
    var wavePhase by remember { mutableFloatStateOf(0f) }
    val waveAmpScale by animateFloatAsState(
        targetValue = if (isWavy && isPlaying) 1f else 0f,
        animationSpec = tween(durationMillis = 320),
        label = "green_hive_arc_wave_amp"
    )

    LaunchedEffect(isWavy, isPlaying, lifecycleActive) {
        if (!isWavy || !isPlaying || !lifecycleActive) return@LaunchedEffect
        var lastFrameNanos = 0L
        var lastEmitNanos = 0L
        val twoPi = (2.0 * PI).toFloat()
        val speedRadPerSec = 2.2f
        while (isActive) {
            withFrameNanos { frameNanos ->
                if (lastFrameNanos == 0L) {
                    lastFrameNanos = frameNanos
                    lastEmitNanos = frameNanos
                    return@withFrameNanos
                }
                if (frameNanos - lastEmitNanos >= AnimationFramePacer.MIN_FRAME_INTERVAL_NANOS) {
                    val dtSec = ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.08f)
                    lastFrameNanos = frameNanos
                    lastEmitNanos = frameNanos
                    wavePhase = (wavePhase + speedRadPerSec * dtSec) % twoPi
                }
            }
        }
    }

    val wavePath = remember { Path() }

    Canvas(
        modifier = modifier
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    val padX = 10.dp.toPx()
                    val usableW = (size.width.toFloat() - padX * 2f).coerceAtLeast(1f)
                    val ratio = ((offset.x - padX) / usableW).coerceIn(0f, 1f)
                    onTapRatio(ratio)
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                var latestDragRatio = 0f
                detectDragGestures(
                    onDragStart = { offset ->
                        val padX = 10.dp.toPx()
                        val usableW = (size.width.toFloat() - padX * 2f).coerceAtLeast(1f)
                        latestDragRatio = ((offset.x - padX) / usableW).coerceIn(0f, 1f)
                        onRatioChanging(latestDragRatio)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val padX = 10.dp.toPx()
                        val usableW = (size.width.toFloat() - padX * 2f).coerceAtLeast(1f)
                        latestDragRatio = ((change.position.x - padX) / usableW).coerceIn(0f, 1f)
                        onRatioChanging(latestDragRatio)
                    },
                    onDragEnd = {
                        onRatioCommitted(latestDragRatio)
                    },
                    onDragCancel = {
                        onRatioCommitted(latestDragRatio)
                    }
                )
            }
    ) {
        val w = size.width
        val h = size.height
        val padX = 10.dp.toPx()
        val usableW = (w - padX * 2f).coerceAtLeast(1f)
        val halfSpan = usableW / 2f
        val cx = w / 2f
        val peakY = 10.dp.toPx()
        val endY = (h - 8.dp.toPx()).coerceAtLeast(peakY + 14.dp.toPx())
        val sagitta = (endY - peakY).coerceAtLeast(1f)
        val radius = (halfSpan * halfSpan + sagitta * sagitta) / (2f * sagitta)
        val centerY = peakY + radius
        val maxAngleRad = kotlin.math.asin((halfSpan / radius).coerceIn(-0.99f, 0.99f))
        val steps = 72

        fun arcPoint(t: Float): Offset {
            val a = -maxAngleRad + (2f * maxAngleRad) * t
            return Offset(
                x = cx + radius * sin(a),
                y = centerY - radius * cos(a)
            )
        }

        val clampedRatio = progressRatio.coerceIn(0f, 1f)
        val arcInactiveColor = Color.White.copy(alpha = 0.22f)
        val arcActiveColor = Color.White

        // Clean unplayed remainder arc track (clampedRatio .. 1f)
        if (clampedRatio < 0.995f) {
            val bgPath = Path()
            val remainSteps = ((1f - clampedRatio) * steps).roundToInt().coerceAtLeast(4)
            for (i in 0..remainSteps) {
                val t = clampedRatio + (1f - clampedRatio) * (i.toFloat() / remainSteps)
                val pt = arcPoint(t)
                if (i == 0) bgPath.moveTo(pt.x, pt.y) else bgPath.lineTo(pt.x, pt.y)
            }
            drawPath(
                path = bgPath,
                color = arcInactiveColor,
                style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Bright white / crisp lime played arc (live wave along arc normal when wavy+playing, clean flat arc otherwise)
        if (clampedRatio > 0.005f) {
            val maxAmpPx = 3.4.dp.toPx() * waveAmpScale
            if (maxAmpPx > 0.25f && clampedRatio > 0.03f) {
                val waveSteps = 96
                val edgeT = minOf(0.08f, clampedRatio * 0.28f)
                wavePath.reset()
                for (i in 0..waveSteps) {
                    val t = clampedRatio * (i.toFloat() / waveSteps)
                    val a = -maxAngleRad + (2f * maxAngleRad) * t
                    val baseX = cx + radius * sin(a)
                    val baseY = centerY - radius * cos(a)
                    val startEnv = if (t < edgeT && edgeT > 0f) {
                        sin((t / edgeT) * (PI / 2.0)).toFloat()
                    } else 1f
                    val endDist = clampedRatio - t
                    val endEnv = if (endDist < edgeT && edgeT > 0f) {
                        sin((endDist / edgeT) * (PI / 2.0)).toFloat()
                    } else 1f
                    val env = minOf(startEnv, endEnv)
                    val waveOff = maxAmpPx * env * sin(t * 28f - wavePhase)
                    val px = baseX + sin(a) * waveOff
                    val py = baseY - cos(a) * waveOff
                    if (i == 0) wavePath.moveTo(px, py) else wavePath.lineTo(px, py)
                }
                drawPath(
                    path = wavePath,
                    color = GreenHiveColors.AcidLime.copy(alpha = 0.26f),
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = wavePath,
                    color = arcActiveColor,
                    style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            } else {
                val activeSteps = (steps * clampedRatio).roundToInt().coerceAtLeast(1)
                val activePath = Path()
                for (i in 0..activeSteps) {
                    val t = (i.toFloat() / steps).coerceAtMost(clampedRatio)
                    val pt = arcPoint(t)
                    if (i == 0) activePath.moveTo(pt.x, pt.y) else activePath.lineTo(pt.x, pt.y)
                }
                drawPath(
                    path = activePath,
                    color = GreenHiveColors.AcidLime.copy(alpha = 0.24f),
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                )
                drawPath(
                    path = activePath,
                    color = arcActiveColor,
                    style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        val thumbPos = arcPoint(clampedRatio)
        // Glowing thumb dot sitting on the curved arc
        drawCircle(
            color = GreenHiveColors.AcidLime.copy(alpha = 0.28f),
            radius = 11.dp.toPx(),
            center = thumbPos
        )
        drawCircle(
            color = arcActiveColor,
            radius = 6.5.dp.toPx(),
            center = thumbPos
        )
    }
}

@Composable
private fun GreenHiveCircleControlButton(
    size: androidx.compose.ui.unit.Dp,
    isActive: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit
) {
    val btnStyle = LocalAppButtonStyleSettings.current
    val hiveSurface = GreenHiveColors.CardOliveTop
    val orbShape = if (btnStyle.isEnabled) btnStyle.resolveOrbShape() else CircleShape
    val resolvedGlow = if (btnStyle.isEnabled) btnStyle.resolveGlowColor(GreenHiveColors.AcidLime) else GreenHiveColors.AcidLime
    val bgBrush = if (btnStyle.isEnabled) {
        btnStyle.resolveBackgroundBrush(
            primaryFallback = GreenHiveColors.AcidLime,
            secondaryFallback = GreenHiveColors.OliveGold,
            isOutlinedVariant = !isActive,
            surfaceColor = hiveSurface
        )
    } else {
        val solidBg = if (isActive) GreenHiveColors.AcidLime.copy(alpha = 0.26f) else GreenHiveColors.CardOliveBottom.copy(alpha = 0.92f)
        Brush.linearGradient(listOf(solidBg, solidBg))
    }
    val borderStroke = if (btnStyle.isEnabled) {
        btnStyle.resolveBorderStroke(
            primaryFallback = GreenHiveColors.AcidLime,
            isOutlinedVariant = !isActive,
            surfaceColor = hiveSurface
        )
    } else {
        BorderStroke(
            width = if (isActive) 1.8.dp else 1.dp,
            color = if (isActive) GreenHiveColors.AcidLime else GreenHiveColors.SageBorder
        )
    }
    Box(
        modifier = Modifier
            .size(size)
            .springBounce(
                enabled = enabled,
                isCircle = orbShape == CircleShape,
                shape = orbShape,
                shadowColor = resolvedGlow,
                pressedScale = 0.86f,
                restingGlowAlpha = if (isActive) 0.24f else 0.10f,
                pressedGlowAlpha = 0.56f,
                glowSpreadDp = 8.dp
            )
            .clip(orbShape)
            .background(bgBrush)
            .then(if (borderStroke != null) Modifier.border(borderStroke, orbShape) else Modifier)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun GreenHiveOrbitalPlayWaveCanvas(
    settings: OrbitalWaveSettings,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val lifecycleActive = com.example.ui.components.rememberIsLifecycleActive()
    val isOrbitalActive = settings.enabled && isPlaying && lifecycleActive
    val activeSpin by com.example.ui.components.rememberCappedAnimationPhase(
        isActive = isOrbitalActive,
        cycleDurationMs = 7000,
        targetValue = 360f,
        targetFps = com.example.ui.components.AnimationFramePacer.TARGET_MAX_FPS
    )
    val counterSpinPhase by com.example.ui.components.rememberCappedAnimationPhase(
        isActive = isOrbitalActive,
        cycleDurationMs = 10000,
        targetValue = 360f,
        targetFps = com.example.ui.components.AnimationFramePacer.TARGET_MAX_FPS
    )
    val pulsePhase by com.example.ui.components.rememberCappedAnimationPhase(
        isActive = isOrbitalActive,
        cycleDurationMs = 2400,
        targetValue = 1f,
        targetFps = com.example.ui.components.AnimationFramePacer.TARGET_MAX_FPS
    )
    val activeCounter = if (isOrbitalActive) (360f - counterSpinPhase) else 0f
    val primaryColor = Color(settings.color.primaryHex)
    val secondaryColor = Color(settings.color.secondaryHex)

    Canvas(modifier = modifier.testTag("green_hive_orbital_wave")) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val outerR = size.minDimension * 0.46f

        // Concentric pedestal circle
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(GreenHiveColors.CardOliveTop, GreenHiveColors.DeepOliveBg)
            ),
            radius = outerR * 1.04f,
            center = Offset(cx, cy)
        )

        if (!settings.enabled) {
            drawCircle(
                color = GreenHiveColors.SageBorder,
                radius = outerR,
                center = Offset(cx, cy),
                style = Stroke(width = 1.4.dp.toPx())
            )
            return@Canvas
        }

        // Outer subtle groove ring tinted with chosen color
        drawCircle(
            color = primaryColor.copy(alpha = 0.24f),
            radius = outerR,
            center = Offset(cx, cy),
            style = Stroke(width = 1.6.dp.toPx())
        )

        when (settings.style) {
            OrbitalWaveStyle.ORBITAL_VORTEX -> {
                val wedgeR = outerR * 0.90f
                drawArc(
                    color = primaryColor,
                    startAngle = -108f,
                    sweepAngle = 36f,
                    useCenter = false,
                    topLeft = Offset(cx - wedgeR, cy - wedgeR),
                    size = Size(wedgeR * 2f, wedgeR * 2f),
                    style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Butt)
                )
                val ellipseAngles = listOf(0f, 52f, 108f, 155f)
                ellipseAngles.forEachIndexed { idx, baseDeg ->
                    val spin = if (idx % 2 == 0) activeSpin else activeCounter
                    rotate(degrees = baseDeg + spin, pivot = Offset(cx, cy)) {
                        val rx = outerR * (0.76f + (idx % 2) * 0.05f)
                        val ry = outerR * (0.64f + ((idx + 1) % 2) * 0.04f)
                        drawOval(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    primaryColor.copy(alpha = 0.80f),
                                    secondaryColor.copy(alpha = 0.38f),
                                    Color.Transparent
                                ),
                                center = Offset(cx, cy)
                            ),
                            topLeft = Offset(cx - rx, cy - ry),
                            size = Size(rx * 2f, ry * 2f),
                            style = Stroke(width = if (idx % 2 == 0) 2.2.dp.toPx() else 1.4.dp.toPx())
                        )
                    }
                }
            }

            OrbitalWaveStyle.SONIC_RIPPLE -> {
                val minWaveR = outerR * 0.56f
                val maxWaveR = outerR * 1.02f
                val phaseOffset = if (isOrbitalActive) pulsePhase else 0.35f
                for (ringIdx in 0 until 4) {
                    val t = (phaseOffset + ringIdx * 0.25f) % 1f
                    val radius = minWaveR + (maxWaveR - minWaveR) * t
                    val ringAlpha = ((1f - t) * 0.85f).coerceIn(0.08f, 0.85f)
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                primaryColor.copy(alpha = ringAlpha),
                                secondaryColor.copy(alpha = ringAlpha * 0.72f),
                                primaryColor.copy(alpha = ringAlpha)
                            ),
                            center = Offset(cx, cy)
                        ),
                        radius = radius,
                        center = Offset(cx, cy),
                        style = Stroke(width = (3.0f - t * 1.7f).coerceAtLeast(1.0f).dp.toPx())
                    )
                }
                val accentAngle = -90f + activeSpin
                drawArc(
                    color = primaryColor.copy(alpha = 0.90f),
                    startAngle = accentAngle,
                    sweepAngle = 52f,
                    useCenter = false,
                    topLeft = Offset(cx - outerR * 0.86f, cy - outerR * 0.86f),
                    size = Size(outerR * 1.72f, outerR * 1.72f),
                    style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            OrbitalWaveStyle.RADIAL_EQ_HALO -> {
                val barCount = 28
                val baseInner = outerR * 0.62f
                val phaseRad = Math.toRadians(activeSpin.toDouble()).toFloat()
                for (i in 0 until barCount) {
                    val theta = (i.toFloat() / barCount) * (2f * Math.PI.toFloat())
                    val modWave = if (isOrbitalActive) {
                        0.45f + 0.55f * kotlin.math.abs(sin(theta * 3f + phaseRad * 2f) * cos(theta * 2f - phaseRad))
                    } else {
                        0.32f + 0.24f * kotlin.math.abs(sin(theta * 3f))
                    }
                    val barLen = outerR * (0.12f + 0.26f * modWave)
                    val x0 = cx + baseInner * cos(theta)
                    val y0 = cy + baseInner * sin(theta)
                    val x1 = cx + (baseInner + barLen) * cos(theta)
                    val y1 = cy + (baseInner + barLen) * sin(theta)
                    val barColor = if (i % 2 == 0) primaryColor else secondaryColor
                    drawLine(
                        color = barColor.copy(alpha = 0.45f + 0.48f * modWave),
                        start = Offset(x0, y0),
                        end = Offset(x1, y1),
                        strokeWidth = 2.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            OrbitalWaveStyle.DOUBLE_HELIX -> {
                val steps = 72
                val baseR = outerR * 0.78f
                val amp = outerR * 0.14f
                val p1 = Math.toRadians(activeSpin.toDouble()).toFloat()
                val p2 = Math.toRadians(activeCounter.toDouble()).toFloat()

                val wave1 = Path()
                val wave2 = Path()
                for (i in 0..steps) {
                    val t = i.toFloat() / steps
                    val theta = t * 2f * Math.PI.toFloat()
                    val r1 = baseR + amp * sin(theta * 5f + p1 * 2f)
                    val r2 = baseR - amp * sin(theta * 5f - p2 * 2f)
                    val x1 = cx + r1 * cos(theta)
                    val y1 = cy + r1 * sin(theta)
                    val x2 = cx + r2 * cos(theta)
                    val y2 = cy + r2 * sin(theta)
                    if (i == 0) {
                        wave1.moveTo(x1, y1)
                        wave2.moveTo(x2, y2)
                    } else {
                        wave1.lineTo(x1, y1)
                        wave2.lineTo(x2, y2)
                    }
                }
                wave1.close()
                wave2.close()
                drawPath(
                    path = wave1,
                    color = primaryColor.copy(alpha = 0.85f),
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                )
                drawPath(
                    path = wave2,
                    color = secondaryColor.copy(alpha = 0.72f),
                    style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            OrbitalWaveStyle.SOLAR_CORONA -> {
                val breath = if (isOrbitalActive) 0.5f + 0.5f * sin(pulsePhase * 2f * Math.PI.toFloat()) else 0.4f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = 0.34f + 0.18f * breath),
                            secondaryColor.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = outerR * 1.06f
                    ),
                    radius = outerR * 1.06f,
                    center = Offset(cx, cy)
                )
                val coronaPath = Path()
                val steps = 80
                val rotRad = Math.toRadians(activeSpin.toDouble()).toFloat()
                val baseR = outerR * 0.79f
                val amp = outerR * (0.11f + 0.06f * breath)
                for (i in 0..steps) {
                    val theta = (i.toFloat() / steps) * 2f * Math.PI.toFloat()
                    val r = baseR + amp * cos(theta * 8f - rotRad * 2f)
                    val x = cx + r * cos(theta)
                    val y = cy + r * sin(theta)
                    if (i == 0) coronaPath.moveTo(x, y) else coronaPath.lineTo(x, y)
                }
                coronaPath.close()
                drawPath(
                    path = coronaPath,
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = 0.92f),
                            secondaryColor.copy(alpha = 0.70f),
                            primaryColor.copy(alpha = 0.92f)
                        ),
                        center = Offset(cx, cy)
                    ),
                    style = Stroke(width = 2.6.dp.toPx())
                )
                drawArc(
                    color = primaryColor,
                    startAngle = -108f + activeCounter * 0.25f,
                    sweepAngle = 42f,
                    useCenter = false,
                    topLeft = Offset(cx - outerR * 0.92f, cy - outerR * 0.92f),
                    size = Size(outerR * 1.84f, outerR * 1.84f),
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
    }
}

@Composable
private fun GreenHiveOrbitalPlayButton(
    isPlaying: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val waveSettings = LocalOrbitalWaveSettings.current
    val resolvedWaveAccent = if (waveSettings.enabled) {
        Color(waveSettings.color.primaryHex)
    } else {
        GreenHiveColors.AcidLime
    }

    Box(
        modifier = Modifier.size(134.dp),
        contentAlignment = Alignment.Center
    ) {
        GreenHiveOrbitalPlayWaveCanvas(
            settings = waveSettings,
            isPlaying = isPlaying,
            modifier = Modifier.fillMaxSize()
        )

        // Pure White / Crisp Lime Center Play/Pause Disc
        val btnStyle = LocalAppButtonStyleSettings.current
        val hiveSurface = GreenHiveColors.CardOliveTop
        val centerShape = if (btnStyle.isEnabled) btnStyle.resolveOrbShape() else CircleShape
        val centerGlow = if (btnStyle.isEnabled) btnStyle.resolveGlowColor(resolvedWaveAccent) else resolvedWaveAccent
        val centerBgBrush = if (btnStyle.isEnabled) {
            btnStyle.resolveBackgroundBrush(
                primaryFallback = GreenHiveColors.AcidLime,
                secondaryFallback = GreenHiveColors.OliveGold,
                surfaceColor = hiveSurface
            )
        } else {
            Brush.linearGradient(listOf(Color.White, Color.White))
        }
        val centerBorder = if (btnStyle.isEnabled) {
            btnStyle.resolveBorderStroke(
                primaryFallback = GreenHiveColors.AcidLime,
                surfaceColor = hiveSurface
            )
        } else null
        val centerDiscIconTint = if (btnStyle.isEnabled) {
            btnStyle.resolveContentColor(
                primaryFallback = GreenHiveColors.AcidLime,
                textFallback = GreenHiveColors.DarkOliveInk,
                surfaceColor = hiveSurface
            )
        } else {
            GreenHiveColors.DarkOliveInk
        }
        Box(
            modifier = Modifier
                .size(68.dp)
                .springBounce(
                    enabled = enabled,
                    isCircle = centerShape == CircleShape,
                    shape = centerShape,
                    shadowColor = centerGlow,
                    pressedScale = 0.86f,
                    restingGlowAlpha = if (isPlaying) 0.28f else 0.16f,
                    pressedGlowAlpha = 0.68f,
                    glowSpreadDp = 12.dp
                )
                .shadow(14.dp, centerShape, ambientColor = centerGlow, spotColor = centerGlow)
                .clip(centerShape)
                .background(centerBgBrush)
                .then(if (centerBorder != null) Modifier.border(centerBorder, centerShape) else Modifier)
                .clickable(enabled = enabled, onClick = onClick)
                .testTag("play_pause_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = centerDiscIconTint,
                modifier = Modifier.size(34.dp)
            )
        }
    }
}

@Composable
private fun rememberCurvedAutoScrollOffset(
    text: String,
    maxScrollOffset: Float,
    scrollSpeedPxPerSec: Float = 38f,
    pauseMs: Long = 3000L
): Float {
    val offsetAnim = remember(text) { Animatable(0f) }
    LaunchedEffect(text, maxScrollOffset) {
        offsetAnim.snapTo(0f)
        if (maxScrollOffset <= 1f) return@LaunchedEffect
        while (isActive) {
            delay(pauseMs)
            if (!isActive) break
            val durationMs = ((maxScrollOffset / scrollSpeedPxPerSec) * 1000f).toInt().coerceAtLeast(1000)
            offsetAnim.animateTo(
                targetValue = maxScrollOffset,
                animationSpec = tween(durationMillis = durationMs, easing = LinearEasing)
            )
            if (!isActive) break
            delay(pauseMs)
            if (!isActive) break
            offsetAnim.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 500, easing = LinearEasing)
            )
        }
    }
    return offsetAnim.value
}

private fun formatHiveMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%d:%02d".format(mins, secs)
}

private fun buildExtendedCurvedArcPath(
    centerX: Float,
    centerY: Float,
    radiusPx: Float,
    halfRad: Float,
    halfDeg: Float,
    runwayPx: Float
): AndroidPath {
    val leftAngle = -halfRad
    val rightAngle = halfRad
    val x0 = centerX + radiusPx * sin(leftAngle)
    val y0 = centerY - radiusPx * cos(leftAngle)
    val x1 = centerX + radiusPx * sin(rightAngle)
    val y1 = centerY - radiusPx * cos(rightAngle)

    val xStart = x0 - runwayPx * cos(leftAngle)
    val yStart = y0 - runwayPx * sin(leftAngle)
    val xEnd = x1 + runwayPx * cos(rightAngle)
    val yEnd = y1 + runwayPx * sin(rightAngle)

    return AndroidPath().apply {
        moveTo(xStart, yStart)
        lineTo(x0, y0)
        arcTo(
            RectF(
                centerX - radiusPx,
                centerY - radiusPx,
                centerX + radiusPx,
                centerY + radiusPx
            ),
            -90f - halfDeg,
            halfDeg * 2f,
            false
        )
        lineTo(xEnd, yEnd)
    }
}

private object GreenHiveLetterboxCropTransformation : Transformation {
    override val cacheKey: String = "green_hive_letterbox_crop_v1"

    override suspend fun transform(input: Bitmap, size: CoilSize): Bitmap {
        val w = input.width
        val h = input.height
        if (w < 32 || h < 32) return input

        val readable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && input.config == Bitmap.Config.HARDWARE) {
            input.copy(Bitmap.Config.ARGB_8888, false) ?: return input
        } else {
            input
        }

        val sampleCols = 16
        val xs = IntArray(sampleCols) { idx ->
            ((w * (idx + 1)) / (sampleCols + 1)).coerceIn(0, w - 1)
        }

        fun isUniformDarkBarRow(y: Int): Boolean {
            var maxLum = 0
            var minLum = 255
            for (x in xs) {
                val px = readable.getPixel(x, y)
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF
                val maxCh = maxOf(r, maxOf(g, b))
                if (maxCh > 26) return false
                if (maxCh > maxLum) maxLum = maxCh
                if (maxCh < minLum) minLum = maxCh
            }
            return (maxLum - minLum) <= 18
        }

        fun isUniformDarkBarCol(x: Int, yStart: Int, yEnd: Int): Boolean {
            val span = (yEnd - yStart).coerceAtLeast(1)
            var maxLum = 0
            var minLum = 255
            for (i in 1..12) {
                val y = (yStart + (span * i) / 13).coerceIn(yStart, yEnd - 1)
                val px = readable.getPixel(x, y)
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF
                val maxCh = maxOf(r, maxOf(g, b))
                if (maxCh > 26) return false
                if (maxCh > maxLum) maxLum = maxCh
                if (maxCh < minLum) minLum = maxCh
            }
            return (maxLum - minLum) <= 18
        }

        val maxTopScan = (h * 0.34f).toInt()
        var top = 0
        while (top < maxTopScan && isUniformDarkBarRow(top)) {
            top++
        }

        val minBottomScan = (h * 0.66f).toInt()
        var bottom = h
        while (bottom > minBottomScan && bottom - top > (h * 0.38f).toInt() && isUniformDarkBarRow(bottom - 1)) {
            bottom--
        }

        val minRemainingH = (h * 0.36f).toInt().coerceAtLeast(16)
        val cleanTop = if (top > 4) (top + 2).coerceAtMost(bottom - minRemainingH) else 0
        val cleanBottom = if (bottom < h - 4) (bottom - 2).coerceAtLeast(cleanTop + minRemainingH) else h

        val maxSideScan = (w * 0.25f).toInt()
        var left = 0
        while (left < maxSideScan && isUniformDarkBarCol(left, cleanTop, cleanBottom)) {
            left++
        }
        var right = w
        while (right > w - maxSideScan && right - left > (w * 0.44f).toInt() && isUniformDarkBarCol(right - 1, cleanTop, cleanBottom)) {
            right--
        }
        val minRemainingW = (w * 0.42f).toInt().coerceAtLeast(16)
        val cleanLeft = if (left > 4) (left + 2).coerceAtMost(right - minRemainingW) else 0
        val cleanRight = if (right < w - 4) (right - 2).coerceAtLeast(cleanLeft + minRemainingW) else w

        val croppedW = (cleanRight - cleanLeft).coerceAtLeast(1)
        val croppedH = (cleanBottom - cleanTop).coerceAtLeast(1)
        if (cleanLeft == 0 && cleanTop == 0 && croppedW == w && croppedH == h) {
            if (readable !== input) readable.recycle()
            return input
        }
        val result = Bitmap.createBitmap(readable, cleanLeft, cleanTop, croppedW, croppedH)
        if (readable !== input && result !== readable) readable.recycle()
        return result
    }
}
