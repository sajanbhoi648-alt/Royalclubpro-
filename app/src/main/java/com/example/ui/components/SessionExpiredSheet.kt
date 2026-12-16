package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.ui.theme.HomeActionGradient
import com.example.ui.theme.HomeBrandMid
import com.example.ui.theme.HomeInk
import com.example.ui.theme.HomeMutedInk
import com.example.ui.theme.HomeOutline
import com.example.ui.theme.HomePeachTop
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.i18n.tr

private val SessionSand = HomeBrandMid
private val SessionGlass = HomeOutline
private val SessionInk = HomeInk
private val SessionMuted = HomeMutedInk

private val SessionLoginGradient = HomeActionGradient

/**
 * Non-dismissible bottom sheet that tells the member the session ended.
 * A tap outside or the back button cannot close it; only LOGIN can.
 */
@Composable
fun SessionExpiredSheet(
    visible: Boolean,
    onLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!visible) return
    BackHandler(enabled = true) { /* stays open until LOGIN is pressed */ }

    Box(
        modifier = modifier
            .fillMaxSize()
            .zIndex(95f)
            .background(Color.Black.copy(alpha = 0.45f))
            .pointerInput(Unit) { detectTapGestures { /* swallow outside taps */ } }
            .testTag("session_expired_overlay"),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                .background(com.example.ui.theme.CardBackground)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 22.dp)
                .testTag("session_expired_sheet"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Soft pink glow with the looping hourglass.
            Box(
                modifier = Modifier
                    .size(132.dp)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                HomePeachTop,
                                HomePeachTop.copy(alpha = 0.55f),
                                Color.Transparent
                            )
                        ),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                HourglassAnimation(
                    modifier = Modifier.size(width = 54.dp, height = 72.dp)
                )
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = tr("Session expired"),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = MontserratFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp
                ),
                color = SessionInk,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = tr("Please Login Again"),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp
                ),
                color = SessionMuted,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(20.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(50))
                    .background(SessionLoginGradient)
                    .clickable(onClick = onLogin)
                    .testTag("session_expired_login_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tr("LOGIN"),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = MontserratFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        letterSpacing = 0.8.sp
                    ),
                    color = Color.White
                )
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

/**
 * Sand runs from the top bulb to the bottom bulb, then the glass turns
 * upside down and the loop starts again.
 */
@Composable
private fun HourglassAnimation(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "hourglass")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "hourglass_progress"
    )

    val fallWindow = 0.62f
    val flipWindow = 0.26f
    val flip = ((progress - fallWindow) / flipWindow).coerceIn(0f, 1f)
    val fall = (progress / fallWindow).coerceIn(0f, 1f)
    val rotation = flip * 180f

    Canvas(modifier = modifier.graphicsLayer { rotationZ = rotation }) {
        val w = size.width
        val h = size.height
        val stroke = 3.dp.toPx()
        val half = h * 0.5f

        val glassTop = Path().apply {
            moveTo(w * 0.14f, 0f)
            lineTo(w * 0.86f, 0f)
            lineTo(w * 0.5f, half)
            close()
        }
        val glassBottom = Path().apply {
            moveTo(w * 0.5f, half)
            lineTo(w * 0.86f, h)
            lineTo(w * 0.14f, h)
            close()
        }
        drawPath(glassTop, color = SessionGlass.copy(alpha = 0.22f))
        drawPath(glassBottom, color = SessionGlass.copy(alpha = 0.22f))
        drawPath(glassTop, color = SessionGlass, style = Stroke(width = stroke))
        drawPath(glassBottom, color = SessionGlass, style = Stroke(width = stroke))

        // Sand left in the top bulb.
        val topSandHeight = half * (1f - fall)
        if (topSandHeight > 1.5f) {
            val widthAtBottom = 0.36f * w * (1f - topSandHeight / half)
            val sandTop = Path().apply {
                moveTo(w * 0.14f, 0f)
                lineTo(w * 0.86f, 0f)
                lineTo(w * 0.5f + widthAtBottom, topSandHeight)
                lineTo(w * 0.5f - widthAtBottom, topSandHeight)
                close()
            }
            drawPath(sandTop, color = SessionSand)
        }

        // Sand gathered in the bottom bulb.
        val bottomSandHeight = half * fall
        if (bottomSandHeight > 1.5f) {
            val widthAtTop = 0.36f * w * fall
            val sandBottom = Path().apply {
                moveTo(w * 0.14f, h)
                lineTo(w * 0.86f, h)
                lineTo(w * 0.5f + widthAtTop, h - bottomSandHeight)
                lineTo(w * 0.5f - widthAtTop, h - bottomSandHeight)
                close()
            }
            drawPath(sandBottom, color = SessionSand)
        }

        // Thin falling stream while the sand is moving.
        if (fall > 0.02f && fall < 0.98f) {
            drawLine(
                color = SessionSand,
                start = Offset(w * 0.5f, half - 2f),
                end = Offset(w * 0.5f, h - bottomSandHeight),
                strokeWidth = 2.dp.toPx()
            )
        }
    }
}
