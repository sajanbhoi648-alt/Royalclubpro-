package com.example.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.data.fcm.FcmSyncBridge
import com.example.domain.model.LiveAlert

/**
 * Shows the newest push as the in-app Glacier banner.
 * The push service emits here only while the app is open and the screen is on.
 */
@Composable
fun GlacierAlertHost(modifier: Modifier = Modifier) {
    var alert by remember { mutableStateOf<LiveAlert?>(null) }

    LaunchedEffect(Unit) {
        FcmSyncBridge.liveAlerts.collect { incoming ->
            alert = incoming
        }
    }

    RoyalLiveAlertOverlay(
        alert = alert,
        onDismiss = { alert = null },
        modifier = modifier.fillMaxWidth()
    )
}
