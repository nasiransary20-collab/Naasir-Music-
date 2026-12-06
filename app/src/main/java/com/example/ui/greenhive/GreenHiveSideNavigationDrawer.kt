package com.example.ui.greenhive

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
import androidx.compose.material.icons.filled.CardGiftcard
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
import com.example.ui.components.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import com.example.ui.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.LibraryCategory
import com.example.ui.components.NaasirMusicLogo
import com.example.ui.components.appThemedSwitchColors
import com.example.ui.components.springBounce

private data class GreenHiveDrawerMenuItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val category: LibraryCategory,
    val testTag: String
)

@Composable
fun GreenHiveSideNavigationDrawerContent(
    totalSongsCount: Int,
    activeCategory: LibraryCategory,
    onSelectCategory: (LibraryCategory) -> Unit,
    onNavigateSettings: () -> Unit,
    onCloseDrawer: () -> Unit,
    onOpenListenTogether: () -> Unit = {},
    smartShuffleEnabled: Boolean = true,
    onToggleSmartShuffle: (Boolean) -> Unit = {},
    springBounceEnabled: Boolean = true,
    onToggleSpringBounce: (Boolean) -> Unit = {},
    clickAnimationStyleName: String = "Spring Bounce Effects",
    modifier: Modifier = Modifier
) {
    val items = listOf(
        GreenHiveDrawerMenuItem("Favorites", "Liked & favorite tracks", Icons.Default.Favorite, LibraryCategory.FAVORITES, "drawer_item_favorites"),
        GreenHiveDrawerMenuItem("Artists", "Grouped by performers", Icons.Default.Person, LibraryCategory.ARTISTS, "drawer_item_artists"),
        GreenHiveDrawerMenuItem("Albums", "Releases & compilations", Icons.Default.Album, LibraryCategory.ALBUMS, "drawer_item_albums"),
        GreenHiveDrawerMenuItem("Songs", "All audio files", Icons.Default.MusicNote, LibraryCategory.SONGS, "drawer_item_songs"),
        GreenHiveDrawerMenuItem("Most Played", "Top played tracks", Icons.Default.LocalFireDepartment, LibraryCategory.MOST_PLAYED, "drawer_item_most_played"),
        GreenHiveDrawerMenuItem("Folder", "Browse directories", Icons.Default.Folder, LibraryCategory.FOLDERS, "drawer_item_folders"),
        GreenHiveDrawerMenuItem("Playlists", "Favorites & playlists", Icons.AutoMirrored.Filled.QueueMusic, LibraryCategory.PLAYLISTS, "drawer_item_playlists"),
        GreenHiveDrawerMenuItem("Genre", "Musical genres", Icons.Default.Category, LibraryCategory.GENRE, "drawer_item_genre"),
        GreenHiveDrawerMenuItem("Album Artists", "Primary album artists", Icons.Default.People, LibraryCategory.ALBUM_ARTISTS, "drawer_item_album_artists"),
        GreenHiveDrawerMenuItem("Compilations", "Various artists releases", Icons.Default.LibraryMusic, LibraryCategory.COMPILATIONS, "drawer_item_compilations"),
        GreenHiveDrawerMenuItem("Composers", "Track composers", Icons.Default.AutoStories, LibraryCategory.COMPOSERS, "drawer_item_composers")
    )

    GreenHiveBackdrop(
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
            GreenHiveControlBox(isHighlighted = true) {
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
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .shadow(6.dp, RoundedCornerShape(14.dp), ambientColor = GreenHiveColors.AcidLime)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(GreenHiveColors.CardOliveTop, GreenHiveColors.CardOliveBottom)
                                    )
                                )
                                .border(1.6.dp, GreenHiveColors.LimeRimBrush, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            NaasirMusicLogo(
                                size = 34.dp,
                                animatedWavePulse = false,
                                glowIntensity = 0.45f
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "NAASIR MUSIC",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    letterSpacing = 0.6.sp,
                                    color = GreenHiveColors.InkPrimary
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = GreenHiveColors.AcidLime
                                ) {
                                    Text(
                                        text = "HIVE",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 9.5.sp,
                                        color = GreenHiveColors.DarkOliveInk,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "$totalSongsCount local tracks",
                                fontSize = 12.sp,
                                color = GreenHiveColors.InkSecondary
                            )
                        }
                    }

                    IconButton(
                        onClick = onCloseDrawer,
                        modifier = Modifier
                            .size(36.dp)
                            .springBounce(
                                shadowColor = GreenHiveColors.AcidLime,
                                pressedScale = 0.88f,
                                restingGlowAlpha = 0.14f,
                                pressedGlowAlpha = 0.48f,
                                glowSpreadDp = 6.dp,
                                isCircle = true
                            )
                            .clip(CircleShape)
                            .background(GreenHiveColors.AcidLime.copy(alpha = 0.16f))
                            .testTag("drawer_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Drawer",
                            tint = GreenHiveColors.AcidLime,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Text(
                text = "LIBRARY VIEWS",
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                letterSpacing = 1.4.sp,
                color = GreenHiveColors.InkSecondary,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )

            items.forEach { item ->
                GreenHiveHierarchyCard(
                    title = item.title,
                    subtitle = item.subtitle,
                    icon = item.icon,
                    isSelected = activeCategory == item.category,
                    badgeSize = 46.dp,
                    testTag = item.testTag,
                    onClick = { onSelectCategory(item.category) }
                )
            }

            Spacer(modifier = Modifier.height(2.dp))
            HorizontalDivider(color = GreenHiveColors.AcidLime.copy(alpha = 0.22f))

            Text(
                text = "MEDIA & SYSTEM",
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                letterSpacing = 1.4.sp,
                color = GreenHiveColors.InkSecondary,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )

            GreenHiveHierarchyCard(
                title = "Network / Cloud",
                subtitle = "Listen Together & party sync",
                icon = Icons.Default.Cloud,
                badgeSize = 46.dp,
                testTag = "drawer_item_network_cloud",
                onClick = onOpenListenTogether
            )

            GreenHiveHierarchyCard(
                title = "Settings / Preferences",
                subtitle = "Player UI, audio engine & themes",
                icon = Icons.Default.Settings,
                badgeSize = 46.dp,
                testTag = "drawer_item_settings",
                onClick = onNavigateSettings
            )

            GreenHiveHierarchyCard(
                title = "Naasir Music PRO",
                subtitle = "13-Band EQ & 3D spatial active",
                icon = Icons.Default.CardGiftcard,
                badgeLabel = "ACTIVE",
                badgeSize = 46.dp,
                onClick = onNavigateSettings
            )

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun GreenHiveDrawerToggleRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    GreenHiveControlBox(
        isHighlighted = checked,
        modifier = Modifier.springBounce(
            shadowColor = GreenHiveColors.AcidLime,
            pressedScale = 0.97f,
            restingGlowAlpha = if (checked) 0.18f else 0.08f,
            pressedGlowAlpha = 0.45f,
            glowSpreadDp = 7.dp,
            cornerRadiusDp = 20.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            ) {
                GreenHiveSquareIconBadge(
                    icon = icon,
                    contentDescription = title,
                    size = 40.dp,
                    isHighlighted = checked
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        color = GreenHiveColors.InkPrimary
                    )
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = GreenHiveColors.InkSecondary
                    )
                }
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = appThemedSwitchColors(),
                modifier = Modifier
                    .semantics { contentDescription = title }
                    .testTag(testTag)
            )
        }
    }
}
