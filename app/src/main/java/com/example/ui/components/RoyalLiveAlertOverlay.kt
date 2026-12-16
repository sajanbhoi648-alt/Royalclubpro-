package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.LiveAlert
import com.example.domain.model.LiveAlertKind
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MontserratFontFamily
import kotlinx.coroutines.delay
import com.example.ui.i18n.tr
import com.example.ui.i18n.trServer

private val GlacierShape = RoundedCornerShape(22.dp)

// Frosted ice glass surface: cool translucent white/cyan over a deep slate base.
private val GlacierBrush = Brush.linearGradient(
    listOf(
        Color(0xE60B1230),
        Color(0xE6161244),
        Color(0xE6281050)
    )
)

private val GlacierEdgeBrush = Brush.linearGradient(
    listOf(
        Color(0x99F3D08A),
        Color(0x665B21B6),
        Color(0x99F3D08A)
    )
)

/**
 * Result digits pop in one after another, so the eye reads the split
 * (open patti, jodi, close patti) in order.
 */
@Composable
private fun GlacierDigits(message: String) {
    val parts = remember(message) {
        message.split("•", "-").map { it.trim() }.filter { it.isNotEmpty() }
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        parts.forEachIndexed { index, part ->
            var shown by remember(message, index) { mutableStateOf(false) }
            LaunchedEffect(message, index) {
                delay(80L + index * 90L)
                shown = true
            }
            val scale by animateFloatAsState(
                targetValue = if (shown) 1f else 0.6f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "digit_pop_$index"
            )
            val alpha by animateFloatAsState(
                targetValue = if (shown) 1f else 0f,
                animationSpec = tween(160),
                label = "digit_fade_$index"
            )
            Text(
                text = part,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = MontserratFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    letterSpacing = 0.8.sp
                ),
                color = Color.White,
                modifier = Modifier.graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    this.alpha = alpha
                }
            )
        }
    }
}

/** Cool accent per alert kind. */
private fun glacierAccent(kind: LiveAlertKind): Color = when (kind) {
    LiveAlertKind.RESULT -> Color(0xFFFFE082)
    LiveAlertKind.WIN -> Color(0xFFFFD54F)
    LiveAlertKind.ANNOUNCEMENT -> Color(0xFF7DD3FC)
    LiveAlertKind.NOTIFICATION -> Color(0xFFA5F3FC)
}

/**
 * Cinematic Glacier banner that drops in from the top edge of the app. It carries
 * the newest admin notice, announcement or declared result and leaves by itself.
 * Supports swipe-to-dismiss.
 */
@Composable
fun RoyalLiveAlertOverlay(
    alert: LiveAlert?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = remember(alert?.id) { Animatable(1f) }

    LaunchedEffect(alert?.id) {
        if (alert == null) return@LaunchedEffect
        progress.snapTo(1f)
        progress.animateTo(0f, animationSpec = tween(durationMillis = 6500, easing = LinearEasing))
        onDismiss()
    }

    AnimatedVisibility(
        visible = alert != null,
        enter = slideInVertically(
            initialOffsetY = { -it },
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        ) + fadeIn(tween(220, easing = FastOutSlowInEasing)) +
            scaleIn(
                initialScale = 0.94f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
            ),
        exit = slideOutVertically(
            targetOffsetY = { -it },
            animationSpec = tween(260, easing = FastOutSlowInEasing)
        ) + fadeOut(tween(200)),
        modifier = modifier
    ) {
        val current = alert ?: return@AnimatedVisibility
        GlacierAlertCard(alert = current, progress = progress.value, onDismiss = onDismiss)
    }
}

@Composable
private fun GlacierAlertCard(
    alert: LiveAlert,
    progress: Float,
    onDismiss: () -> Unit
) {
    val motion = rememberInfiniteTransition(label = "glacier_motion")
    val shimmer by motion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "glacier_shimmer"
    )
    val halo by motion.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glacier_halo"
    )

    val density = LocalDensity.current
    val sweepWidthPx = with(density) { 200.dp.toPx() }
    val sweepTravelPx = with(density) { 420.dp.toPx() }

    val accent = glacierAccent(alert.kind)

    var offsetX by remember { mutableFloatStateOf(0f) }
    val dismissThreshold = with(density) { 120.dp.toPx() }

    Surface(
        shape = GlacierShape,
        color = Color.Transparent,
        shadowElevation = 18.dp,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .offset(x = with(density) { offsetX.toDp() })
            .pointerInput(alert.id) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (kotlin.math.abs(offsetX) > dismissThreshold) onDismiss()
                        else offsetX = 0f
                    },
                    onDragCancel = { offsetX = 0f }
                ) { _, dragAmount ->
                    offsetX += dragAmount
                }
            }
            .testTag("live_alert_banner")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(GlacierShape)
                .background(GlacierBrush)
                .border(BorderStroke(1.2.dp, GlacierEdgeBrush), GlacierShape)
        ) {
            // frosted shimmer sweep
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        translationX = -sweepWidthPx + (shimmer * sweepTravelPx * 1.5f)
                    }
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.18f),
                                Color(0xFF7DD3FC).copy(alpha = 0.12f),
                                Color.Transparent
                            ),
                            startX = 0f,
                            endX = sweepWidthPx
                        )
                    )
            )

            // top edge ice highlight
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.55f),
                                Color(0xFF7DD3FC).copy(alpha = 0.6f),
                                Color.Transparent
                            )
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 10.dp, top = 14.dp, bottom = 12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size((38 * halo).dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.2f))
                    )
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(accent, accent.copy(alpha = 0.55f))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when (alert.kind) {
                                LiveAlertKind.RESULT -> Icons.Rounded.EmojiEvents
                                LiveAlertKind.WIN -> Icons.Rounded.EmojiEvents
                                LiveAlertKind.ANNOUNCEMENT -> Icons.Rounded.NotificationsActive
                                LiveAlertKind.NOTIFICATION -> Icons.Rounded.Campaign
                            },
                            contentDescription = null,
                            tint = Color(0xFF0B1E33),
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = trServer(alert.badge),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.4.sp,
                            fontSize = 10.sp
                        ),
                        color = accent
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = trServer(alert.title),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = MontserratFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            lineHeight = 19.sp
                        ),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (alert.message.isNotBlank()) {
                        Spacer(Modifier.height(3.dp))
                        if (alert.kind == LiveAlertKind.RESULT) {
                            GlacierDigits(message = alert.message)
                        } else {
                            Text(
                                text = trServer(alert.message),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.5.sp,
                                    lineHeight = 17.sp
                                ),
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.1f))
                        .clickable(onClick = onDismiss)
                        .testTag("live_alert_close"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = tr("Close alert"),
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // time bar
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .height(2.5.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF7DD3FC), accent, Color(0xFF7DD3FC))
                        )
                    )
            )
        }
    }
}
