package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin

/**
 * Premium launch screen animation inspired by jetAudio:
 * - Pitch-black OLED background
 * - Flowing, luminous spectral rainbow soundwave ribbons across the center
 * - Glossy 3D metallic golden-amber musical emblem emerging with fluid depth and specular highlights
 * - Non-blocking: background song scanning and player initialization happen in parallel
 * - Tap anywhere to instantly dismiss/skip
 */
@Composable
fun LaunchAnimationScreen(
    modifier: Modifier = Modifier,
    onAnimationFinished: () -> Unit = {}
) {
    val coroutineScope = rememberCoroutineScope()

    // Animation progress states
    val entranceScale = remember { Animatable(0.55f) }
    val entranceAlpha = remember { Animatable(0.0f) }
    val ribbonUnfurl = remember { Animatable(0.0f) }
    val textAlpha = remember { Animatable(0.0f) }
    val exitAlpha = remember { Animatable(1.0f) }
    val exitScale = remember { Animatable(1.0f) }

    // Infinite breathing and wave motion
    val infiniteTransition = rememberInfiniteTransition(label = "launch_infinite")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f, // 2*PI
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    val ambientGlow by infiniteTransition.animateFloat(
        initialValue = 0.7f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambientGlow"
    )

    val glintPosition by infiniteTransition.animateFloat(
        initialValue = -0.3f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "glintPosition"
    )

    // Master launch orchestration
    LaunchedEffect(Unit) {
        // Step 1: Ribbon starts unfurling across the dark canvas
        launch {
            ribbonUnfurl.animateTo(
                targetValue = 1.0f,
                animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing)
            )
        }

        // Step 2: 3D Emblem emerges smoothly
        launch {
            delay(150)
            entranceAlpha.animateTo(
                targetValue = 1.0f,
                animationSpec = tween(durationMillis = 550, easing = LinearEasing)
            )
        }
        launch {
            delay(150)
            entranceScale.animateTo(
                targetValue = 1.05f,
                animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
            )
            entranceScale.animateTo(
                targetValue = 1.0f,
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
            )
        }

        // Step 3: Typography reveals
        launch {
            delay(500)
            textAlpha.animateTo(
                targetValue = 1.0f,
                animationSpec = tween(durationMillis = 450, easing = LinearEasing)
            )
        }

        // Display window (total ~2.1 seconds)
        delay(2100)

        // Step 4: Graceful exit transition into MainScreen
        launch {
            exitScale.animateTo(
                targetValue = 1.12f,
                animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing)
            )
        }
        exitAlpha.animateTo(
            targetValue = 0.0f,
            animationSpec = tween(durationMillis = 320, easing = LinearEasing)
        )
        onAnimationFinished()
    }

    val dismissAction: () -> Unit = {
        coroutineScope.launch {
            exitAlpha.animateTo(0.0f, tween(durationMillis = 180, easing = LinearEasing))
            onAnimationFinished()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black) // True pitch-black OLED background
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = dismissAction
            )
            .alpha(exitAlpha.value)
            .scale(exitScale.value)
            .testTag("launch_animation_screen"),
        contentAlignment = Alignment.Center
    ) {
        // 1. Full-screen Rainbow Wave Ribbon (Passing horizontally behind the emblem)
        RainbowWaveRibbonCanvas(
            modifier = Modifier.fillMaxSize(),
            wavePhase = wavePhase,
            unfurlProgress = ribbonUnfurl.value,
            ambientGlow = ambientGlow
        )

        // 2. Central 3D Glossy Emblem & Brand Details
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .scale(entranceScale.value)
                .alpha(entranceAlpha.value)
        ) {
            // 3D Glossy Emblem from screenshot
            Box(
                modifier = Modifier
                    .size(240.dp)
                    .testTag("launch_logo_emblem"),
                contentAlignment = Alignment.Center
            ) {
                // Soft golden ambient glow behind the 3D logo
                Canvas(modifier = Modifier.size(220.dp)) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFF9800).copy(alpha = 0.38f * ambientGlow),
                                Color(0xFFE65100).copy(alpha = 0.20f * ambientGlow),
                                Color.Transparent
                            ),
                            center = center,
                            radius = size.minDimension * 0.52f
                        ),
                        radius = size.minDimension * 0.52f
                    )
                }

                // The 3D Glossy Emblem (outer swirl + inner glossy drop)
                JetAudioGlossyLogoCanvas(
                    modifier = Modifier.size(190.dp),
                    glintProgress = glintPosition,
                    ambientGlow = ambientGlow
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            // App Brand Name & Tagline
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.alpha(textAlpha.value)
            ) {
                Text(
                    text = "NAASIR MUSIC",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = 5.sp,
                        fontSize = 24.sp
                    ),
                    color = Color.White
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFF9800))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "HI-RES AUDIO ENGINE",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 3.sp,
                            fontSize = 11.sp
                        ),
                        color = Color(0xFFFFB74D)
                    )
                }
            }
        }

        // Subtle skip indicator hint at bottom
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 36.dp)
                .alpha(textAlpha.value * 0.45f)
        ) {
            Text(
                text = "Tap to skip",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 12.sp,
                letterSpacing = 1.sp
            )
        }
    }
}

/**
 * Draws the signature sweeping rainbow soundwave ribbon across the screen:
 * - Fluid S-curve traversing from bottom-left behind the center to top-right
 * - Stratified glowing rainbow spectrum: Red, Orange, Gold, Emerald Green, Cyan, Blue, Violet
 * - Animated phase shift for living fluidity
 */
@Composable
private fun RainbowWaveRibbonCanvas(
    modifier: Modifier = Modifier,
    wavePhase: Float,
    unfurlProgress: Float,
    ambientGlow: Float
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val centerY = h * 0.505f

        if (unfurlProgress <= 0.01f) return@Canvas

        // Dynamic horizontal spread based on entrance animation
        val visibleWidth = w * unfurlProgress
        val startX = (w - visibleWidth) / 2f
        val endX = startX + visibleWidth

        // Layers of the rainbow ribbon:
        // Top to bottom bands in the curved wave
        val bands = listOf(
            // Color, vertical offset, stroke width, alpha
            RibbonBand(Color(0xFFE53935), -22f, 18f, 0.55f), // Red / Crimson
            RibbonBand(Color(0xFFFF6D00), -11f, 16f, 0.65f), // Vibrant Orange
            RibbonBand(Color(0xFFFFB300), 0f, 16f, 0.75f),   // Golden Amber
            RibbonBand(Color(0xFF00E676), 11f, 15f, 0.65f),  // Emerald / Lime Green
            RibbonBand(Color(0xFF00E5FF), 22f, 16f, 0.60f),  // Electric Cyan
            RibbonBand(Color(0xFF2979FF), 33f, 18f, 0.50f),  // Royal Blue
            RibbonBand(Color(0xFFAA00FF), 44f, 20f, 0.40f)   // Purple / Violet
        )

        // Draw soft ambient under-glow for the ribbon
        val ribbonPath = buildRibbonWavePath(
            startX = startX,
            endX = endX,
            centerY = centerY,
            w = w,
            offsetY = 10f,
            wavePhase = wavePhase
        )

        drawPath(
            path = ribbonPath,
            color = Color(0xFFFF9800).copy(alpha = 0.15f * ambientGlow * unfurlProgress),
            style = Stroke(width = 65f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Draw individual spectral rainbow bands
        for (band in bands) {
            val path = buildRibbonWavePath(
                startX = startX,
                endX = endX,
                centerY = centerY,
                w = w,
                offsetY = band.offsetY,
                wavePhase = wavePhase
            )

            // Dynamic gradient along the wave
            val gradient = Brush.linearGradient(
                colors = listOf(
                    band.color.copy(alpha = 0f),
                    band.color.copy(alpha = band.alpha * ambientGlow),
                    band.color.copy(alpha = band.alpha * ambientGlow * 1.1f),
                    band.color.copy(alpha = band.alpha * ambientGlow),
                    band.color.copy(alpha = 0f)
                ),
                start = Offset(startX, centerY),
                end = Offset(endX, centerY)
            )

            drawPath(
                path = path,
                brush = gradient,
                style = Stroke(
                    width = band.strokeWidth,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}

private data class RibbonBand(
    val color: Color,
    val offsetY: Float,
    val strokeWidth: Float,
    val alpha: Float
)

/**
 * Computes a smooth sweeping Bézier wave path mimicking the JetAudio screenshot:
 * Gently ascending from lower-left, curving across the center, and drifting to upper-right.
 */
private fun buildRibbonWavePath(
    startX: Float,
    endX: Float,
    centerY: Float,
    w: Float,
    offsetY: Float,
    wavePhase: Float
): Path {
    val path = Path()

    // Control wave undulations with smooth sine calculation
    val waveOffset = (sin(wavePhase.toDouble()) * 12.0).toFloat()

    // Start point at left
    val p0X = startX
    val p0Y = centerY + 70f + offsetY + waveOffset

    // Center point behind logo
    val p1X = w * 0.48f
    val p1Y = centerY - 15f + offsetY

    // End point at right
    val p2X = endX
    val p2Y = centerY - 65f + offsetY - waveOffset

    path.moveTo(p0X, p0Y)

    // First curve: lower-left into center
    path.cubicTo(
        w * 0.22f, centerY + 55f + offsetY,
        w * 0.35f, centerY + 10f + offsetY,
        p1X, p1Y
    )

    // Second curve: center through upper-right
    path.cubicTo(
        w * 0.62f, centerY - 40f + offsetY,
        w * 0.78f, centerY - 60f + offsetY,
        p2X, p2Y
    )

    return path
}

/**
 * 3D Metallic Glossy Emblem accurately replicating the JetAudio / Naasir launch icon:
 * - Outer 3D curved swirl/ear loop with warm burnt amber & golden gradients
 * - Inner glossy 3D bead/egg with radial volumetric specular highlight
 * - Outer specular rim reflections that create a rich physical sense of depth
 */
@Composable
private fun JetAudioGlossyLogoCanvas(
    modifier: Modifier = Modifier,
    glintProgress: Float,
    ambientGlow: Float
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Normalize to canonical 300x300 space
        val scaleFactor = w / 300f
        scale(scaleFactor, pivot = Offset.Zero) {

            // Center of canvas in canonical coordinates
            val cx = 150f
            val cy = 150f

            // -------------------------------------------------------------
            // LAYER 1: Drop Shadow for realistic elevation off the canvas
            // -------------------------------------------------------------
            val shadowPath = Path().apply {
                moveTo(110f, 185f)
                cubicTo(85f, 155f, 95f, 110f, 130f, 90f)
                cubicTo(168f, 70f, 215f, 85f, 225f, 130f)
                cubicTo(232f, 160f, 210f, 185f, 180f, 180f)
                cubicTo(160f, 175f, 150f, 155f, 165f, 140f)
                cubicTo(180f, 128f, 195f, 135f, 192f, 150f)
                cubicTo(185f, 165f, 165f, 165f, 155f, 155f)
                close()
            }
            drawPath(
                path = shadowPath,
                color = Color.Black.copy(alpha = 0.6f),
                style = Stroke(width = 38f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // -------------------------------------------------------------
            // LAYER 2: Outer Curved 3D Swirl / Ear Loop
            // Sweeps in a smooth clockwise spiral with rich golden-amber tones
            // -------------------------------------------------------------
            val outerSwirlPath = Path().apply {
                // Outer perimeter curve
                moveTo(102f, 182f)
                cubicTo(78f, 145f, 92f, 95f, 135f, 75f)
                cubicTo(180f, 55f, 228f, 75f, 238f, 125f)
                cubicTo(246f, 165f, 218f, 198f, 178f, 195f)
                cubicTo(155f, 192f, 140f, 178f, 145f, 162f)
                cubicTo(150f, 148f, 165f, 145f, 180f, 152f)
                cubicTo(195f, 160f, 202f, 150f, 200f, 135f)
                cubicTo(195f, 105f, 165f, 92f, 138f, 105f)
                cubicTo(112f, 118f, 105f, 148f, 120f, 175f)
                close()
            }

            // Rich multi-stop 3D amber/gold gradient
            val outerSwirlGradient = Brush.linearGradient(
                colors = listOf(
                    Color(0xFF78350F), // Deep Burnt Umber
                    Color(0xFFD97706), // Warm Amber
                    Color(0xFFF59E0B), // Vibrant Gold
                    Color(0xFFFBBF24), // Bright Golden Yellow
                    Color(0xFFEA580C), // Tangy Warm Orange
                    Color(0xFF9A3412)  // Deep Rust
                ),
                start = Offset(80f, 180f),
                end = Offset(240f, 80f)
            )

            drawPath(
                path = outerSwirlPath,
                brush = outerSwirlGradient
            )

            // -------------------------------------------------------------
            // LAYER 3: 3D Outer Rim Gloss & Specular Crest
            // Highlight along the top curve providing realistic reflection
            // -------------------------------------------------------------
            val rimHighlightPath = Path().apply {
                moveTo(112f, 160f)
                cubicTo(95f, 135f, 105f, 98f, 140f, 82f)
                cubicTo(175f, 65f, 218f, 82f, 228f, 120f)
                cubicTo(232f, 138f, 226f, 160f, 210f, 175f)
            }

            drawPath(
                path = rimHighlightPath,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.15f),
                        Color.White.copy(alpha = 0.85f * ambientGlow),
                        Color.White.copy(alpha = 0.40f)
                    ),
                    start = Offset(110f, 150f),
                    end = Offset(230f, 120f)
                ),
                style = Stroke(width = 5.5f, cap = StrokeCap.Round)
            )

            // Secondary softer highlight line on inner ridge
            val innerRidgePath = Path().apply {
                moveTo(148f, 110f)
                cubicTo(168f, 100f, 190f, 110f, 195f, 132f)
            }
            drawPath(
                path = innerRidgePath,
                color = Color(0xFFFEF3C7).copy(alpha = 0.65f),
                style = Stroke(width = 3.5f, cap = StrokeCap.Round)
            )

            // -------------------------------------------------------------
            // LAYER 4: The Central Inner Glossy Bead / Pebble
            // Positioned tilted inside the swirl as seen in the screenshot
            // -------------------------------------------------------------
            val beadCenterX = 138f
            val beadCenterY = 162f
            val beadRadiusX = 26f
            val beadRadiusY = 18f
            val beadRotation = -28f // Tilted ~28 degrees

            rotate(degrees = beadRotation, pivot = Offset(beadCenterX, beadCenterY)) {
                // Bead shadow underneath
                drawOval(
                    color = Color.Black.copy(alpha = 0.45f),
                    topLeft = Offset(beadCenterX - beadRadiusX - 2f, beadCenterY - beadRadiusY + 3f),
                    size = Size(beadRadiusX * 2f + 4f, beadRadiusY * 2f + 2f)
                )

                // Bead volumetric base body
                val beadGradient = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFDE68A), // Highlight top-left
                        Color(0xFFF59E0B), // Golden amber
                        Color(0xFFD97706), // Deep warm orange
                        Color(0xFF78350F)  // Dark shadow bottom-right
                    ),
                    center = Offset(beadCenterX - 8f, beadCenterY - 6f),
                    radius = beadRadiusX * 1.5f
                )

                drawOval(
                    brush = beadGradient,
                    topLeft = Offset(beadCenterX - beadRadiusX, beadCenterY - beadRadiusY),
                    size = Size(beadRadiusX * 2f, beadRadiusY * 2f)
                )

                // Specular shiny glare hotspot at top-left of bead
                drawOval(
                    color = Color.White.copy(alpha = 0.85f * ambientGlow),
                    topLeft = Offset(beadCenterX - 14f, beadCenterY - 11f),
                    size = Size(14f, 8f)
                )
            }

            // -------------------------------------------------------------
            // LAYER 5: Animated Specular Sweep Glint
            // Moves smoothly across the top crest of the logo
            // -------------------------------------------------------------
            if (glintProgress in 0.0f..1.0f) {
                val glintX = 100f + glintProgress * 130f
                val glintY = 140f - (sin(glintProgress * Math.PI).toFloat() * 65f)

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.9f),
                            Color(0xFFFFF9C4).copy(alpha = 0.4f),
                            Color.Transparent
                        ),
                        center = Offset(glintX, glintY),
                        radius = 22f
                    ),
                    center = Offset(glintX, glintY),
                    radius = 22f
                )
            }
        }
    }
}
