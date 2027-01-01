package com.example.ui.dualplayer

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.audio.DualDelayTarget
import com.example.audio.DualPlayerDeckController
import com.example.model.Song
import com.example.ui.components.IconButton
import com.example.ui.components.Text
import com.example.ui.components.ThemedMusicNoteIcon

private val DELAY_PRESETS_MS = listOf(0L, 25L, 50L, 100L, 200L, 350L, 500L, 750L, 1000L, 2000L, 3000L)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DualPlayerDelayDialog(
    initialTarget: DualDelayTarget,
    deckADelayMs: Long,
    deckBDelayMs: Long,
    syncSameSong: Boolean,
    onSetDeckADelayMs: (Long) -> Unit,
    onSetDeckBDelayMs: (Long) -> Unit,
    onSetBothDecksDelayMs: (Long) -> Unit,
    onTestDelayedPlay: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTarget by remember(initialTarget) { mutableStateOf(initialTarget) }

    val activeValueMs = when (selectedTarget) {
        DualDelayTarget.DECK_A -> deckADelayMs
        DualDelayTarget.DECK_B -> deckBDelayMs
        DualDelayTarget.BOTH -> if (deckADelayMs == deckBDelayMs) deckADelayMs else deckBDelayMs
    }

    var textValue by remember { mutableStateOf(activeValueMs.toString()) }

    LaunchedEffect(selectedTarget, activeValueMs) {
        if (textValue != activeValueMs.toString()) {
            textValue = activeValueMs.toString()
        }
    }

    val accent = when (selectedTarget) {
        DualDelayTarget.DECK_A -> DualPlayerColors.DeckAGreen
        DualDelayTarget.DECK_B -> DualPlayerColors.DeckBAmber
        DualDelayTarget.BOTH -> DualPlayerColors.DeckAGreenBright
    }

    fun applyDelay(ms: Long) {
        val clamped = ms.coerceIn(DualPlayerDeckController.MIN_DELAY_MS, DualPlayerDeckController.MAX_DELAY_MS)
        textValue = clamped.toString()
        when (selectedTarget) {
            DualDelayTarget.DECK_A -> onSetDeckADelayMs(clamped)
            DualDelayTarget.DECK_B -> onSetDeckBDelayMs(clamped)
            DualDelayTarget.BOTH -> onSetBothDecksDelayMs(clamped)
        }
    }

    val offsetSummary = when {
        deckADelayMs == 0L && deckBDelayMs == 0L -> "No delay active — both decks start together."
        deckADelayMs == deckBDelayMs -> "Both decks wait ${deckADelayMs}ms before playing."
        deckBDelayMs > deckADelayMs -> "Deck B plays ${deckBDelayMs - deckADelayMs}ms after Deck A."
        else -> "Deck A plays ${deckADelayMs - deckBDelayMs}ms after Deck B."
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .testTag("dual_delay_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = Color.Transparent,
            border = BorderStroke(1.3.dp, accent.copy(alpha = 0.65f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF152432), Color(0xFF0C151E))
                        )
                    )
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(accent.copy(alpha = 0.16f))
                                .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(11.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Timer,
                                contentDescription = "Delay Settings",
                                tint = accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Playback Delay (ms)",
                                color = DualPlayerColors.InkPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (syncSameSong) "Synced offset & start delay" else "Independent start delay",
                                color = DualPlayerColors.InkSecondary,
                                fontSize = 11.5.sp
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("dual_delay_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = DualPlayerColors.InkSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Target Selector: Deck A | Deck B | Both
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DelayTargetChip(
                        label = "DECK A",
                        sub = "${deckADelayMs}ms",
                        selected = selectedTarget == DualDelayTarget.DECK_A,
                        accent = DualPlayerColors.DeckAGreen,
                        onClick = { selectedTarget = DualDelayTarget.DECK_A },
                        testTag = "dual_delay_target_a",
                        modifier = Modifier.weight(1f)
                    )
                    DelayTargetChip(
                        label = "DECK B",
                        sub = "${deckBDelayMs}ms",
                        selected = selectedTarget == DualDelayTarget.DECK_B,
                        accent = DualPlayerColors.DeckBAmber,
                        onClick = { selectedTarget = DualDelayTarget.DECK_B },
                        testTag = "dual_delay_target_b",
                        modifier = Modifier.weight(1f)
                    )
                    DelayTargetChip(
                        label = "BOTH",
                        sub = "A + B",
                        selected = selectedTarget == DualDelayTarget.BOTH,
                        accent = Color(0xFF38BDF8),
                        onClick = { selectedTarget = DualDelayTarget.BOTH },
                        testTag = "dual_delay_target_both",
                        modifier = Modifier.weight(1f)
                    )
                }

                // Big readout + Direct ms numeric input
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF0A121A),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.40f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "$activeValueMs",
                                color = accent,
                                fontSize = 34.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "ms",
                                color = accent.copy(alpha = 0.85f),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 5.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "(${String.format(java.util.Locale.US, "%.2f", activeValueMs / 1000f)}s)",
                                color = DualPlayerColors.InkMuted,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = offsetSummary,
                            color = DualPlayerColors.InkSecondary,
                            fontSize = 11.5.sp
                        )
                    }
                }

                // Direct exact ms input field
                OutlinedTextField(
                    value = textValue,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(5)
                        textValue = digits
                        val parsed = digits.toLongOrNull()
                        if (parsed != null) {
                            val clamped = parsed.coerceIn(0L, DualPlayerDeckController.MAX_DELAY_MS)
                            when (selectedTarget) {
                                DualDelayTarget.DECK_A -> onSetDeckADelayMs(clamped)
                                DualDelayTarget.DECK_B -> onSetDeckBDelayMs(clamped)
                                DualDelayTarget.BOTH -> onSetBothDecksDelayMs(clamped)
                            }
                        }
                    },
                    label = { Text("Exact Delay (0 - 10000 ms)", fontSize = 12.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    suffix = { Text("ms", color = accent, fontWeight = FontWeight.Bold) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = DualPlayerColors.SubtleOutline,
                        focusedLabelColor = accent,
                        unfocusedLabelColor = DualPlayerColors.InkSecondary,
                        focusedTextColor = DualPlayerColors.InkPrimary,
                        unfocusedTextColor = DualPlayerColors.InkPrimary,
                        cursorColor = accent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dual_delay_ms_input")
                )

                // Fine & coarse ms stepper buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(-100L, -10L, -1L, 1L, 10L, 100L).forEach { delta ->
                        val label = if (delta > 0) "+${delta}" else "$delta"
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = DualPlayerColors.CardNavyTop,
                            border = BorderStroke(1.dp, if (delta > 0) accent.copy(alpha = 0.40f) else DualPlayerColors.SubtleOutline),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { applyDelay(activeValueMs + delta) }
                                .testTag("dual_delay_step_$label")
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (delta > 0) accent else DualPlayerColors.InkPrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Quick ms preset chips
                Text(
                    text = "QUICK MS PRESETS",
                    color = DualPlayerColors.InkMuted,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DELAY_PRESETS_MS.forEach { preset ->
                        val isSelected = activeValueMs == preset
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isSelected) accent.copy(alpha = 0.22f) else DualPlayerColors.CardNavyBottom,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) accent else DualPlayerColors.SubtleOutline
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .clickable { applyDelay(preset) }
                                .testTag("dual_delay_preset_${preset}ms")
                        ) {
                            Text(
                                text = "${preset}ms",
                                color = if (isSelected) accent else DualPlayerColors.InkSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = DualPlayerColors.DividerLine)

                // Footer action buttons: Reset | Test Delay | Done
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { applyDelay(0L) },
                        border = BorderStroke(1.dp, DualPlayerColors.SubtleOutline),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dual_delay_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Reset Delay",
                            tint = DualPlayerColors.InkSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("0ms", color = DualPlayerColors.InkPrimary, fontSize = 12.sp)
                    }

                    Button(
                        onClick = {
                            onTestDelayedPlay()
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent.copy(alpha = 0.22f),
                            contentColor = accent
                        ),
                        border = BorderStroke(1.dp, accent),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("dual_delay_test_play_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Test Play", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    }

                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = Color(0xFF0A140A)
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dual_delay_done_button")
                    ) {
                        Text("Done", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun DelayTargetChip(
    label: String,
    sub: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accent.copy(alpha = 0.20f) else DualPlayerColors.CardNavyBottom,
        border = BorderStroke(if (selected) 1.4.dp else 1.dp, if (selected) accent else DualPlayerColors.SubtleOutline)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                color = if (selected) accent else DualPlayerColors.InkPrimary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = sub,
                color = if (selected) accent.copy(alpha = 0.85f) else DualPlayerColors.InkMuted,
                fontSize = 10.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
fun DualPlayerSongPickerDialog(
    deckLabel: String,
    accent: Color,
    songs: List<Song>,
    currentSongId: Long?,
    onSelectSong: (Song) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(songs, query) {
        if (query.isBlank()) songs
        else songs.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.artist.contains(query, ignoreCase = true) ||
                it.album.contains(query, ignoreCase = true)
        }
    }
    val context = LocalContext.current
    val imageLoader = rememberAppImageLoader(context)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 28.dp)
                .testTag("dual_song_picker_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = Color.Transparent,
            border = BorderStroke(1.2.dp, accent.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFF152432), Color(0xFF0C151E)))
                    )
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Select Track for $deckLabel",
                            color = DualPlayerColors.InkPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = DualPlayerColors.InkSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search songs...", color = DualPlayerColors.InkMuted) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = accent
                        )
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = DualPlayerColors.SubtleOutline,
                        focusedTextColor = DualPlayerColors.InkPrimary,
                        unfocusedTextColor = DualPlayerColors.InkPrimary,
                        cursorColor = accent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dual_song_picker_search")
                )

                Spacer(modifier = Modifier.height(10.dp))

                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No matching tracks found",
                            color = DualPlayerColors.InkMuted,
                            fontSize = 13.sp
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filtered, key = { it.id }) { song ->
                            val isSelected = song.id == currentSongId
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) accent.copy(alpha = 0.16f) else DualPlayerColors.CardNavyBottom,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) accent else DualPlayerColors.SubtleOutline
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        onSelectSong(song)
                                        onDismiss()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(Color(0xFF0A121A)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (song.albumArtUri != null) {
                                            AsyncImage(
                                                model = ImageRequest.Builder(context)
                                                    .data(song.albumArtUri)
                                                    .size(96, 96)
                                                    .crossfade(false)
                                                    .build(),
                                                imageLoader = imageLoader,
                                                contentDescription = song.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.size(44.dp)
                                            )
                                        } else {
                                            ThemedMusicNoteIcon(
                                                size = 20.dp,
                                                tint = accent,
                                                contentDescription = null
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = song.title,
                                            color = DualPlayerColors.InkPrimary,
                                            fontSize = 13.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = song.artist,
                                            color = DualPlayerColors.InkSecondary,
                                            fontSize = 11.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = formatDualMs(song.durationMs),
                                        color = if (isSelected) accent else DualPlayerColors.InkMuted,
                                        fontSize = 11.5.sp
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

internal fun formatDualMs(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(java.util.Locale.US, "%02d:%02d", minutes, seconds)
}
