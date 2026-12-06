package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val LocalIsNeoLight = staticCompositionLocalOf { false }

object NeoLightColors {
    val BackdropTop = Color(0xFFE8EDF7)
    val BackdropMid = Color(0xFFE0E6F3)
    val BackdropBottom = Color(0xFFD6DFEE)

    val CardTop = Color(0xFFF6F8FD)
    val CardBottom = Color(0xFFE8EEF8)

    val CardSelectedTop = Color(0xFFEDF4FF)
    val CardSelectedBottom = Color(0xFFDEEAFE)

    // Light blue outline requested for Neo Light lists, hamburger menu lists & hierarchies
    val LightBlueOutline = Color(0xFF93C5FD)
    val LightBlueOutlineActive = Color(0xFF60A5FA)
    val InnerHighlight = Color(0xD9FFFFFF)

    val IconBoxBackground = Color(0xFFE2E6F7)
    val IconBoxSelectedBackground = Color(0xFFDCE6FF)
    val NotePurple = Color(0xFF9368F8)
    val AccentBlue = Color(0xFF3B82F6)

    val InkPrimary = Color(0xFF1E293B)
    val InkSecondary = Color(0xFF56657D)
    val InkIcon = Color(0xFF5B6B82)
    val HeartRed = Color(0xFFEF4444)

    val BackdropBrush: Brush = Brush.verticalGradient(
        colors = listOf(BackdropTop, BackdropMid, BackdropBottom)
    )

    val CardBrush: Brush = Brush.verticalGradient(
        colors = listOf(CardTop, CardBottom)
    )

    val CardSelectedBrush: Brush = Brush.verticalGradient(
        colors = listOf(CardSelectedTop, CardSelectedBottom)
    )
}

fun Modifier.neoLightCardSurface(
    cornerRadius: Dp = 24.dp,
    isHighlighted: Boolean = false,
    elevation: Dp = if (isHighlighted) 7.dp else 5.dp
): Modifier = composed {
    val shape = RoundedCornerShape(cornerRadius)
    val borderColor = if (isHighlighted) {
        NeoLightColors.LightBlueOutlineActive
    } else {
        NeoLightColors.LightBlueOutline
    }
    val borderWidth = if (isHighlighted) 1.7.dp else 1.25.dp
    val fillBrush = if (isHighlighted) {
        NeoLightColors.CardSelectedBrush
    } else {
        NeoLightColors.CardBrush
    }
    this
        .shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = Color(0xFF93C5FD).copy(alpha = 0.45f),
            spotColor = Color(0xFF64748B).copy(alpha = 0.25f)
        )
        .clip(shape)
        .background(fillBrush)
        .border(width = borderWidth, color = borderColor, shape = shape)
}

@Composable
fun NeoLightSquareIconBadge(
    icon: ImageVector,
    contentDescription: String?,
    size: Dp = 46.dp,
    isHighlighted: Boolean = false,
    modifier: Modifier = Modifier
) {
    val corner = if (size >= 48.dp) 14.dp else 13.dp
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(corner))
            .background(
                if (isHighlighted) NeoLightColors.IconBoxSelectedBackground
                else NeoLightColors.IconBoxBackground
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isHighlighted) NeoLightColors.AccentBlue else NeoLightColors.NotePurple,
            modifier = Modifier.size(size * 0.48f)
        )
    }
}

@Composable
fun NeoLightControlBox(
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = false,
    cornerRadius: Dp = 22.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .neoLightCardSurface(
                cornerRadius = cornerRadius,
                isHighlighted = isHighlighted,
                elevation = if (isHighlighted) 6.dp else 4.dp
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        content = content
    )
}

@Composable
fun NeoLightHierarchyCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    badgeLabel: String? = null,
    badgeSize: Dp = 48.dp,
    showCheckWhenSelected: Boolean = false,
    testTag: String = ""
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .springBounce(
                shadowColor = if (isSelected) NeoLightColors.LightBlueOutlineActive else NeoLightColors.LightBlueOutline,
                pressedScale = 0.97f,
                restingGlowAlpha = if (isSelected) 0.16f else 0.08f,
                pressedGlowAlpha = 0.42f,
                glowSpreadDp = 7.dp,
                cornerRadiusDp = 24.dp
            )
            .neoLightCardSurface(
                cornerRadius = 24.dp,
                isHighlighted = isSelected,
                elevation = if (isSelected) 7.dp else 5.dp
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 12.dp)
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NeoLightSquareIconBadge(
            icon = icon,
            contentDescription = title,
            size = badgeSize,
            isHighlighted = isSelected
        )
        Spacer(modifier = Modifier.width(13.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) NeoLightColors.AccentBlue else NeoLightColors.InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!badgeLabel.isNullOrBlank()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = NeoLightColors.IconBoxSelectedBackground
                    ) {
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeoLightColors.AccentBlue,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            if (subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 12.5.sp,
                    color = NeoLightColors.InkSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 16.sp
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        if (showCheckWhenSelected && isSelected) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(NeoLightColors.AccentBlue),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Selected",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Open $title",
                tint = NeoLightColors.InkIcon,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
