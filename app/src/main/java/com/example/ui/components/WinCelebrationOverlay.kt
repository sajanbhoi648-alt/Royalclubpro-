package com.example.ui.components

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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.model.WinCelebration
import com.example.ui.i18n.tr
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.theme.InterFontFamily
import kotlin.math.sin
import kotlin.random.Random

private val WinGold = Color(0xFFFFD54F)
private val WinDeepGold = Color(0xFFC79A2E)
private val WinCardTop = Color(0xFF2A0F45)
private val WinCardBottom = Color(0xFF150A26)

private data class ConfettiPiece(
    val x: Float,
    val delay: Float,
    val speed: Float,
    val size: Float,
    val color: Color,
    val sway: Float,
    val rect: Boolean
)

private fun confettiPieces(): List<ConfettiPiece> {
    val random = Random(1907)
    val colors = listOf(
        WinGold,
        Color(0xFFFFE082),
        Color(0xFFFF8A65),
        Color(0xFF80DEEA),
        Color(0xFFF48FB1),
        Color(0xFFB39DDB)
    )
    return List(42) {
        ConfettiPiece(
            x = random.nextFloat(),
            delay = random.nextFloat(),
            speed = 0.7f + random.nextFloat() * 0.9f,
            size = 4f + random.nextFloat() * 7f,
            color = colors[random.nextInt(colors.size)],
            sway = random.nextFloat() * 2f * Math.PI.toFloat(),
            rect = random.nextBoolean()
        )
    }
}

/**
 * Full-screen congratulations popup for a winning bid. Gold card, falling
 * confetti and the exact amount that reached the wallet.
 */
@Composable
fun WinCelebrationOverlay(
    celebration: WinCelebration,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    ) {
        val motion = rememberInfiniteTransition(label = "win_motion")
        val confetti by motion.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(3800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "win_confetti"
        )
        val halo by motion.animateFloat(
            initialValue = 0.94f,
            targetValue = 1.16f,
            animationSpec = infiniteRepeatable(
                animation = tween(1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "win_halo"
        )

        val entrance = remember(celebration.id) { Animatable(0f) }
        LaunchedEffect(celebration.id) {
            entrance.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        val amount = remember(celebration.id) { Animatable(0f) }
        LaunchedEffect(celebration.id) {
            amount.animateTo(
                targetValue = celebration.winAmount.toFloat(),
                animationSpec = tween(1100, easing = FastOutSlowInEasing)
            )
        }

        val pieces = remember { confettiPieces() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .cinematicBackground(CinematicVariant.DARK)
                .testTag("win_celebration_popup"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                pieces.forEach { piece ->
                    val progress = ((confetti * piece.speed + piece.delay) % 1f)
                    val y = progress * (size.height + 80f) - 40f
                    val x = piece.x * size.width + sin(progress * 3f + piece.sway) * 26f
                    if (piece.rect) {
                        drawRect(
                            color = piece.color,
                            topLeft = Offset(x, y),
                            size = Size(piece.size, piece.size * 1.8f)
                        )
                    } else {
                        drawCircle(color = piece.color, radius = piece.size * 0.6f, center = Offset(x, y))
                    }
                }
            }

            Column(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .padding(horizontal = 22.dp)
                    .graphicsLayer {
                        scaleX = 0.7f + entrance.value * 0.3f
                        scaleY = 0.7f + entrance.value * 0.3f
                        alpha = entrance.value.coerceIn(0f, 1f)
                    }
                    .clip(RoundedCornerShape(28.dp))
                    .background(Brush.verticalGradient(listOf(WinCardTop, WinCardBottom)))
                    .border(
                        width = 1.6.dp,
                        brush = Brush.linearGradient(listOf(WinGold, WinDeepGold, WinGold)),
                        shape = RoundedCornerShape(28.dp)
                    )
                    .padding(horizontal = 22.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = tr("WINNER"),
                    style = androidx.compose.material3.MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 4.sp,
                        fontSize = 11.sp
                    ),
                    color = WinGold
                )

                Spacer(Modifier.height(14.dp))

                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size((86 * halo).dp)
                            .clip(CircleShape)
                            .background(WinGold.copy(alpha = 0.16f))
                    )
                    Box(
                        modifier = Modifier
                            .size(74.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(WinGold, Color(0xFFFFB300))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = Color(0xFF2A0F45),
                            modifier = Modifier.size(42.dp)
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                Text(
                    text = tr("CONGRATULATIONS!"),
                    style = androidx.compose.material3.MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = MontserratFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 24.sp,
                        letterSpacing = 0.6.sp
                    ),
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    text = tr("You Won"),
                    style = androidx.compose.material3.MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = InterFontFamily,
                        fontSize = 13.sp,
                        letterSpacing = 1.2.sp
                    ),
                    color = Color.White.copy(alpha = 0.72f)
                )

                Spacer(Modifier.height(8.dp))

                val shownAmount = amount.value.toDouble()
                val amountText = if (shownAmount <= 0.0) {
                    "₹0"
                } else {
                    celebration.copy(winAmount = shownAmount).amountDisplay
                }
                Text(
                    text = amountText,
                    style = androidx.compose.material3.MaterialTheme.typography.displaySmall.copy(
                        fontFamily = MontserratFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 40.sp
                    ),
                    color = WinGold
                )

                Spacer(Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(WinGold.copy(alpha = 0.22f))
                )

                Spacer(Modifier.height(16.dp))

                Text(
                    text = celebration.marketName.uppercase(),
                    style = androidx.compose.material3.MaterialTheme.typography.titleSmall.copy(
                        fontFamily = MontserratFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    ),
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                if (celebration.numbers.isNotBlank() || celebration.gameType.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (celebration.numbers.isNotBlank()) {
                            WinChip(celebration.numbers)
                        }
                        if (celebration.gameType.isNotBlank()) {
                            WinChip(celebration.gameType.split(" • ").joinToString(" • ") { tr(it) })
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                Text(
                    text = if (celebration.winCount > 1) {
                        tr("{0} of your bids won. The amount is added to your wallet.", celebration.winCount)
                    } else {
                        tr("Your winning amount is added to your wallet.")
                    },
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall.copy(
                        fontFamily = InterFontFamily,
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp
                    ),
                    color = Color.White.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(22.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.horizontalGradient(listOf(WinGold, Color(0xFFFFB300))))
                        .clickable(onClick = onDismiss)
                        .testTag("win_celebration_close"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tr("AWESOME"),
                        style = androidx.compose.material3.MaterialTheme.typography.titleSmall.copy(
                            fontFamily = MontserratFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 2.sp,
                            fontSize = 15.sp
                        ),
                        color = Color(0xFF2A0F45)
                    )
                }
            }
        }
    }
}

@Composable
private fun WinChip(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(WinGold.copy(alpha = 0.14f))
            .border(1.dp, WinGold.copy(alpha = 0.4f), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            style = androidx.compose.material3.MaterialTheme.typography.labelMedium.copy(
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            ),
            color = WinGold
        )
    }
}
