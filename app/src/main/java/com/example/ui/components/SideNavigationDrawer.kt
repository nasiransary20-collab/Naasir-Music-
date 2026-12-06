package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.LibraryCategory

data class DrawerMenuItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val category: LibraryCategory,
    val testTag: String = ""
)

@Composable
fun SideNavigationDrawerContent(
    totalSongsCount: Int,
    activeCategory: LibraryCategory,
    onSelectCategory: (LibraryCategory) -> Unit,
    onNavigateSettings: () -> Unit,
    onCloseDrawer: () -> Unit,
    onOpenListenTogether: () -> Unit = {},
    isCosmicOrbit: Boolean = false,
    isNeoLight: Boolean = false,
    smartShuffleEnabled: Boolean = true,
    onToggleSmartShuffle: (Boolean) -> Unit = {},
    springBounceEnabled: Boolean = true,
    onToggleSpringBounce: (Boolean) -> Unit = {},
    clickAnimationStyleName: String = "Spring Bounce Effects",
    modifier: Modifier = Modifier
) {
    val useNeoLight = isNeoLight || LocalIsNeoLight.current
    val primaryBlue = if (useNeoLight) NeoLightColors.AccentBlue else MaterialTheme.colorScheme.primary
    val items = listOf(
        DrawerMenuItem("Favorites", "Liked & favorite tracks", Icons.Default.Favorite, LibraryCategory.FAVORITES, "drawer_item_favorites"),
        DrawerMenuItem("Artists", "Grouped by performers", Icons.Default.Person, LibraryCategory.ARTISTS, "drawer_item_artists"),
        DrawerMenuItem("Albums", "Releases & compilations", Icons.Default.Album, LibraryCategory.ALBUMS, "drawer_item_albums"),
        DrawerMenuItem("Songs", "All audio files", Icons.Default.MusicNote, LibraryCategory.SONGS, "drawer_item_songs"),
        DrawerMenuItem("Most Played", "Top played tracks", Icons.Default.LocalFireDepartment, LibraryCategory.MOST_PLAYED, "drawer_item_most_played"),
        DrawerMenuItem("Folder", "Browse directories", Icons.Default.Folder, LibraryCategory.FOLDERS, "drawer_item_folders"),
        DrawerMenuItem("Playlists", "Favorites & playlists", Icons.AutoMirrored.Filled.QueueMusic, LibraryCategory.PLAYLISTS, "drawer_item_playlists"),
        DrawerMenuItem("Genre", "Musical genres", Icons.Default.Category, LibraryCategory.GENRE, "drawer_item_genre"),
        DrawerMenuItem("Album Artists", "Primary album artists", Icons.Default.People, LibraryCategory.ALBUM_ARTISTS, "drawer_item_album_artists"),
        DrawerMenuItem("Compilations", "Various artists releases", Icons.Default.LibraryMusic, LibraryCategory.COMPILATIONS, "drawer_item_compilations"),
        DrawerMenuItem("Composers", "Track composers", Icons.Default.AutoStories, LibraryCategory.COMPOSERS, "drawer_item_composers")
    )

    Surface(
        modifier = modifier
            .fillMaxHeight()
            .fillMaxWidth()
            .then(if (useNeoLight) Modifier.background(NeoLightColors.BackdropBrush) else Modifier)
            .testTag("side_navigation_drawer"),
        color = if (useNeoLight) Color.Transparent else MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // Top Brand Card matching original bordered card header or Neo Light card
            val brandCardModifier = if (useNeoLight) {
                Modifier
                    .fillMaxWidth()
                    .neoLightCardSurface(cornerRadius = 22.dp, isHighlighted = true, elevation = 6.dp)
            } else {
                Modifier.fillMaxWidth()
            }
            Surface(
                shape = RoundedCornerShape(if (useNeoLight) 22.dp else 18.dp),
                color = if (useNeoLight) Color.Transparent else MaterialTheme.colorScheme.surface,
                border = if (useNeoLight) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
                shadowElevation = if (useNeoLight) 0.dp else 2.dp,
                modifier = brandCardModifier
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        NaasirMusicLogo(
                            size = 42.dp,
                            animatedWavePulse = false,
                            glowIntensity = 0.35f
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Naasir Music",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    color = if (useNeoLight) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = primaryBlue
                                ) {
                                    Text(
                                        text = "PRO",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 10.sp,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "$totalSongsCount local tracks",
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 12.sp,
                                color = if (useNeoLight) NeoLightColors.InkSecondary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(
                        onClick = onCloseDrawer,
                        modifier = Modifier
                            .size(36.dp)
                            .springBounce(
                                shadowColor = primaryBlue,
                                pressedScale = 0.88f,
                                restingGlowAlpha = 0.08f,
                                pressedGlowAlpha = 0.42f,
                                glowSpreadDp = 6.dp,
                                isCircle = true
                            )
                            .testTag("drawer_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Drawer",
                            tint = if (useNeoLight) NeoLightColors.InkIcon else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "LIBRARY VIEWS",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
                color = if (useNeoLight) NeoLightColors.InkSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )

            items.forEach { item ->
                val isSelected = activeCategory == item.category
                DrawerNavigationRow(
                    title = item.title,
                    subtitle = item.subtitle,
                    icon = item.icon,
                    isSelected = isSelected,
                    isNeoLight = useNeoLight,
                    testTag = item.testTag,
                    accentColor = primaryBlue,
                    onClick = { onSelectCategory(item.category) }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(
                color = if (useNeoLight) {
                    NeoLightColors.LightBlueOutline.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
                }
            )
            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "MEDIA & SYSTEM",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
                color = if (useNeoLight) NeoLightColors.InkSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )

            NetworkFeatureRow(
                title = "Network / Cloud",
                subtitle = "Listen Together & party sync",
                icon = Icons.Default.Cloud,
                iconTint = primaryBlue,
                isNeoLight = useNeoLight,
                testTag = "drawer_item_network_cloud",
                onClick = onOpenListenTogether
            )

            NetworkFeatureRow(
                title = "Settings / Preferences",
                subtitle = "Player UI, audio engine & themes",
                icon = Icons.Default.Settings,
                iconTint = if (useNeoLight) NeoLightColors.NotePurple else MaterialTheme.colorScheme.onSurfaceVariant,
                isNeoLight = useNeoLight,
                testTag = "drawer_item_settings",
                onClick = onNavigateSettings
            )

            Spacer(modifier = Modifier.height(10.dp))

            ProDrawerRow(
                isNeoLight = useNeoLight,
                onClick = onNavigateSettings
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun DrawerToggleRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    checked: Boolean,
    isNeoLight: Boolean = false,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val cardModifier = if (isNeoLight) {
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .springBounce(
                shadowColor = NeoLightColors.LightBlueOutlineActive,
                pressedScale = 0.97f,
                restingGlowAlpha = if (checked) 0.16f else 0.08f,
                pressedGlowAlpha = 0.42f,
                glowSpreadDp = 6.dp,
                cornerRadiusDp = 22.dp
            )
            .neoLightCardSurface(cornerRadius = 22.dp, isHighlighted = checked, elevation = 4.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .springBounce(
                shadowColor = accentColor,
                pressedScale = 0.97f,
                restingGlowAlpha = if (checked) 0.14f else 0.06f,
                pressedGlowAlpha = 0.40f,
                glowSpreadDp = 6.dp,
                cornerRadiusDp = 12.dp
            )
    }

    Surface(
        shape = RoundedCornerShape(if (isNeoLight) 22.dp else 12.dp),
        color = when {
            isNeoLight -> Color.Transparent
            checked -> accentColor.copy(alpha = 0.10f)
            else -> Color.Transparent
        },
        modifier = cardModifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = if (isNeoLight) 10.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            ) {
                if (isNeoLight) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(
                                if (checked) NeoLightColors.IconBoxSelectedBackground
                                else NeoLightColors.IconBoxBackground
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = if (checked) NeoLightColors.AccentBlue else NeoLightColors.NotePurple,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = if (checked) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 14.sp,
                        fontWeight = if (isNeoLight) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isNeoLight) NeoLightColors.InkPrimary else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 11.sp,
                        color = if (isNeoLight) NeoLightColors.InkSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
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

@Composable
private fun DrawerNavigationRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    isSelected: Boolean,
    isNeoLight: Boolean = false,
    testTag: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    if (isNeoLight) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .springBounce(
                    shadowColor = NeoLightColors.LightBlueOutlineActive,
                    pressedScale = 0.97f,
                    restingGlowAlpha = if (isSelected) 0.16f else 0.06f,
                    pressedGlowAlpha = 0.42f,
                    glowSpreadDp = 6.dp,
                    cornerRadiusDp = 22.dp
                )
                .neoLightCardSurface(
                    cornerRadius = 22.dp,
                    isHighlighted = isSelected,
                    elevation = if (isSelected) 6.dp else 4.dp
                )
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(
                        if (isSelected) NeoLightColors.IconBoxSelectedBackground
                        else NeoLightColors.IconBoxBackground
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (isSelected) NeoLightColors.AccentBlue else NeoLightColors.NotePurple,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) NeoLightColors.AccentBlue else NeoLightColors.InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.5.sp,
                    color = NeoLightColors.InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(NeoLightColors.AccentBlue)
                )
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 1.dp)
                .springBounce(
                    shadowColor = accentColor,
                    pressedScale = 0.96f,
                    restingGlowAlpha = if (isSelected) 0.14f else 0.04f,
                    pressedGlowAlpha = 0.42f,
                    glowSpreadDp = 6.dp,
                    cornerRadiusDp = 12.dp
                )
                .clip(RoundedCornerShape(12.dp))
                .background(if (isSelected) accentColor.copy(alpha = 0.12f) else Color.Transparent)
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 15.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }
        }
    }
}

@Composable
private fun NetworkFeatureRow(
    title: String,
    subtitle: String = "",
    icon: ImageVector,
    iconTint: Color,
    isNeoLight: Boolean = false,
    testTag: String,
    onClick: () -> Unit
) {
    if (isNeoLight) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .springBounce(
                    shadowColor = NeoLightColors.LightBlueOutlineActive,
                    pressedScale = 0.97f,
                    restingGlowAlpha = 0.06f,
                    pressedGlowAlpha = 0.40f,
                    glowSpreadDp = 6.dp,
                    cornerRadiusDp = 22.dp
                )
                .neoLightCardSurface(cornerRadius = 22.dp, isHighlighted = false, elevation = 4.dp)
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(NeoLightColors.IconBoxBackground),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeoLightColors.InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 11.5.sp,
                        color = NeoLightColors.InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 1.dp)
                .springBounce(
                    shadowColor = iconTint,
                    pressedScale = 0.96f,
                    restingGlowAlpha = 0.04f,
                    pressedGlowAlpha = 0.40f,
                    glowSpreadDp = 6.dp,
                    cornerRadiusDp = 12.dp
                )
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProDrawerRow(
    isNeoLight: Boolean = false,
    onClick: () -> Unit
) {
    if (isNeoLight) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp)
                .springBounce(
                    shadowColor = NeoLightColors.LightBlueOutlineActive,
                    pressedScale = 0.97f,
                    restingGlowAlpha = 0.14f,
                    pressedGlowAlpha = 0.44f,
                    glowSpreadDp = 7.dp,
                    cornerRadiusDp = 22.dp
                )
                .neoLightCardSurface(cornerRadius = 22.dp, isHighlighted = true, elevation = 5.dp)
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 11.dp)
                .testTag("drawer_item_pro_purchase"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(Color(0xFFFEF3C7)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CardGiftcard,
                    contentDescription = "Pro Gift",
                    tint = Color(0xFFB45309),
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Pro / Purchase",
                    style = MaterialTheme.typography.titleSmall,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeoLightColors.InkPrimary
                )
                Text(
                    text = "Special Gift • Lifetime Access",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 11.sp,
                    color = NeoLightColors.InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = NeoLightColors.AccentBlue
            ) {
                Text(
                    text = "50% OFF",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
        return
    }

    val isDark = MaterialTheme.colorScheme.surface.let {
        (it.red * 0.299f + it.green * 0.587f + it.blue * 0.114f) < 0.5f
    }
    val cardBg = if (isDark) Color(0xFF281C04) else Color(0xFFFEF7DE)
    val cardBorder = if (isDark) Color(0xFFB45309).copy(alpha = 0.6f) else Color(0xFFEBD287)
    val badgeBg = if (isDark) Color(0xFF3F2B06) else Color(0xFFF3E2B3)
    val titleColor = if (isDark) Color(0xFFFDE68A) else Color(0xFF3B2506)
    val subtitleColor = if (isDark) Color(0xFFFCD34D) else Color(0xFF785109)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .springBounce(
                shadowColor = Color(0xFFD97706),
                pressedScale = 0.96f,
                restingGlowAlpha = 0.16f,
                pressedGlowAlpha = 0.46f,
                glowSpreadDp = 7.dp,
                cornerRadiusDp = 14.dp
            )
            .clip(RoundedCornerShape(14.dp))
            .background(cardBg)
            .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .testTag("drawer_item_pro_purchase"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(badgeBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.CardGiftcard,
                contentDescription = "Pro Gift",
                tint = Color(0xFF784F00),
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Pro / Purchase",
                style = MaterialTheme.typography.titleSmall,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = titleColor
            )
            Text(
                text = "Special Gift • Lifetime Access",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 11.sp,
                color = subtitleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = Color(0xFF714900)
        ) {
            Text(
                text = "50% OFF",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
            )
        }
    }
}
