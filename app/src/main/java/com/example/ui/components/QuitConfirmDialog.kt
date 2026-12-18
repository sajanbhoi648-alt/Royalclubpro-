package com.example.ui.components

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.i18n.tr

private val QuitRed = Color(0xFFD40000)

/**
 * Quit pop-up shown when the phone back button is pressed on the home screen.
 * Red title strip, running icon, question, and two red buttons: NO and YES.
 */
@Composable
fun QuitConfirmDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    RoyalPopupDialogFrame(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 330.dp)
                .testTag("quit_confirm_dialog"),
            shape = RoundedCornerShape(16.dp),
            color = com.example.ui.theme.CardBackground,
            shadowElevation = 10.dp
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .background(QuitRed),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tr("Quit"),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1B2A4A)
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.DirectionsRun,
                        contentDescription = tr("Quit app"),
                        tint = QuitRed,
                        modifier = Modifier.size(64.dp)
                    )

                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = tr("Are you sure you want to quit?"),
                        fontSize = 15.sp,
                        color = com.example.ui.theme.MainText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        QuitChoiceButton(
                            text = tr("NO"),
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f).testTag("quit_no_button")
                        )
                        QuitChoiceButton(
                            text = tr("YES"),
                            onClick = onConfirm,
                            modifier = Modifier.weight(1f).testTag("quit_yes_button")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuitChoiceButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(44.dp)
            .background(QuitRed, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}
