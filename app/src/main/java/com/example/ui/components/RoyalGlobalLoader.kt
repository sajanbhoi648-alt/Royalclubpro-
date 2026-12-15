package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.ui.theme.HomePlayEnd
import com.example.ui.theme.HomePlayStart

/**
 * One loader for the whole app: a light scrim with a single round spinning
 * gradient ring. It has no box, no text and blocks every tap while data loads.
 * The page behind it is blurred by the host.
 */
@Composable
fun RoyalGlobalLoader(
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    if (!visible) return

    val transition = rememberInfiniteTransition(label = "global_loader")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "global_loader_angle"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .zIndex(90f)
            .background(Color.Black.copy(alpha = 0.18f))
            .pointerInput(Unit) { detectTapGestures { } }
            .testTag("global_loader"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(68.dp)
                .graphicsLayer { rotationZ = angle }
        ) {
            val strokeWidth = 6.dp.toPx()
            val inset = strokeWidth / 2f
            val ringSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            // Soft full circle behind the moving arc for a clean round track.
            drawArc(
                color = Color.White.copy(alpha = 0.45f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = ringSize,
                style = Stroke(width = strokeWidth)
            )
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        HomePlayStart,
                        HomePlayEnd,
                        HomePlayEnd,
                        HomePlayStart
                    )
                ),
                startAngle = 0f,
                sweepAngle = 280f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = ringSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
    }
}
