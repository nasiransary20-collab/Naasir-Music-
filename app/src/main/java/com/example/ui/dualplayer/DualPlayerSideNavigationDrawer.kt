package com.example.ui.dualplayer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.LibraryCategory
import com.example.ui.components.AppThemedSwitch
import com.example.ui.components.IconButton
import com.example.ui.components.NaasirMusicLogo
import com.example.ui.components.Text

private data class DualDrawerMenuItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val category: LibraryCategory,
    val testTag: String
)

@Composable
fun DualPlayerSideNavigationDrawerContent(
    totalSongsCount: Int,
    activeCategory: LibraryCategory,
    onSelectCategory: (LibraryCategory) -> Unit,
    onNavigateSettings: () -> Unit,
    onCloseDrawer: () -> Unit,
    smartShuffleEnabled: Boolean = true,
    onToggleSmartShuffle: (Boolean) -> Unit = {},
    springBounceEnabled: Boolean = true,
    onToggleSpringBounce: (Boolean) -> Unit = {},
    clickAnimationStyleName: String = "Spring Bounce Effects",
    modifier: Modifier = Modifier
) {
    val items = listOf(
        DualDrawerMenuItem("Favorites", "Liked & favorite tracks", Icons.Default.Favorite, LibraryCategory.FAVORITES, "drawer_item_favorites"),
        DualDrawerMenuItem("Artists", "Grouped by performers", Icons.Default.Person, LibraryCategory.ARTISTS, "drawer_item_artists"),
        DualDrawerMenuItem("Albums", "Releases & compilations", Icons.Default.Album, LibraryCategory.ALBUMS, "drawer_item_albums"),
        DualDrawerMenuItem("Songs", "All audio files", Icons.Default.MusicNote, LibraryCategory.SONGS, "drawer_item_songs"),
        DualDrawerMenuItem("Most Played", "Top played tracks", Icons.Default.LocalFireDepartment, LibraryCategory.MOST_PLAYED, "drawer_item_most_played"),
        DualDrawerMenuItem("Folder", "Browse directories", Icons.Default.Folder, LibraryCategory.FOLDERS, "drawer_item_folders"),
        DualDrawerMenuItem("Playlists", "Favorites & playlists", Icons.AutoMirrored.Filled.QueueMusic, LibraryCategory.PLAYLISTS, "drawer_item_playlists"),
        DualDrawerMenuItem("Genre", "Musical genres", Icons.Default.Category, LibraryCategory.GENRE, "drawer_item_genre"),
        DualDrawerMenuItem("Album Artists", "Primary album artists", Icons.Default.People, LibraryCategory.ALBUM_ARTISTS, "drawer_item_album_artists"),
        DualDrawerMenuItem("Compilations", "Various artists releases", Icons.Default.LibraryMusic, LibraryCategory.COMPILATIONS, "drawer_item_compilations"),
        DualDrawerMenuItem("Composers", "Track composers", Icons.Default.AutoStories, LibraryCategory.COMPOSERS, "drawer_item_composers")
    )

    DualPlayerBackdrop(
        modifier = modifier
            .fillMaxHeight()
            .fillMaxWidth()
            .testTag("side_navigation_drawer")
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DualPlayerControlBox(
                isHighlighted = true,
                accentColor = DualPlayerColors.DeckAGreen
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        NaasirMusicLogo(
                            size = 38.dp,
                            animatedWavePulse = true,
                            glowIntensity = 0.6f
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Naasir Music",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = DualPlayerColors.InkPrimary
                            )
                            Text(
                                text = "Dual player UI • $totalSongsCount tracks",
                                fontSize = 11.5.sp,
                                color = DualPlayerColors.DeckAGreenBright,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    IconButton(
                        onClick = onCloseDrawer,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(DualPlayerColors.CardNavyTop)
                            .border(1.dp, DualPlayerColors.DeckAGreen.copy(alpha = 0.45f), CircleShape)
                            .testTag("drawer_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Menu",
                            tint = DualPlayerColors.DeckAGreenBright,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = DualPlayerColors.DividerLine)

            DualPlayerControlBox(accentColor = DualPlayerColors.DeckAGreen) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Default.Shuffle,
                            contentDescription = "Smart Shuffle",
                            tint = if (smartShuffleEnabled) DualPlayerColors.DeckAGreen else DualPlayerColors.InkSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Smart Shuffle",
                                color = DualPlayerColors.InkPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = if (smartShuffleEnabled) "Balanced track rotation" else "Classic random order",
                                color = DualPlayerColors.InkSecondary,
                                fontSize = 11.5.sp
                            )
                        }
                    }
                    AppThemedSwitch(
                        checked = smartShuffleEnabled,
                        onCheckedChange = onToggleSmartShuffle,
                        modifier = Modifier
                            .semantics { contentDescription = "Toggle Smart Shuffle" }
                            .testTag("drawer_smart_shuffle_switch")
                    )
                }
            }

            DualPlayerControlBox(accentColor = DualPlayerColors.DeckBAmber) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Default.TouchApp,
                            contentDescription = "Touch Effects",
                            tint = if (springBounceEnabled) DualPlayerColors.DeckBAmber else DualPlayerColors.InkSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Touch Effects",
                                color = DualPlayerColors.InkPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = if (springBounceEnabled) clickAnimationStyleName else "Disabled",
                                color = DualPlayerColors.InkSecondary,
                                fontSize = 11.5.sp
                            )
                        }
                    }
                    AppThemedSwitch(
                        checked = springBounceEnabled,
                        onCheckedChange = onToggleSpringBounce,
                        modifier = Modifier
                            .semantics { contentDescription = "Toggle Touch Effects" }
                            .testTag("drawer_spring_bounce_switch")
                    )
                }
            }

            items.forEachIndexed { idx, item ->
                DualPlayerHierarchyCard(
                    title = item.title,
                    subtitle = item.subtitle,
                    icon = item.icon,
                    isSelected = activeCategory == item.category,
                    accentColor = if (idx % 2 == 0) DualPlayerColors.DeckAGreen else DualPlayerColors.DeckBAmber,
                    onClick = { onSelectCategory(item.category) },
                    testTag = item.testTag
                )
            }

            HorizontalDivider(color = DualPlayerColors.DividerLine)

            DualPlayerHierarchyCard(
                title = "Settings / Preferences",
                subtitle = "UI designs, 360° audio & themes",
                icon = Icons.Default.Settings,
                isSelected = false,
                accentColor = DualPlayerColors.DeckBAmber,
                onClick = onNavigateSettings,
                testTag = "drawer_item_settings"
            )
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
