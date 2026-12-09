package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.LiveAlert
import com.example.domain.model.LiveAlertKind
import com.example.ui.theme.BrightGold
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.theme.RoyalGold
import kotlinx.coroutines.delay

private val LiveAlertShape = RoundedCornerShape(20.dp)

private val LiveAlertBrush = Brush.linearGradient(
    listOf(
        Color(0xFF150B2C),
        Color(0xFF2E1148),
        Color(0xFF3D1233)
    )
)

/**
 * Cinematic banner that drops in from the top edge of the app. It carries the
 * newest admin notice, announcement or declared result and leaves by itself.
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
        progress.animateTo(0f, animationSpec = tween(durationMillis = 6200, easing = LinearEasing))
        onDismiss()
    }

    AnimatedVisibility(
        visible = alert != null,
        enter = slideInVertically(
            initialOffsetY = { -it },
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        ) + fadeIn(tween(200, easing = FastOutSlowInEasing)) +
            scaleIn(
                initialScale = 0.92f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
            ),
        exit = slideOutVertically(
            targetOffsetY = { -it },
            animationSpec = tween(240, easing = FastOutSlowInEasing)
        ) + fadeOut(tween(200)),
        modifier = modifier
    ) {
        val current = alert ?: return@AnimatedVisibility
        LiveAlertCard(alert = current, progress = progress.value, onDismiss = onDismiss)
    }
}

@Composable
private fun LiveAlertCard(
    alert: LiveAlert,
    progress: Float,
    onDismiss: () -> Unit
) {
    val motion = rememberInfiniteTransition(label = "live_alert_motion")
    val shimmer by motion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "live_alert_shimmer"
    )
    val halo by motion.animateFloat(
        initialValue = 0.86f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "live_alert_halo"
    )

    val density = LocalDensity.current
    val sweepWidthPx = with(density) { 220.dp.toPx() }
    val sweepTravelPx = with(density) { 460.dp.toPx() }

    val accent = when (alert.kind) {
        LiveAlertKind.RESULT -> Color(0xFFFFD166)
        LiveAlertKind.ANNOUNCEMENT -> Color(0xFF8FD8FF)
        LiveAlertKind.NOTIFICATION -> BrightGold
    }

    Surface(
        shape = LiveAlertShape,
        color = Color.Transparent,
        shadowElevation = 22.dp,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("live_alert_banner")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(LiveAlertShape)
                .background(LiveAlertBrush)
                .border(BorderStroke(1.2.dp, RoyalGold.copy(alpha = 0.65f)), LiveAlertShape)
        ) {
            // light sweep across the card
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        translationX = -sweepWidthPx + (shimmer * sweepTravelPx * 1.6f)
                    }
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.16f),
                                Color.Transparent
                            ),
                            startX = 0f,
                            endX = sweepWidthPx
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
                            .size((36 * halo).dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.18f))
                    )
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(accent, accent.copy(alpha = 0.6f))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when (alert.kind) {
                                LiveAlertKind.RESULT -> Icons.Rounded.EmojiEvents
                                LiveAlertKind.ANNOUNCEMENT -> Icons.Rounded.NotificationsActive
                                LiveAlertKind.NOTIFICATION -> Icons.Rounded.Campaign
                            },
                            contentDescription = null,
                            tint = Color(0xFF1A0B2E),
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = alert.badge,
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
                        text = alert.title,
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
                        Text(
                            text = alert.message,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = InterFontFamily,
                                fontSize = 12.5.sp,
                                lineHeight = 17.sp
                            ),
                            color = Color.White.copy(alpha = 0.82f),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable(onClick = onDismiss)
                        .testTag("live_alert_close"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close alert",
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
                            listOf(RoyalGold, accent, RoyalGold)
                        )
                    )
            )
        }
    }
}
