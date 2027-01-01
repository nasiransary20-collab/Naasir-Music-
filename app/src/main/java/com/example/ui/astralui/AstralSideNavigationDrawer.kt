package com.example.ui.astralui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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

private data class AstralDrawerMenuItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val category: LibraryCategory,
    val testTag: String
)

@Composable
fun AstralSideNavigationDrawerContent(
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
        AstralDrawerMenuItem("Favorites", "Liked & favorite tracks", Icons.Default.Favorite, LibraryCategory.FAVORITES, "drawer_item_favorites"),
        AstralDrawerMenuItem("Artists", "Grouped by performers", Icons.Default.Person, LibraryCategory.ARTISTS, "drawer_item_artists"),
        AstralDrawerMenuItem("Albums", "Releases & compilations", Icons.Default.Album, LibraryCategory.ALBUMS, "drawer_item_albums"),
        AstralDrawerMenuItem("Songs", "All audio files", Icons.Default.MusicNote, LibraryCategory.SONGS, "drawer_item_songs"),
        AstralDrawerMenuItem("Most Played", "Top played tracks", Icons.Default.LocalFireDepartment, LibraryCategory.MOST_PLAYED, "drawer_item_most_played"),
        AstralDrawerMenuItem("Folder", "Browse directories", Icons.Default.Folder, LibraryCategory.FOLDERS, "drawer_item_folders"),
        AstralDrawerMenuItem("Playlists", "Favorites & playlists", Icons.AutoMirrored.Filled.QueueMusic, LibraryCategory.PLAYLISTS, "drawer_item_playlists"),
        AstralDrawerMenuItem("Genre", "Musical genres", Icons.Default.Category, LibraryCategory.GENRE, "drawer_item_genre"),
        AstralDrawerMenuItem("Album Artists", "Primary album artists", Icons.Default.People, LibraryCategory.ALBUM_ARTISTS, "drawer_item_album_artists"),
        AstralDrawerMenuItem("Compilations", "Various artists releases", Icons.Default.LibraryMusic, LibraryCategory.COMPILATIONS, "drawer_item_compilations"),
        AstralDrawerMenuItem("Composers", "Track composers", Icons.Default.AutoStories, LibraryCategory.COMPOSERS, "drawer_item_composers")
    )

    AstralBackdrop(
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
            AstralControlBox(isHighlighted = true) {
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
                                color = AstralColors.InkPrimary
                            )
                            Text(
                                text = "Astral UI • $totalSongsCount tracks",
                                fontSize = 11.5.sp,
                                color = AstralColors.NeonPink,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    IconButton(
                        onClick = onCloseDrawer,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(AstralColors.CharcoalElevated)
                            .border(1.dp, AstralColors.NeonPink.copy(alpha = 0.4f), CircleShape)
                            .testTag("drawer_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Menu",
                            tint = AstralColors.NeonPink,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = AstralColors.SubtleOutline)

            AstralControlBox {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        AstralSquareIconBadge(
                            icon = Icons.Default.Shuffle,
                            contentDescription = "Smart Shuffle",
                            size = 42.dp,
                            isHighlighted = smartShuffleEnabled
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Smart Shuffle",
                                color = AstralColors.InkPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = if (smartShuffleEnabled) "Balanced track rotation" else "Classic random order",
                                color = AstralColors.InkSecondary,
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

            AstralControlBox {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        AstralSquareIconBadge(
                            icon = Icons.Default.TouchApp,
                            contentDescription = "Touch Effects",
                            size = 42.dp,
                            isHighlighted = springBounceEnabled
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Touch Effects",
                                color = AstralColors.InkPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = if (springBounceEnabled) clickAnimationStyleName else "Disabled",
                                color = AstralColors.InkSecondary,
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
                AstralHierarchyCard(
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

            AstralHierarchyCard(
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
