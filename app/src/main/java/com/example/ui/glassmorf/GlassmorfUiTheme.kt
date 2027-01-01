package com.example.ui.glassmorf

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.model.AppThemePalette
import com.example.model.Song
import com.example.ui.components.DraggableNavGlowPillContainer
import com.example.ui.components.IconButton
import com.example.ui.components.LocalAppButtonStyleSettings
import com.example.ui.components.LocalAppTextEditSettings
import com.example.ui.components.MiniPlayerProgressTrack
import com.example.ui.components.NaasirMusicLogo
import com.example.ui.components.Text
import com.example.ui.components.ThemedMusicNoteIcon
import com.example.ui.components.holdableTransportGesture
import com.example.ui.components.resolveAppMergedTextStyle
import com.example.ui.components.resolveOrbShape
import com.example.ui.components.springBounce
import com.example.util.AppImageLoader
import com.example.viewmodel.AppTab

val LocalIsGlassmorfUi = staticCompositionLocalOf { false }

object GlassmorfColors {
    val DeepObsidianBg = Color(0xFFCFD6E2)
    val CharcoalGlassMid = Color(0xFFD6DDE8)
    val CharcoalElevated = Color(0xFFBEC7D5)
    val FrostedDarkTop = Color(0xFFE7EDF6)
    val FrostedDarkBottom = Color(0xFFB8C1CF)
    val FrostedSelectedTop = Color(0xFFF3F6FC)
    val FrostedSelectedBottom = Color(0xFFC5CEE0)
    val SurfaceBar = Color(0xFFCBD3E0)

    // Core signature accents from reference hardware faceplate
    val ObsidianDialTop = Color(0xFF282D37)
    val ObsidianDialBottom = Color(0xFF101318)
    val AmethystViolet = Color(0xFF6B52E8)
    val LuminousLilac = Color(0xFF6B52E8)
    val MagentaPink = Color(0xFF6B52E8)
    val CrystalCyan = Color(0xFF35D6EA)
    val LavenderMist = Color(0xFF4F38C2)

    val InkPrimary = Color(0xFF1A1E27)
    val InkSecondary = Color(0xFF39404F)
    val InkMuted = Color(0xFF5A6272)

    val FrostedRimTop = Color(0xE6FFFFFF)
    val FrostedRimBottom = Color(0x887C8698)
    val SubtleGlassOutline = Color(0xFFA0AAB9)

    val BackdropBrush: Brush = Brush.linearGradient(
        colors = listOf(
            Color(0xFFE3E9F3),
            Color(0xFFCFD6E2),
            Color(0xFFB8C0CE),
            Color(0xFF9EA7B7)
        ),
        start = Offset(0f, 0f),
        end = Offset(900f, 1800f)
    )

    val FrostedCardBrush: Brush = Brush.linearGradient(
        colors = listOf(
            Color(0xFFEEF3FA).copy(alpha = 0.92f),
            Color(0xFFD4DCE8).copy(alpha = 0.86f),
            Color(0xFFC0C9D7).copy(alpha = 0.90f)
        )
    )

    val FrostedSelectedBrush: Brush = Brush.linearGradient(
        colors = listOf(
            Color(0xFFF5F8FD).copy(alpha = 0.96f),
            Color(0xFFDFE6F4).copy(alpha = 0.92f),
            Color(0xFFCDD7EC).copy(alpha = 0.94f)
        )
    )

    val FrostedCapsuleBrush: Brush = Brush.linearGradient(
        colors = listOf(
            Color(0xFFF1F5FC).copy(alpha = 0.94f),
            Color(0xFFD6DEE9).copy(alpha = 0.88f),
            Color(0xFFC1CAD8).copy(alpha = 0.92f)
        )
    )

    val FrostedBorderBrush: Brush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.90f),
            Color(0xFFA0AAB9).copy(alpha = 0.45f),
            Color(0xFF757F92).copy(alpha = 0.56f)
        )
    )

    val SpectrumHorizontal: Brush = Brush.horizontalGradient(
        colors = listOf(CrystalCyan, Color(0xFF8F6BFF), AmethystViolet)
    )

    val OrbActiveBrush: Brush = Brush.linearGradient(
        colors = listOf(Color(0xFF282D37), Color(0xFF181C23), Color(0xFF101318))
    )
}

val GlassmorfUiColorScheme: ColorScheme = lightColorScheme(
    primary = GlassmorfColors.AmethystViolet,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDFD9FA),
    onPrimaryContainer = Color(0xFF1D1B38),
    secondary = GlassmorfColors.CrystalCyan,
    onSecondary = Color(0xFF0A141A),
    secondaryContainer = Color(0xFFD1EEF5),
    onSecondaryContainer = Color(0xFF102A33),
    tertiary = GlassmorfColors.LuminousLilac,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE0DAF8),
    onTertiaryContainer = Color(0xFF221A4A),
    background = GlassmorfColors.DeepObsidianBg,
    onBackground = GlassmorfColors.InkPrimary,
    surface = GlassmorfColors.CharcoalGlassMid,
    onSurface = GlassmorfColors.InkPrimary,
    surfaceVariant = GlassmorfColors.CharcoalElevated,
    onSurfaceVariant = GlassmorfColors.InkSecondary,
    surfaceContainerLowest = Color(0xFFF1F5FB),
    surfaceContainerLow = Color(0xFFE1E7F0),
    surfaceContainer = GlassmorfColors.CharcoalGlassMid,
    surfaceContainerHigh = GlassmorfColors.CharcoalElevated,
    surfaceContainerHighest = Color(0xFFB5BFCE),
    outline = GlassmorfColors.SubtleGlassOutline,
    outlineVariant = Color(0xFFB4BDCE),
    error = Color(0xFFDC2626),
    onError = Color.White
)

val GlassmorfUiAppPalette = AppThemePalette(
    id = "glassmorf_ui",
    name = "Slate UI",
    subtitle = "Brushed silver faceplate, obsidian dial & cyan-violet glow",
    c1Primary = GlassmorfColors.AmethystViolet,
    c2Secondary = GlassmorfColors.CrystalCyan,
    c3Tertiary = GlassmorfColors.LuminousLilac,
    c4Accent = GlassmorfColors.CrystalCyan,
    c5VinylRing = GlassmorfColors.LuminousLilac,
    c6SurfaceGlow = Color(0xFFC5CEE0),
    surface = GlassmorfColors.CharcoalGlassMid,
    background = GlassmorfColors.DeepObsidianBg
)

@Composable
fun GlassmorfBackdrop(
    modifier: Modifier = Modifier,
    showFloatingDroplets: Boolean = false,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(GlassmorfColors.BackdropBrush)
            .drawBehind {
                // Brushed aluminum-glass directional sheen (top-left white frost, bottom-right cool slate depth)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.54f),
                            Color(0xFFE7EEF8).copy(alpha = 0.18f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.14f, size.height * 0.12f),
                        radius = size.width * 0.78f
                    ),
                    radius = size.width * 0.78f,
                    center = Offset(size.width * 0.14f, size.height * 0.12f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF7D8798).copy(alpha = 0.30f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.90f, size.height * 0.86f),
                        radius = size.width * 0.76f
                    ),
                    radius = size.width * 0.76f,
                    center = Offset(size.width * 0.90f, size.height * 0.86f)
                )

                if (showFloatingDroplets && size.minDimension > 40f) {
                    drawGlassBackdropDroplets()
                }
            }
    ) {
        content()
    }
}

fun DrawScope.drawGlassBackdropDroplets() {
    if (size.minDimension <= 40f) return
    val w = size.width
    val h = size.height
    drawOrganicLiquidDroplet(Offset(w * 0.055f, h * 0.205f), 14.dp.toPx(), tilt = 0.35f, tint = Color(0xFFC39CFF))
    drawOrganicLiquidDroplet(Offset(w * 0.875f, h * 0.165f), 7.5.dp.toPx(), tilt = -0.25f, tint = Color(0xFFD6B4FF))
    drawOrganicLiquidDroplet(Offset(w * 0.985f, h * 0.245f), 22.dp.toPx(), tilt = -0.45f, tint = Color(0xFFA276FF))
    drawOrganicLiquidDroplet(Offset(w * 0.035f, h * 0.585f), 26.dp.toPx(), tilt = 0.22f, tint = Color(0xFFC08BFF))
    drawOrganicLiquidDroplet(Offset(w * 0.845f, h * 0.545f), 15.dp.toPx(), tilt = -0.35f, tint = Color(0xFFBC8BFF))
    drawOrganicLiquidDroplet(Offset(w * 0.915f, h * 0.655f), 5.dp.toPx(), tilt = 0.1f, tint = Color(0xFF8BE5FF))
    drawOrganicLiquidDroplet(Offset(w * 0.19f, h * 0.925f), 19.dp.toPx(), tilt = 0.18f, tint = Color(0xFF9F7EFF))
    drawOrganicLiquidDroplet(Offset(w * 0.975f, h * 0.905f), 20.dp.toPx(), tilt = -0.30f, tint = Color(0xFFD18DFF))
}

fun DrawScope.drawGlassCardBubbles(
    seed: Int = 0,
    isHighlighted: Boolean = false
) {
    val w = size.width
    val h = size.height
    if (w <= 12f || h <= 12f) return

    // Sleek satin brushed-aluminum upper specular sheen & soft lower slate depth
    drawRect(
        brush = Brush.verticalGradient(
            0.0f to Color.White.copy(alpha = if (isHighlighted) 0.28f else 0.18f),
            0.26f to Color.White.copy(alpha = 0.04f),
            0.78f to Color.Transparent,
            1.0f to Color(0xFF6B7487).copy(alpha = if (isHighlighted) 0.10f else 0.06f)
        )
    )
    // Top-left soft directional highlight matching faceplate lighting
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isHighlighted) 0.26f else 0.16f),
                Color.Transparent
            ),
            center = Offset(w * 0.12f, h * 0.18f),
            radius = maxOf(w, h) * 0.55f
        ),
        radius = maxOf(w, h) * 0.55f,
        center = Offset(w * 0.12f, h * 0.18f)
    )
    // Subtle cyan/violet chromatic micro-sheen when highlighted
    if (isHighlighted) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    GlassmorfColors.CrystalCyan.copy(alpha = 0.10f),
                    Color(0xFF8F6BFF).copy(alpha = 0.06f),
                    Color.Transparent
                ),
                center = Offset(w * 0.88f, h * 0.82f),
                radius = maxOf(w, h) * 0.42f
            ),
            radius = maxOf(w, h) * 0.42f,
            center = Offset(w * 0.88f, h * 0.82f)
        )
    }
}

private fun DrawScope.drawGlassBubbleSphere(
    center: Offset,
    radius: Float,
    tint: Color,
    alphaScale: Float = 1f
) {
    // Clear pearl-iridescent 3D liquid glass water bubble matching reference artwork
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.74f * alphaScale),
                Color(0xFFA7EDFF).copy(alpha = 0.30f * alphaScale),
                tint.copy(alpha = 0.32f * alphaScale),
                Color(0xFFF3B8FF).copy(alpha = 0.28f * alphaScale)
            ),
            center = Offset(center.x - radius * 0.24f, center.y - radius * 0.24f),
            radius = radius * 1.15f
        ),
        radius = radius,
        center = center
    )
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.96f * alphaScale),
                GlassmorfColors.CrystalCyan.copy(alpha = 0.72f * alphaScale),
                tint.copy(alpha = 0.64f * alphaScale),
                Color.White.copy(alpha = 0.84f * alphaScale)
            ),
            start = Offset(center.x - radius, center.y - radius),
            end = Offset(center.x + radius, center.y + radius)
        ),
        radius = radius,
        center = center,
        style = Stroke(width = (radius * 0.16f).coerceIn(0.85f, 1.85f))
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.96f * alphaScale),
        radius = (radius * 0.25f).coerceAtLeast(1.1f),
        center = Offset(center.x - radius * 0.34f, center.y - radius * 0.34f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(GlassmorfColors.CrystalCyan.copy(alpha = 0.36f * alphaScale), Color.Transparent),
            center = Offset(center.x + radius * 0.18f, center.y + radius * 0.48f),
            radius = radius * 0.56f
        ),
        radius = radius * 0.56f,
        center = Offset(center.x + radius * 0.18f, center.y + radius * 0.48f)
    )
}

private fun DrawScope.drawOrganicLiquidDroplet(
    center: Offset,
    radius: Float,
    tilt: Float,
    tint: Color
) {
    val rx = radius * (1.0f - kotlin.math.abs(tilt) * 0.14f)
    val ry = radius * (1.18f + kotlin.math.abs(tilt) * 0.12f)
    val path = Path().apply {
        moveTo(center.x + tilt * rx * 0.35f, center.y - ry)
        cubicTo(
            center.x + rx * 1.15f, center.y - ry * 0.48f,
            center.x + rx * 1.05f, center.y + ry * 0.62f,
            center.x - tilt * rx * 0.15f, center.y + ry * 0.95f
        )
        cubicTo(
            center.x - rx * 1.05f, center.y + ry * 0.68f,
            center.x - rx * 1.10f, center.y - ry * 0.42f,
            center.x + tilt * rx * 0.35f, center.y - ry
        )
        close()
    }

    // Clear bright pearl iridescent droplet body
    drawPath(
        path = path,
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.72f),
                Color(0xFFA8EDFF).copy(alpha = 0.28f),
                tint.copy(alpha = 0.30f),
                Color.White.copy(alpha = 0.44f)
            ),
            center = Offset(center.x - rx * 0.20f, center.y - ry * 0.22f),
            radius = ry * 1.35f
        )
    )

    // Crisp chromatic crystal outline rim
    drawPath(
        path = path,
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.95f),
                Color(0xFF7BE7FF).copy(alpha = 0.75f),
                tint.copy(alpha = 0.65f),
                Color.White.copy(alpha = 0.78f)
            ),
            start = Offset(center.x - rx, center.y - ry),
            end = Offset(center.x + rx, center.y + ry)
        ),
        style = Stroke(width = 1.25.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Specular wet-glass glint dot & soft bottom caustic crescent
    drawCircle(
        color = Color.White.copy(alpha = 0.96f),
        radius = (radius * 0.18f).coerceAtLeast(1.4f),
        center = Offset(center.x - rx * 0.30f, center.y - ry * 0.36f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            listOf(tint.copy(alpha = 0.38f), Color.Transparent),
            center = Offset(center.x + rx * 0.14f, center.y + ry * 0.50f),
            radius = radius * 0.55f
        ),
        radius = radius * 0.55f,
        center = Offset(center.x + rx * 0.14f, center.y + ry * 0.50f)
    )
}

@Composable
fun GlassmorfFrostedOrbButton(
    onClick: () -> Unit,
    size: Dp = 42.dp,
    glowColor: Color = GlassmorfColors.AmethystViolet,
    isHighlighted: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val shape = CircleShape
    // Matte obsidian tactile orb with top-left white neumorphic halo matching Now Playing controls
    Box(
        modifier = modifier
            .size(size)
            .drawBehind {
                val r = this.size.minDimension / 2f
                val c = Offset(this.size.width / 2f, this.size.height / 2f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.72f),
                            Color(0xFFEDF2FA).copy(alpha = 0.25f),
                            Color.Transparent
                        ),
                        center = Offset(c.x - r * 0.30f, c.y - r * 0.30f),
                        radius = r * 1.48f
                    ),
                    radius = r * 1.48f,
                    center = Offset(c.x - r * 0.30f, c.y - r * 0.30f)
                )
            }
            .springBounce(
                isCircle = true,
                shape = shape,
                shadowColor = glowColor,
                pressedScale = 0.88f,
                restingGlowAlpha = if (isHighlighted) 0.16f else 0.08f,
                pressedGlowAlpha = 0.48f,
                glowSpreadDp = 6.dp
            )
            .shadow(
                elevation = if (isHighlighted) 8.dp else 5.dp,
                shape = shape,
                ambientColor = Color(0xFF1F2430),
                spotColor = Color(0xFF101318)
            )
            .clip(shape)
            .background(GlassmorfColors.OrbActiveBrush)
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    if (isHighlighted) {
                        listOf(
                            Color(0xFF4F5768).copy(alpha = 0.80f),
                            Color(0xFF222731),
                            Color(0xFF6B59C8).copy(alpha = 0.55f)
                        )
                    } else {
                        listOf(
                            Color(0xFF474E5E).copy(alpha = 0.72f),
                            Color(0xFF1D222B),
                            Color(0xFF0D0F14)
                        )
                    }
                ),
                shape = shape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun GlassmorfTopCapsuleContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val capsuleShape = RoundedCornerShape(30.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = capsuleShape,
                ambientColor = GlassmorfColors.AmethystViolet.copy(alpha = 0.22f),
                spotColor = Color(0xFF7D74B0).copy(alpha = 0.28f)
            )
            .clip(capsuleShape)
            .background(GlassmorfColors.FrostedCapsuleBrush)
            .drawBehind {
                drawGlassCardBubbles(seed = 11, isHighlighted = true)
            }
            .border(
                width = 1.15.dp,
                brush = GlassmorfColors.FrostedBorderBrush,
                shape = capsuleShape
            )
    ) {
        content()
    }
}

@Composable
fun GlassmorfTopHeader(
    title: String,
    showRightShortcuts: Boolean = false,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        GlassmorfTopCapsuleContainer {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    GlassmorfFrostedOrbButton(
                        onClick = onOpenDrawer,
                        size = 40.dp,
                        modifier = Modifier.testTag("top_bar_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "Open Navigation Menu",
                            tint = Color(0xFFA6B2C4),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    NaasirMusicLogo(
                        size = 28.dp,
                        animatedWavePulse = true,
                        glowIntensity = 0.55f
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Naasir Music",
                        color = GlassmorfColors.InkPrimary,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(GlassmorfColors.OrbActiveBrush)
                            .border(1.dp, GlassmorfColors.SpectrumHorizontal, RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = title.uppercase(),
                            color = GlassmorfColors.CrystalCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                    if (showRightShortcuts) {
                        GlassmorfFrostedOrbButton(
                            onClick = onOpenSettings,
                            size = 38.dp,
                            isHighlighted = false,
                            modifier = Modifier.testTag("top_bar_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Settings",
                                tint = Color(0xFFA6B2C4),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GlassmorfSearchBar(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "search_bar_input"
) {
    val pillShape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(pillShape)
            .background(GlassmorfColors.FrostedCapsuleBrush)
            .drawBehind { drawGlassCardBubbles(seed = 23) }
            .border(1.1.dp, GlassmorfColors.FrostedBorderBrush, pillShape)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Search",
                tint = GlassmorfColors.LuminousLilac,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = GlassmorfColors.InkMuted,
                        fontSize = 14.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val appTextEdit = LocalAppTextEditSettings.current
                val fieldDensity = LocalDensity.current
                val fieldColor = if (appTextEdit.isEnabled && appTextEdit.useCustomTextColor) {
                    Color(appTextEdit.textColorHex).copy(alpha = appTextEdit.opacity.coerceIn(0.22f, 1f))
                } else {
                    GlassmorfColors.InkPrimary
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = resolveAppMergedTextStyle(
                        TextStyle(
                            color = fieldColor,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        appTextEdit,
                        fieldDensity
                    ),
                    cursorBrush = SolidColor(GlassmorfColors.LuminousLilac),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear search",
                        tint = GlassmorfColors.InkSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun GlassmorfBottomNavigationBar(
    selectedTab: AppTab,
    hasActiveAudioFx: Boolean,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("main_bottom_nav"),
        color = GlassmorfColors.SurfaceBar.copy(alpha = 0.96f),
        shadowElevation = 12.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawGlassCardBubbles(seed = 31)
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.2.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.85f),
                                GlassmorfColors.CrystalCyan.copy(alpha = 0.55f),
                                GlassmorfColors.LuminousLilac.copy(alpha = 0.55f),
                                Color.White.copy(alpha = 0.85f)
                            )
                        )
                    )
            )
            val navTabs = remember {
                listOf(AppTab.ALL_SONGS, AppTab.NOW_PLAYING, AppTab.SPATIAL_3D, AppTab.SETTINGS)
            }
            val selectedTabIndex = when (selectedTab) {
                AppTab.ALL_SONGS -> 0
                AppTab.NOW_PLAYING -> 1
                AppTab.SPATIAL_3D, AppTab.EQUALIZER -> 2
                AppTab.SETTINGS -> 3
                else -> -1
            }
            DraggableNavGlowPillContainer(
                tabs = navTabs,
                selectedIndex = selectedTabIndex,
                onSelectTab = onSelectTab,
                pillGlowColor = GlassmorfColors.CrystalCyan,
                pillSecondaryGlowColor = GlassmorfColors.LuminousLilac,
                pillFillColor = GlassmorfColors.AmethystViolet.copy(alpha = 0.14f),
                pillBorderColor = GlassmorfColors.CrystalCyan.copy(alpha = 0.58f),
                horizontalPadding = 8.dp
            ) { dragHoverIndex ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp)
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isLibrary = selectedTab == AppTab.ALL_SONGS || dragHoverIndex == 0
                    val isNowPlaying = selectedTab == AppTab.NOW_PLAYING || dragHoverIndex == 1
                    val isSpatial = selectedTab == AppTab.SPATIAL_3D || selectedTab == AppTab.EQUALIZER || dragHoverIndex == 2
                    val isSettings = selectedTab == AppTab.SETTINGS || dragHoverIndex == 3

                    GlassmorfNavTabItem(
                        label = "Library",
                        icon = Icons.Default.LibraryMusic,
                        selected = isLibrary,
                        tag = "nav_tab_library",
                        onClick = { onSelectTab(AppTab.ALL_SONGS) },
                        modifier = Modifier.weight(1f)
                    )

                    GlassmorfNavTabItem(
                        label = "Now Playing",
                        icon = Icons.Default.MusicNote,
                        selected = isNowPlaying,
                        tag = "nav_tab_now_playing",
                        onClick = { onSelectTab(AppTab.NOW_PLAYING) },
                        modifier = Modifier.weight(1f)
                    )

                    GlassmorfNavTabItem(
                        label = "3D Effects",
                        icon = Icons.Default.SurroundSound,
                        selected = isSpatial,
                        showDot = hasActiveAudioFx,
                        tag = "nav_tab_spatial_3d",
                        onClick = { onSelectTab(AppTab.SPATIAL_3D) },
                        modifier = Modifier.weight(1f)
                    )

                    GlassmorfNavTabItem(
                        label = "Settings",
                        icon = Icons.Default.Settings,
                        selected = isSettings,
                        tag = "nav_tab_settings",
                        onClick = { onSelectTab(AppTab.SETTINGS) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassmorfNavTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    tag: String,
    showDot: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .height(72.dp)
            .springBounce(
                shadowColor = GlassmorfColors.LuminousLilac,
                pressedScale = 0.88f,
                restingGlowAlpha = if (selected) 0.14f else 0.0f,
                pressedGlowAlpha = 0.45f,
                glowSpreadDp = 6.dp,
                cornerRadiusDp = 16.dp
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Box(
            modifier = Modifier
                .width(44.dp)
                .height(2.5.dp)
                .clip(RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp))
                .background(
                    if (selected) Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            GlassmorfColors.CrystalCyan,
                            GlassmorfColors.LuminousLilac,
                            Color.Transparent
                        )
                    ) else SolidColor(Color.Transparent)
                )
        )

        Spacer(modifier = Modifier.height(7.dp))

        Box(
            modifier = Modifier
                .size(30.dp)
                .drawBehind {
                    if (selected) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    GlassmorfColors.LuminousLilac.copy(alpha = 0.40f),
                                    Color.Transparent
                                )
                            ),
                            radius = size.minDimension * 0.90f
                        )
                    }
                }
                .then(
                    if (selected) {
                        Modifier
                            .clip(CircleShape)
                            .background(GlassmorfColors.OrbActiveBrush)
                            .border(0.9.dp, GlassmorfColors.CrystalCyan.copy(alpha = 0.55f), CircleShape)
                    } else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) GlassmorfColors.CrystalCyan else GlassmorfColors.InkMuted,
                modifier = Modifier.size(if (selected) 18.dp else 22.dp)
            )
            if (showDot && !selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(GlassmorfColors.CrystalCyan)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) GlassmorfColors.InkPrimary else GlassmorfColors.InkMuted,
            maxLines = 1,
            softWrap = false
        )

        Spacer(modifier = Modifier.height(2.dp))

        Box(
            modifier = Modifier
                .size(3.5.dp)
                .clip(CircleShape)
                .background(if (selected) GlassmorfColors.CrystalCyan else Color.Transparent)
        )
    }
}

@Composable
fun GlassmorfMiniPlayer(
    currentSong: Song,
    isPlaying: Boolean,
    progressMs: Long,
    durationMs: Long,
    onPlayPauseClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onExpandClick: () -> Unit,
    isFastForwarding: Boolean = false,
    isRewinding: Boolean = false,
    onStartFastForward: (() -> Unit)? = null,
    onStopFastForward: (() -> Unit)? = null,
    onStartRewind: (() -> Unit)? = null,
    onStopRewind: (() -> Unit)? = null,
    isSeekBarWavy: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val imageLoader = remember(context) { AppImageLoader.get(context) }
    val artUri = currentSong.albumArtUri
    var artSucceeded by remember(artUri) { mutableStateOf(false) }
    var artFailed by remember(artUri) { mutableStateOf(false) }

    val progress = if (durationMs > 0L) (progressMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    val cardShape = RoundedCornerShape(22.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .springBounce(
                shadowColor = GlassmorfColors.AmethystViolet,
                pressedScale = 0.97f,
                restingGlowAlpha = 0.16f,
                pressedGlowAlpha = 0.48f,
                glowSpreadDp = 8.dp,
                cornerRadiusDp = 22.dp
            )
            .shadow(12.dp, cardShape, ambientColor = GlassmorfColors.AmethystViolet.copy(alpha = 0.30f))
            .clip(cardShape)
            .background(GlassmorfColors.FrostedCapsuleBrush)
            .drawBehind { drawGlassCardBubbles(seed = currentSong.id.toInt() + 19, isHighlighted = isPlaying) }
            .border(1.1.dp, GlassmorfColors.FrostedBorderBrush, cardShape)
            .clickable(onClick = onExpandClick)
            .testTag("mini_player_container")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(GlassmorfColors.OrbActiveBrush)
                        .border(1.1.dp, GlassmorfColors.SpectrumHorizontal, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (!artSucceeded) {
                        ThemedMusicNoteIcon(
                            size = 24.dp,
                            tint = GlassmorfColors.CrystalCyan,
                            contentDescription = currentSong.title
                        )
                    }
                    if (artUri != null && artUri != Uri.EMPTY && !artFailed) {
                        val miniRequest = remember(context, currentSong.id, artUri) {
                            ImageRequest.Builder(context)
                                .data(artUri)
                                .size(128, 128)
                                .crossfade(false)
                                .memoryCacheKey("art_thumb_${currentSong.id}_$artUri")
                                .diskCacheKey("art_disk_${currentSong.id}_$artUri")
                                .build()
                        }
                        AsyncImage(
                            model = miniRequest,
                            imageLoader = imageLoader,
                            contentDescription = currentSong.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                            onSuccess = { res ->
                                val d = res.result.drawable
                                if (d.intrinsicWidth > 4 && d.intrinsicHeight > 4) artSucceeded = true else artFailed = true
                            },
                            onError = {
                                artSucceeded = false
                                artFailed = true
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clipToBounds()
                ) {
                    Text(
                        text = currentSong.title,
                        color = GlassmorfColors.InkPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = currentSong.artist.ifBlank { "Unknown Artist" },
                        color = GlassmorfColors.InkSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                val btnStyle = LocalAppButtonStyleSettings.current
                val controlShape: Shape = if (btnStyle.isEnabled) btnStyle.resolveOrbShape() else CircleShape
                val isCircleControl = controlShape == CircleShape

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassmorfMiniControlButton(
                        icon = Icons.Default.SkipPrevious,
                        contentDescription = "Previous",
                        buttonShape = controlShape,
                        isCircle = isCircleControl,
                        btnStyle = btnStyle,
                        isHolding = isRewinding,
                        testTag = "mini_player_prev",
                        onClick = onPreviousClick,
                        onHoldStart = onStartRewind,
                        onHoldEnd = onStopRewind
                    )

                    val surfaceRef = GlassmorfColors.FrostedDarkTop
                    val playBgBrush = if (btnStyle.isEnabled) {
                        btnStyle.resolveBackgroundBrush(
                            primaryFallback = GlassmorfColors.AmethystViolet,
                            secondaryFallback = GlassmorfColors.MagentaPink,
                            surfaceColor = surfaceRef
                        )
                    } else {
                        GlassmorfColors.OrbActiveBrush
                    }
                    val playBorder = if (btnStyle.isEnabled) {
                        btnStyle.resolveBorderStroke(
                            primaryFallback = GlassmorfColors.LuminousLilac,
                            surfaceColor = surfaceRef
                        )
                    } else {
                        BorderStroke(1.3.dp, Color.White.copy(alpha = 0.65f))
                    }
                    val playTint = if (btnStyle.isEnabled) {
                        btnStyle.resolveContentColor(
                            primaryFallback = GlassmorfColors.CrystalCyan,
                            textFallback = GlassmorfColors.CrystalCyan,
                            surfaceColor = surfaceRef
                        )
                    } else {
                        GlassmorfColors.CrystalCyan
                    }
                    val playGlow = if (btnStyle.isEnabled) btnStyle.resolveGlowColor(GlassmorfColors.LuminousLilac) else GlassmorfColors.LuminousLilac
                    val playInteraction = remember { MutableInteractionSource() }

                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .springBounce(
                                isCircle = isCircleControl,
                                shape = controlShape,
                                shadowColor = playGlow,
                                pressedScale = 0.88f,
                                restingGlowAlpha = 0.28f,
                                pressedGlowAlpha = 0.62f,
                                glowSpreadDp = 7.dp
                            )
                            .shadow(8.dp, controlShape, ambientColor = playGlow)
                            .clip(controlShape)
                            .background(playBgBrush)
                            .then(if (playBorder != null) Modifier.border(playBorder, controlShape) else Modifier)
                            .clickable(
                                role = Role.Button,
                                interactionSource = playInteraction,
                                indication = ripple(bounded = true, color = playTint),
                                onClick = onPlayPauseClick
                            )
                            .testTag("mini_player_play_pause"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = playTint,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    GlassmorfMiniControlButton(
                        icon = Icons.Default.SkipNext,
                        contentDescription = "Next",
                        buttonShape = controlShape,
                        isCircle = isCircleControl,
                        btnStyle = btnStyle,
                        isHolding = isFastForwarding,
                        testTag = "mini_player_next",
                        onClick = onNextClick,
                        onHoldStart = onStartFastForward,
                        onHoldEnd = onStopFastForward
                    )
                }
            }

            MiniPlayerProgressTrack(
                progress = progress,
                isPlaying = isPlaying,
                isWavy = isSeekBarWavy,
                trackBgColor = Color(0xFF1A1E27).copy(alpha = 0.22f),
                gradientColors = listOf(GlassmorfColors.CrystalCyan, GlassmorfColors.LuminousLilac)
            )
        }
    }
}

@Composable
private fun GlassmorfMiniControlButton(
    icon: ImageVector,
    contentDescription: String,
    buttonShape: Shape,
    isCircle: Boolean,
    btnStyle: com.example.model.AppButtonStyleSettings,
    isHolding: Boolean = false,
    testTag: String,
    onClick: () -> Unit,
    onHoldStart: (() -> Unit)? = null,
    onHoldEnd: (() -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val primaryColor = if (btnStyle.isEnabled) btnStyle.resolvePrimaryColor(GlassmorfColors.AmethystViolet) else GlassmorfColors.AmethystViolet
    val glowColor = if (btnStyle.isEnabled) btnStyle.resolveGlowColor(GlassmorfColors.CrystalCyan) else GlassmorfColors.CrystalCyan
    val iconTint = when {
        isHolding -> GlassmorfColors.CrystalCyan
        btnStyle.isEnabled && btnStyle.useCustomTextColor -> Color(btnStyle.textColorHex)
        btnStyle.isEnabled && btnStyle.useCustomButtonColor -> primaryColor
        else -> Color(0xFFBAC5D6)
    }
    val borderStroke = if (btnStyle.isEnabled) {
        btnStyle.resolveBorderStroke(primaryFallback = GlassmorfColors.AmethystViolet, isOutlinedVariant = false)
    } else BorderStroke(1.dp, if (isHolding) GlassmorfColors.CrystalCyan else Color(0xFF39414F))

    Box(
        modifier = Modifier
            .size(36.dp)
            .springBounce(
                isCircle = isCircle,
                shape = buttonShape,
                shadowColor = glowColor,
                pressedScale = 0.88f,
                restingGlowAlpha = if (isHolding) 0.36f else 0.14f,
                pressedGlowAlpha = 0.45f,
                glowSpreadDp = 5.dp
            )
            .clip(buttonShape)
            .background(
                when {
                    isHolding -> SolidColor(GlassmorfColors.CrystalCyan.copy(alpha = 0.22f))
                    btnStyle.isEnabled -> SolidColor(primaryColor.copy(alpha = 0.16f))
                    else -> GlassmorfColors.OrbActiveBrush
                }
            )
            .then(
                if (borderStroke != null) {
                    Modifier.border(
                        width = (borderStroke.width * 0.7f).coerceIn(0.7.dp, 1.4.dp),
                        brush = borderStroke.brush,
                        shape = buttonShape
                    )
                } else Modifier
            )
            .then(
                if (onHoldStart != null && onHoldEnd != null) {
                    Modifier
                        .indication(interactionSource, ripple(bounded = true, color = iconTint))
                        .holdableTransportGesture(
                            onClick = onClick,
                            onHoldStart = onHoldStart,
                            onHoldEnd = onHoldEnd
                        )
                } else {
                    Modifier.clickable(
                        role = Role.Button,
                        interactionSource = interactionSource,
                        indication = ripple(bounded = true, color = iconTint),
                        onClick = onClick
                    )
                }
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(21.dp)
        )
    }
}

@Composable
fun GlassmorfSquareIconBadge(
    icon: ImageVector,
    contentDescription: String? = null,
    size: Dp = 50.dp,
    isHighlighted: Boolean = false,
    modifier: Modifier = Modifier
) {
    val badgeShape = RoundedCornerShape(15.dp)
    Box(
        modifier = modifier
            .size(size)
            .drawBehind {
                // Top-left white neumorphic backlight halo matching Now Playing obsidian hardware controls
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.72f),
                            Color(0xFFEDF2FA).copy(alpha = 0.25f),
                            Color.Transparent
                        ),
                        center = Offset(this.size.width * 0.20f, this.size.height * 0.20f),
                        radius = this.size.minDimension * 0.85f
                    ),
                    radius = this.size.minDimension * 0.85f,
                    center = Offset(this.size.width * 0.20f, this.size.height * 0.20f)
                )
            }
            .shadow(
                elevation = if (isHighlighted) 8.dp else 5.dp,
                shape = badgeShape,
                ambientColor = Color(0xFF1F2430),
                spotColor = Color(0xFF101318)
            )
            .clip(badgeShape)
            .background(GlassmorfColors.OrbActiveBrush)
            .drawBehind {
                // Subtle recessed inner rim matching the center hardware dial
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            (if (isHighlighted) GlassmorfColors.CrystalCyan else Color.White).copy(alpha = if (isHighlighted) 0.14f else 0.05f),
                            Color.Transparent
                        ),
                        center = Offset(this.size.width / 2f, this.size.height / 2f),
                        radius = this.size.minDimension * 0.45f
                    )
                )
            }
            .border(
                width = if (isHighlighted) 1.25.dp else 1.dp,
                brush = if (isHighlighted) {
                    GlassmorfColors.SpectrumHorizontal
                } else {
                    Brush.linearGradient(
                        listOf(
                            Color(0xFF474E5E).copy(alpha = 0.72f),
                            Color(0xFF1D222B),
                            Color(0xFF0D0F14)
                        )
                    )
                },
                shape = badgeShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isHighlighted) GlassmorfColors.CrystalCyan else Color(0xFFA6B2C4),
            modifier = Modifier.size(size * 0.46f)
        )
    }
}

@Composable
fun GlassmorfHierarchyCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    badgeLabel: String? = null,
    showCheckWhenSelected: Boolean = false,
    badgeSize: Dp = 50.dp,
    testTag: String = ""
) {
    val cardShape = RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .springBounce(
                shadowColor = GlassmorfColors.AmethystViolet,
                pressedScale = 0.97f,
                restingGlowAlpha = if (isSelected) 0.22f else 0.08f,
                pressedGlowAlpha = 0.48f,
                glowSpreadDp = 8.dp,
                cornerRadiusDp = 22.dp
            )
            .shadow(
                elevation = if (isSelected) 9.dp else 5.dp,
                shape = cardShape,
                ambientColor = Color.White.copy(alpha = 0.55f),
                spotColor = Color(0xFF3E4558).copy(alpha = 0.40f)
            )
            .clip(cardShape)
            .background(if (isSelected) GlassmorfColors.FrostedSelectedBrush else GlassmorfColors.FrostedCardBrush)
            .drawBehind {
                drawGlassCardBubbles(seed = title.hashCode(), isHighlighted = isSelected)
            }
            .border(
                width = if (isSelected) 1.35.dp else 1.dp,
                brush = if (isSelected) GlassmorfColors.SpectrumHorizontal else GlassmorfColors.FrostedBorderBrush,
                shape = cardShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassmorfSquareIconBadge(
                icon = icon,
                contentDescription = title,
                size = badgeSize,
                isHighlighted = isSelected
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        color = GlassmorfColors.InkPrimary,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!badgeLabel.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(GlassmorfColors.OrbActiveBrush)
                                .border(0.9.dp, GlassmorfColors.CrystalCyan.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = badgeLabel,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = GlassmorfColors.CrystalCyan
                            )
                        }
                    }
                }
                if (subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        color = GlassmorfColors.InkSecondary,
                        fontSize = 12.5.sp,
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
                        .background(GlassmorfColors.OrbActiveBrush)
                        .border(1.dp, GlassmorfColors.CrystalCyan.copy(alpha = 0.70f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = GlassmorfColors.CrystalCyan,
                        modifier = Modifier.size(15.dp)
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Open $title",
                    tint = GlassmorfColors.InkMuted,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
fun GlassmorfControlBox(
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = false,
    bubbleSeed: Int = 17,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val boxShape = RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.springBounce(
                        shadowColor = GlassmorfColors.AmethystViolet,
                        pressedScale = 0.97f,
                        restingGlowAlpha = if (isHighlighted) 0.20f else 0.10f,
                        pressedGlowAlpha = 0.46f,
                        glowSpreadDp = 7.dp,
                        cornerRadiusDp = 22.dp
                    )
                } else Modifier
            )
            .shadow(
                elevation = if (isHighlighted) 10.dp else 5.dp,
                shape = boxShape,
                ambientColor = GlassmorfColors.AmethystViolet.copy(alpha = 0.25f)
            )
            .clip(boxShape)
            .background(if (isHighlighted) GlassmorfColors.FrostedSelectedBrush else GlassmorfColors.FrostedCardBrush)
            .drawBehind {
                drawGlassCardBubbles(seed = bubbleSeed, isHighlighted = isHighlighted)
            }
            .border(
                width = if (isHighlighted) 1.4.dp else 1.dp,
                brush = if (isHighlighted) GlassmorfColors.SpectrumHorizontal else GlassmorfColors.FrostedBorderBrush,
                shape = boxShape
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        content()
    }
}

/**
 * Aurora Borealis starry night sky, crescent moon, pine forest shores & lake reflection fallback artwork
 * matching the reference Glassmorf album cover silhouette.
 */
@Composable
fun GlassmorfDreamscapeArtworkFallback(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 4f || h <= 4f) return@Canvas

        // Deep twilight sky gradient
        drawRect(
            brush = Brush.verticalGradient(
                0.0f to Color(0xFF171A4B),
                0.35f to Color(0xFF3C2976),
                0.58f to Color(0xFFB363B0),
                0.66f to Color(0xFF9357B4),
                1.0f to Color(0xFF231C56)
            )
        )

        // Glowing green-cyan & violet-magenta aurora curtains
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFF42F5BC).copy(alpha = 0.56f), Color(0xFF2BD6CF).copy(alpha = 0.20f), Color.Transparent),
                center = Offset(w * 0.78f, h * 0.28f),
                radius = w * 0.38f
            ),
            radius = w * 0.38f,
            center = Offset(w * 0.78f, h * 0.28f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFD65EFF).copy(alpha = 0.52f), Color(0xFF934CFF).copy(alpha = 0.22f), Color.Transparent),
                center = Offset(w * 0.26f, h * 0.26f),
                radius = w * 0.36f
            ),
            radius = w * 0.36f,
            center = Offset(w * 0.26f, h * 0.26f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFFF7CD1).copy(alpha = 0.46f), Color.Transparent),
                center = Offset(w * 0.50f, h * 0.58f),
                radius = w * 0.46f
            ),
            radius = w * 0.46f,
            center = Offset(w * 0.50f, h * 0.58f)
        )

        // Tiny twinkling stars
        listOf(
            Offset(w * 0.14f, h * 0.14f), Offset(w * 0.34f, h * 0.10f), Offset(w * 0.42f, h * 0.16f),
            Offset(w * 0.62f, h * 0.12f), Offset(w * 0.85f, h * 0.15f), Offset(w * 0.22f, h * 0.24f),
            Offset(w * 0.72f, h * 0.22f), Offset(w * 0.88f, h * 0.34f)
        ).forEachIndexed { idx, pt ->
            drawCircle(
                color = Color.White.copy(alpha = if (idx % 2 == 0) 0.85f else 0.58f),
                radius = if (idx % 3 == 0) 1.6.dp.toPx() else 1.1.dp.toPx(),
                center = pt
            )
        }

        // Glowing white crescent moon top-center
        val moonCenter = Offset(w * 0.50f, h * 0.22f)
        val moonR = w * 0.088f
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color.White.copy(alpha = 0.36f), Color.Transparent),
                center = moonCenter,
                radius = moonR * 2.1f
            ),
            radius = moonR * 2.1f,
            center = moonCenter
        )
        drawCircle(
            color = Color(0xFFF6F9FF),
            radius = moonR,
            center = moonCenter
        )
        drawCircle(
            color = Color(0xFF2B2261),
            radius = moonR * 0.88f,
            center = Offset(moonCenter.x + moonR * 0.35f, moonCenter.y - moonR * 0.18f)
        )

        // Distant layered horizon mountains
        val mountainPath = Path().apply {
            moveTo(0f, h * 0.66f)
            lineTo(w * 0.22f, h * 0.56f)
            lineTo(w * 0.44f, h * 0.62f)
            lineTo(w * 0.68f, h * 0.57f)
            lineTo(w * 0.88f, h * 0.55f)
            lineTo(w, h * 0.63f)
            lineTo(w, h * 0.67f)
            lineTo(0f, h * 0.67f)
            close()
        }
        drawPath(
            path = mountainPath,
            brush = Brush.verticalGradient(
                listOf(Color(0xFF3E2D73), Color(0xFF211C4A)),
                startY = h * 0.55f,
                endY = h * 0.67f
            )
        )

        // Dark pine tree bank silhouettes on left & right shores
        val forestPath = Path().apply {
            moveTo(0f, h * 0.67f)
            val peaks = listOf(
                0.04f to 0.50f, 0.09f to 0.56f, 0.14f to 0.48f, 0.19f to 0.58f,
                0.24f to 0.54f, 0.31f to 0.64f, 0.42f to 0.665f, 0.58f to 0.665f,
                0.69f to 0.63f, 0.77f to 0.55f, 0.83f to 0.59f, 0.88f to 0.48f,
                0.93f to 0.55f, 0.97f to 0.51f, 1.0f to 0.62f
            )
            peaks.forEach { (px, py) -> lineTo(w * px, h * py) }
            lineTo(w, h * 0.67f)
            close()
        }
        drawPath(path = forestPath, color = Color(0xFF14112E))

        // Shimmering lake reflection lower third
        drawRect(
            brush = Brush.verticalGradient(
                listOf(
                    Color(0xFFC372C8).copy(alpha = 0.52f),
                    Color(0xFF6948A4).copy(alpha = 0.78f),
                    Color(0xFF261E58)
                ),
                startY = h * 0.665f,
                endY = h
            ),
            topLeft = Offset(0f, h * 0.665f),
            size = Size(w, h * 0.335f)
        )
        drawLine(
            brush = Brush.verticalGradient(
                listOf(Color(0xFFFFD8F2).copy(alpha = 0.82f), Color(0xFF7BE8FF).copy(alpha = 0.44f), Color.Transparent),
                startY = h * 0.67f,
                endY = h * 0.98f
            ),
            start = Offset(w * 0.50f, h * 0.67f),
            end = Offset(w * 0.50f, h * 0.97f),
            strokeWidth = w * 0.18f
        )
    }
}
