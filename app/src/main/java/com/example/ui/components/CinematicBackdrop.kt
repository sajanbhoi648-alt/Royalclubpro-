package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.BrightGold
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalThemeMode
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.delay
import com.example.ui.i18n.tr

/**
 * Ambient cinematic backdrop shared by the whole app.
 *
 * [CinematicVariant.DARK] is the high-contrast variant used by splash / login surfaces
 * (deep navy-violet-magenta wash, rotating light sweep, gold dust, vignette).
 * [CinematicVariant.LIGHT] is the subtle warm variant used behind content screens so the
 * canvas keeps a slow living gradient without hurting text contrast.
 */
enum class CinematicVariant { DARK, LIGHT }

private data class BackdropParticle(
    val xFraction: Float,
    val radius: Float,
    val speed: Float,
    val phase: Float
)

private fun backdropParticles(count: Int): List<BackdropParticle> = List(count) { index ->
    BackdropParticle(
        xFraction = ((index * 37) % 100) / 100f,
        radius = 1.1f + (index % 4) * 0.85f,
        speed = 0.32f + (index % 5) * 0.10f,
        phase = ((index * 53) % 100) / 100f
    )
}

private val darkBackdropBrush = Brush.verticalGradient(
    0.0f to Color(0xFF050814),
    0.30f to Color(0xFF0B1230),
    0.62f to Color(0xFF161244),
    0.86f to Color(0xFF261048),
    1.0f to Color(0xFF0A081C)
)

// Matches the home screen peach canvas.
private val lightBackdropBrush = Brush.verticalGradient(
    0.0f to Color(0xFFFBD9AF),
    0.5f to Color(0xFFF9CFA0),
    1.0f to Color(0xFFF7C38D)
)

@Composable
fun CinematicBackdrop(
    modifier: Modifier = Modifier,
    variant: CinematicVariant = CinematicVariant.DARK,
    particleCount: Int = 24,
    animated: Boolean = true
) {
    val transition = rememberInfiniteTransition(label = "cinematic_backdrop")
    // Keep the animations as State objects and read them only inside the draw
    // lambda, so a frame redraws the canvas and never recomposes the screen.
    val flowState = transition.animateFloat(
        initialValue = 0f,
        targetValue = if (animated) 1f else 0.001f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "backdrop_flow"
    )
    val breatheState = transition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "backdrop_breathe"
    )

    val particles = backdropParticles(particleCount)

    Canvas(modifier = modifier) {
        val flow = flowState.value
        val breathe = breatheState.value
        val isDark = variant == CinematicVariant.DARK
        val focus = Offset(size.width / 2f, size.height * 0.3f)

        drawRect(brush = if (isDark) darkBackdropBrush else lightBackdropBrush)

        if (isDark) {
            rotate(degrees = flow * 360f, pivot = focus) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        0.0f to Color.Transparent,
                        0.10f to Color.White.copy(alpha = 0.05f),
                        0.22f to Color.Transparent,
                        0.58f to Color.White.copy(alpha = 0.04f),
                        0.70f to Color.Transparent
                    ),
                    radius = size.maxDimension * 0.8f,
                    center = focus
                )
            }
        }

        drawCircle(
            brush = Brush.radialGradient(
                colors = if (isDark) {
                    listOf(
                        BrightGold.copy(alpha = 0.26f * breathe),
                        RoyalGold.copy(alpha = 0.09f),
                        Color.Transparent
                    )
                } else {
                    listOf(
                        BrightGold.copy(alpha = 0.22f * breathe),
                        Color.Transparent
                    )
                },
                center = focus,
                radius = size.minDimension * 0.5f
            ),
            radius = size.minDimension * 0.5f,
            center = focus
        )

        // Slow drifting secondary glow on the opposite corner for depth.
        val driftX = size.width * (0.78f + 0.06f * sin(breathe * PI.toFloat()))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    (if (isDark) Color(0xFFD9167A) else Color(0xFFFBE3C2)).copy(
                        alpha = if (isDark) 0.22f else 0.35f
                    ),
                    Color.Transparent
                ),
                center = Offset(driftX, size.height * 0.88f),
                radius = size.minDimension * 0.62f
            ),
            radius = size.minDimension * 0.62f,
            center = Offset(driftX, size.height * 0.88f)
        )

        particles.forEach { particle ->
            val progress = ((flow * particle.speed) + particle.phase) % 1f
            val y = size.height * (1.04f - progress * 1.12f)
            val drift = sin(progress * 5.5f * PI.toFloat()) * 11f * density
            val alpha = if (isDark) {
                (0.18f * (1f - progress)).coerceAtLeast(0.012f)
            } else {
                (0.09f * (1f - progress)).coerceAtLeast(0.007f)
            }
            drawCircle(
                color = (if (isDark) Color(0xFFFFE6B4) else Color(0xFFFFF1DC)).copy(alpha = alpha),
                radius = particle.radius * density,
                center = Offset(size.width * particle.xFraction + drift, y)
            )
        }

        drawRect(
            brush = Brush.radialGradient(
                colors = if (isDark) {
                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))
                } else {
                    listOf(Color.Transparent, Color(0xFFC98C1C).copy(alpha = 0.08f))
                },
                center = focus,
                radius = size.maxDimension * 0.95f
            )
        )
    }
}

/**
 * Drop-in replacement for a flat `background(Color)` call: paints the living cinematic canvas
 * (slow gradient drift, breathing brand glow, floating gold dust) behind any screen content.
 * Only the draw phase is invalidated per frame, so scrolling stays smooth.
 */
@Composable
fun Modifier.cinematicBackground(variant: CinematicVariant = CinematicVariant.LIGHT): Modifier {
    val transition = rememberInfiniteTransition(label = "cinematic_screen_canvas")
    val flowState = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 19000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "screen_canvas_flow"
    )
    val breatheState = transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "screen_canvas_breathe"
    )

    val isDark = variant == CinematicVariant.DARK || RoyalThemeMode.dark
    val dust = backdropParticles(14)

    return this.drawBehind {
        val flow = flowState.value
        val breathe = breatheState.value
        drawRect(brush = if (isDark) darkBackdropBrush else lightBackdropBrush)

        val wave = sin(flow * 2f * PI.toFloat())
        val glowCenter = Offset(
            size.width * (0.5f + 0.28f * wave),
            size.height * 0.16f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    (if (isDark) BrightGold else BrightGold).copy(
                        alpha = (if (isDark) 0.20f else 0.28f) * breathe
                    ),
                    Color.Transparent
                ),
                center = glowCenter,
                radius = size.minDimension * 0.65f
            ),
            radius = size.minDimension * 0.65f,
            center = glowCenter
        )

        val lowerGlow = Offset(
            size.width * (0.5f - 0.30f * wave),
            size.height * 0.94f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    (if (isDark) Color(0xFFD9167A) else Color(0xFFFBE3C2)).copy(
                        alpha = if (isDark) 0.16f else 0.40f
                    ),
                    Color.Transparent
                ),
                center = lowerGlow,
                radius = size.minDimension * 0.7f
            ),
            radius = size.minDimension * 0.7f,
            center = lowerGlow
        )

        dust.forEach { particle ->
            val progress = ((flow * particle.speed) + particle.phase) % 1f
            val y = size.height * (1.04f - progress * 1.12f)
            val drift = sin(progress * 5.5f * PI.toFloat()) * 9f * density
            drawCircle(
                color = (if (isDark) Color(0xFFFFE6B4) else Color(0xFFFFF1DC)).copy(
                    alpha = (if (isDark) 0.16f else 0.14f) * (1f - progress)
                ),
                radius = particle.radius * density,
                center = Offset(size.width * particle.xFraction + drift, y)
            )
        }
    }
}

/**
 * Shared dark cinematic bar painter: deep navy-indigo-violet glass, a slow diagonal
 * light sweep, a breathing gold glow and a gold-to-violet hairline.
 */
@Composable
private fun cinematicBarModifier(dark: Boolean, hairlineAtTop: Boolean): Modifier {
    if (!dark) return Modifier
    val transition = rememberInfiniteTransition(label = "cinematic_bar")
    val sweepState = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bar_sweep"
    )
    val glowState = transition.animateFloat(
        initialValue = 0.7f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar_glow"
    )
    return Modifier.drawBehind {
        val sweep = sweepState.value
        val glow = glowState.value
        drawRect(
            brush = Brush.verticalGradient(
                0.0f to Color(0xF20B1230),
                0.55f to Color(0xF2161244),
                1.0f to Color(0xF2241050)
            )
        )
        val glowCenter = Offset(size.width * 0.18f, size.height * 0.35f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(BrightGold.copy(alpha = 0.20f * glow), Color.Transparent),
                center = glowCenter,
                radius = size.width * 0.55f
            ),
            radius = size.width * 0.55f,
            center = glowCenter
        )
        val band = size.width * 0.42f
        val startX = -band + (size.width + band * 2f) * sweep
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(0xFFFFF4D6).copy(alpha = 0.13f),
                    Color(0xFFC4B5FD).copy(alpha = 0.08f),
                    Color.Transparent
                ),
                start = Offset(startX, 0f),
                end = Offset(startX + band, size.height)
            )
        )
        val hairline = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                BrightGold.copy(alpha = 0.65f),
                Color(0xFF8B5CF6).copy(alpha = 0.55f),
                Color.Transparent
            )
        )
        val hairlineY = if (hairlineAtTop) 0f else size.height - 1.dp.toPx()
        drawRect(
            brush = hairline,
            topLeft = Offset(0f, hairlineY),
            size = Size(size.width, 1.dp.toPx())
        )
    }
}

/** Dark-mode cinematic top bar. Light mode is left untouched. */
@Composable
fun Modifier.cinematicHeaderBar(dark: Boolean): Modifier = cinematicBarModifier(dark, hairlineAtTop = false)

/** Dark-mode cinematic bottom bar. Light mode is left untouched. */
@Composable
fun Modifier.cinematicBottomBar(dark: Boolean): Modifier = cinematicBarModifier(dark, hairlineAtTop = true)

/**
 * Smooth page-open animation: fades in while sliding up and easing scale from 0.985.
 * Runs once when the screen enters composition.
 */
@Composable
fun Modifier.pageReveal(
    slideDp: Int = 24,
    delayMillis: Int = 0,
    durationMillis: Int = 420
): Modifier {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (delayMillis > 0) delay(delayMillis.toLong())
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing)
        )
    }
    return this.graphicsLayer {
        val p = progress.value
        alpha = p
        translationY = (1f - p) * slideDp.dp.toPx()
        val scale = 0.985f + 0.015f * p
        scaleX = scale
        scaleY = scale
    }
}

/**
 * 3D-style crest medallion: layered rings, depth shading, perspective tilt and a moving
 * specular sheen across the logo. [intro] runs 0..1 for the entrance transition.
 */
@Composable
fun CinematicCrestMedallion(
    modifier: Modifier = Modifier,
    logoSize: Dp = 158.dp,
    intro: Float = 1f,
    breathe: Float = 1f,
    tilt: Float = 0f,
    shine: Float = 0f
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.graphicsLayer {
            val entranceScale = 0.84f + 0.16f * intro
            scaleX = entranceScale * breathe
            scaleY = entranceScale * breathe
            rotationY = tilt * 12f
            rotationX = tilt * -6f
            cameraDistance = 16f * density
            translationY = (1f - intro) * 64f
            alpha = intro
        }
    ) {
        Box(
            modifier = Modifier
                .size(logoSize + 40.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            BrightGold.copy(alpha = 0.28f),
                            RoyalGold.copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )

        Box(
            modifier = Modifier
                .size(logoSize)
                .clip(CircleShape)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_launcher_crest),
                contentDescription = tr("Royal Club Pro crest"),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )

            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(52.dp)
                    .graphicsLayer {
                        rotationZ = 18f
                        translationX = shine * 240.dp.toPx()
                    }
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.42f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        Box(
            modifier = Modifier
                .size(logoSize)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.16f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.16f)
                        )
                    )
                )
        )

        Box(
            modifier = Modifier
                .size(logoSize + 12.dp)
                .border(
                    width = 2.dp,
                    brush = Brush.sweepGradient(
                        listOf(
                            BrightGold.copy(alpha = 0.95f),
                            Color.White.copy(alpha = 0.35f),
                            RoyalGold.copy(alpha = 0.9f),
                            BrightGold.copy(alpha = 0.95f)
                        )
                    ),
                    shape = CircleShape
                )
        )

        Box(
            modifier = Modifier
                .size(logoSize + 26.dp)
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = 0.18f),
                    shape = CircleShape
                )
        )
    }
}
