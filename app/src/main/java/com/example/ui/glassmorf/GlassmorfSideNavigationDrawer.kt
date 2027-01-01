package com.example.ui.glassmorf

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
import androidx.compose.material.icons.filled.Cloud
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

private data class GlassmorfDrawerMenuItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val category: LibraryCategory,
    val testTag: String
)

@Composable
fun GlassmorfSideNavigationDrawerContent(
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
        GlassmorfDrawerMenuItem("Favorites", "Liked & favorite tracks", Icons.Default.Favorite, LibraryCategory.FAVORITES, "drawer_item_favorites"),
        GlassmorfDrawerMenuItem("Artists", "Grouped by performers", Icons.Default.Person, LibraryCategory.ARTISTS, "drawer_item_artists"),
        GlassmorfDrawerMenuItem("Albums", "Releases & compilations", Icons.Default.Album, LibraryCategory.ALBUMS, "drawer_item_albums"),
        GlassmorfDrawerMenuItem("Songs", "All audio files", Icons.Default.MusicNote, LibraryCategory.SONGS, "drawer_item_songs"),
        GlassmorfDrawerMenuItem("Most Played", "Top played tracks", Icons.Default.LocalFireDepartment, LibraryCategory.MOST_PLAYED, "drawer_item_most_played"),
        GlassmorfDrawerMenuItem("Folder", "Browse directories", Icons.Default.Folder, LibraryCategory.FOLDERS, "drawer_item_folders"),
        GlassmorfDrawerMenuItem("Playlists", "Favorites & playlists", Icons.AutoMirrored.Filled.QueueMusic, LibraryCategory.PLAYLISTS, "drawer_item_playlists"),
        GlassmorfDrawerMenuItem("Genre", "Musical genres", Icons.Default.Category, LibraryCategory.GENRE, "drawer_item_genre"),
        GlassmorfDrawerMenuItem("Album Artists", "Primary album artists", Icons.Default.People, LibraryCategory.ALBUM_ARTISTS, "drawer_item_album_artists"),
        GlassmorfDrawerMenuItem("Compilations", "Various artists releases", Icons.Default.LibraryMusic, LibraryCategory.COMPILATIONS, "drawer_item_compilations"),
        GlassmorfDrawerMenuItem("Composers", "Track composers", Icons.Default.AutoStories, LibraryCategory.COMPOSERS, "drawer_item_composers")
    )

    GlassmorfBackdrop(
        showFloatingDroplets = false,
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
            GlassmorfControlBox(isHighlighted = true, bubbleSeed = 13) {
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
                                color = GlassmorfColors.InkPrimary
                            )
                            Text(
                                text = "Slate UI • $totalSongsCount tracks",
                                fontSize = 11.5.sp,
                                color = GlassmorfColors.LavenderMist,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    IconButton(
                        onClick = onCloseDrawer,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(GlassmorfColors.OrbActiveBrush)
                            .border(1.dp, GlassmorfColors.CrystalCyan.copy(alpha = 0.55f), CircleShape)
                            .testTag("drawer_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Menu",
                            tint = GlassmorfColors.CrystalCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = GlassmorfColors.SubtleGlassOutline)

            GlassmorfControlBox(bubbleSeed = 29) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        GlassmorfSquareIconBadge(
                            icon = Icons.Default.Shuffle,
                            contentDescription = "Smart Shuffle",
                            size = 42.dp,
                            isHighlighted = smartShuffleEnabled
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Smart Shuffle",
                                color = GlassmorfColors.InkPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = if (smartShuffleEnabled) "Balanced track rotation" else "Classic random order",
                                color = GlassmorfColors.InkSecondary,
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

            GlassmorfControlBox(bubbleSeed = 43) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        GlassmorfSquareIconBadge(
                            icon = Icons.Default.TouchApp,
                            contentDescription = "Touch Effects",
                            size = 42.dp,
                            isHighlighted = springBounceEnabled
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Touch Effects",
                                color = GlassmorfColors.InkPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = if (springBounceEnabled) clickAnimationStyleName else "Disabled",
                                color = GlassmorfColors.InkSecondary,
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

            items.forEach { item ->
                GlassmorfHierarchyCard(
                    title = item.title,
                    subtitle = item.subtitle,
                    icon = item.icon,
                    isSelected = activeCategory == item.category,
                    badgeSize = 42.dp,
                    showCheckWhenSelected = true,
                    onClick = { onSelectCategory(item.category) },
                    testTag = item.testTag
                )
            }

            GlassmorfHierarchyCard(
                title = "Settings",
                subtitle = "Audio FX, themes & floating player",
                icon = Icons.Default.Settings,
                isSelected = false,
                badgeSize = 42.dp,
                onClick = onNavigateSettings,
                testTag = "drawer_item_settings"
            )

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
