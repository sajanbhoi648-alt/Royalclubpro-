package com.example.ui.screens.support

import com.example.ui.components.cinematicBackground

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.example.ui.i18n.tr
import com.example.ui.i18n.trServer
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.domain.model.SupportChatDraftAttachment
import com.example.domain.model.SupportChatMessage
import com.example.domain.model.SupportChatThread
import com.example.domain.model.TicketStatus
import com.example.ui.components.RoyalTextField
import com.example.ui.screens.dashboard.launchExternalUrl
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DarkBorderColor
import com.example.ui.theme.DarkCanvasColor
import com.example.ui.theme.DarkCardAlt
import com.example.ui.theme.DarkCardColor
import com.example.ui.theme.DarkDivider
import com.example.ui.theme.DarkInk
import com.example.ui.theme.DarkMutedInk
import com.example.ui.theme.LocalDarkMode
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.MainText as MainTextLight
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.theme.PrimaryPurple as PrimaryPurpleLight
import com.example.ui.theme.PurpleContainer as PurpleContainerLight
import com.example.ui.theme.RoyalButtonGradient
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SecondaryText as SecondaryTextLight
import com.example.ui.theme.SoftBackground as SoftBackgroundLight
import com.example.ui.theme.WarmDivider as WarmDividerLight
import com.example.ui.theme.WarmOutline as WarmOutlineLight
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val MainText: Color
    @Composable get() = if (LocalDarkMode.current) DarkInk else MainTextLight
private val SecondaryText: Color
    @Composable get() = if (LocalDarkMode.current) DarkMutedInk else SecondaryTextLight
private val SoftBackground: Color
    @Composable get() = if (LocalDarkMode.current) DarkCanvasColor else SoftBackgroundLight
private val WarmDivider: Color
    @Composable get() = if (LocalDarkMode.current) DarkDivider else WarmDividerLight
private val WarmOutline: Color
    @Composable get() = if (LocalDarkMode.current) DarkBorderColor else WarmOutlineLight
private val PrimaryPurple: Color
    @Composable get() = if (LocalDarkMode.current) Color(0xFF8B7CF6) else PrimaryPurpleLight
private val PurpleContainer: Color
    @Composable get() = if (LocalDarkMode.current) Color(0xFF2A2F55) else PurpleContainerLight
private val ChatCardBg: Color
    @Composable get() = if (LocalDarkMode.current) DarkCardColor else Color.White


private const val MAX_VOICE_FILE_BYTES = 6 * 1024 * 1024
private const val VOICE_BARS = 18

/**
 * Full chat screen. The member can write, send a photo or a video, pick an
 * audio file, or record a voice note inside the app.
 */
@Composable
fun SupportChatThreadScreen(
    chat: SupportChatThread,
    chatText: String,
    onChatTextChange: (String) -> Unit,
    pendingAttachment: SupportChatDraftAttachment?,
    onClearAttachment: () -> Unit,
    onVoiceRecorded: (SupportChatDraftAttachment) -> Unit,
    isSending: Boolean,
    onBack: () -> Unit,
    onAttach: (String) -> Unit,
    onSend: () -> Unit,
    onNewChat: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var showAttachMenu by remember { mutableStateOf(false) }
    var isRecording by remember { mutableStateOf(false) }
    var recordSeconds by remember { mutableIntStateOf(0) }
    var isPreparingVoice by remember { mutableStateOf(false) }
    var micGranted by remember { mutableStateOf(false) }
    val recorder = remember { VoiceNoteRecorder(context) }
    val closed = chat.status == TicketStatus.RESOLVED
    val canType = chatText.isNotBlank() || pendingAttachment != null
    val canSend = !closed && !isSending && canType && !isPreparingVoice

    fun showToast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) micGranted = true
        else showToast(tr("Allow microphone access to record a voice note."))
    }

    fun startVoiceNote() {
        if (isRecording) return
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            micPermission.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        showAttachMenu = false
        if (recorder.start()) {
            recordSeconds = 0
            isRecording = true
        } else {
            showToast(tr("Could not start the microphone. Close other apps that use it and try again."))
        }
    }

    fun finishVoiceNote() {
        val file = recorder.stop()
        isRecording = false
        if (file == null) {
            recordSeconds = 0
            showToast(tr("Voice note is too short. Record again."))
            return
        }
        isPreparingVoice = true
        scope.launch {
            val draft = withContext(Dispatchers.IO) { voiceAttachmentFromFile(file) }
            isPreparingVoice = false
            recordSeconds = 0
            if (draft == null) showToast(tr("Voice note is too large. Keep it under 6 MB."))
            else onVoiceRecorded(draft)
        }
    }

    fun cancelVoiceNote() {
        recorder.cancel()
        isRecording = false
        recordSeconds = 0
    }

    LaunchedEffect(micGranted) {
        if (micGranted) {
            micGranted = false
            startVoiceNote()
        }
    }

    LaunchedEffect(isRecording) {
        if (!isRecording) return@LaunchedEffect
        while (true) {
            delay(1000)
            recordSeconds += 1
        }
    }

    DisposableEffect(Unit) {
        onDispose { recorder.cancel() }
    }

    LaunchedEffect(chat.messages.size) {
        if (chat.messages.isNotEmpty()) {
            listState.animateScrollToItem(chat.messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (LocalDarkMode.current) Modifier.cinematicBackground()
                else Modifier.background(SoftBackground)
            )
            .statusBarsPadding()
            .imePadding()
            .testTag("screen_support_chat")
    ) {
        ChatHeader(
            chat = chat,
            closed = closed,
            onBack = onBack,
            onNewChat = onNewChat
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .chatWallpaper(LocalDarkMode.current)
        ) {
            if (chat.messages.isEmpty()) {
                ChatEmptyState()
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(chat.messages, key = { _, message -> message.id }) { index, message ->
                        val previousDay = if (index == 0) "" else chatDayLabel(chat.messages[index - 1].createdAt)
                        val day = chatDayLabel(message.createdAt)
                        if (day.isNotEmpty() && day != previousDay) {
                            DayChip(day)
                        }
                        ChatBubble(
                            message = message,
                            onOpenAttachment = { url ->
                                launchExternalUrl(context, url) {
                                    Toast.makeText(context, tr("No app can open this file."), Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    }
                    item { Spacer(Modifier.height(4.dp)) }
                }
            }
        }

        Surface(
            color = ChatCardBg,
            shadowElevation = 10.dp,
            modifier = Modifier.navigationBarsPadding()
        ) {
            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                pendingAttachment?.let { attachment ->
                    AttachmentPreviewCard(attachment = attachment, onRemove = onClearAttachment)
                    Spacer(Modifier.height(6.dp))
                }

                if (closed) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = tr("This chat is closed. Tap New to start a new chat."),
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onNewChat) {
                            Text(tr("New chat"), color = PrimaryPurple, fontWeight = FontWeight.Bold)
                        }
                    }
                } else if (isRecording) {
                    RecordingBar(
                        seconds = recordSeconds,
                        onCancel = { cancelVoiceNote() },
                        onSend = { finishVoiceNote() }
                    )
                } else {
                    if (showAttachMenu) {
                        AttachMenu(
                            onPhoto = { showAttachMenu = false; onAttach("IMAGE") },
                            onVideo = { showAttachMenu = false; onAttach("VIDEO") },
                            onAudioFile = { showAttachMenu = false; onAttach("AUDIO") },
                            onVoice = { startVoiceNote() }
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                    Row(verticalAlignment = Alignment.Bottom) {
                        IconButton(
                            onClick = { showAttachMenu = !showAttachMenu },
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("support_chat_attach")
                        ) {
                            Icon(
                                if (showAttachMenu) Icons.Rounded.Close else Icons.Rounded.Add,
                                contentDescription = tr("Add photo, video or voice"),
                                tint = PrimaryPurple
                            )
                        }
                        RoyalTextField(
                            value = chatText,
                            onValueChange = onChatTextChange,
                            label = "",
                            placeholder = tr("Message"),
                            singleLine = false,
                            minLines = 1,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("support_chat_input")
                        )
                        Spacer(Modifier.width(6.dp))
                        if (canType) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(if (canSend) RoyalButtonGradient else SolidColor(WarmOutline))
                                    .clickable(enabled = canSend, onClick = onSend)
                                    .testTag("support_chat_send_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = tr("Send"),
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(RoyalButtonGradient)
                                    .clickable(enabled = !isPreparingVoice, onClick = { startVoiceNote() })
                                    .testTag("support_chat_mic_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.Mic,
                                    contentDescription = tr("Record a voice note"),
                                    tint = Color.White,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatHeader(
    chat: SupportChatThread,
    closed: Boolean,
    onBack: () -> Unit,
    onNewChat: () -> Unit
) {
    Surface(color = ChatCardBg, shadowElevation = 3.dp) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.padding(horizontal = 4.dp)) {
                    com.example.ui.components.RoyalBackButton(onClick = onBack, testTag = "support_chat_back")
                }
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(RoyalButtonGradient),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Outlined.SupportAgent,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = tr("Royal Club Support"),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = MontserratFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MainText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = tr("Verified support"),
                            tint = RoyalGold,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (closed) SecondaryText else EmeraldSuccess)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (closed) tr("Chat closed") else tr("Online • replies in about 15 min"),
                            style = MaterialTheme.typography.labelSmall,
                            color = SecondaryText,
                            maxLines = 1
                        )
                    }
                }
                TextButton(onClick = onNewChat, modifier = Modifier.testTag("support_new_chat_from_thread")) {
                    Text(tr("New"), color = PrimaryPurple, fontWeight = FontWeight.Bold)
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SoftBackground)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = RoundedCornerShape(6.dp), color = GoldContainer) {
                    Text(
                        text = tr(chat.category.label),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = PrimaryPurple,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (chat.reason.isBlank()) tr("Support chat") else trServer(chat.reason),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MainText,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = chat.id,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = SecondaryText
                )
            }
        }
    }
}

@Composable
private fun ChatEmptyState() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(PurpleContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.SupportAgent, contentDescription = null, tint = PrimaryPurple, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = tr("Chat is ready"),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MainText
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = tr("Write your problem, send a screenshot, or hold the mic to record a voice note."),
            style = MaterialTheme.typography.bodySmall,
            color = SecondaryText
        )
    }
}

@Composable
private fun DayChip(day: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.Center
    ) {
        Surface(shape = RoundedCornerShape(8.dp), color = if (LocalDarkMode.current) DarkCardAlt else Color.White.copy(alpha = 0.92f), border = BorderStroke(1.dp, WarmOutline)) {
            Text(
                text = tr(day),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = SecondaryText,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun AttachmentPreviewCard(attachment: SupportChatDraftAttachment, onRemove: () -> Unit) {
    val label = when (attachment.kind) {
        "IMAGE" -> tr("Photo ready to send")
        "VIDEO" -> tr("Video ready to send")
        else -> tr("Voice note ready to send")
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = PurpleContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(ChatCardBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (attachment.kind) {
                        "IMAGE" -> Icons.Outlined.Image
                        "VIDEO" -> Icons.Outlined.Videocam
                        else -> Icons.Outlined.Mic
                    },
                    contentDescription = null,
                    tint = PrimaryPurple,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MainText
                )
                if (attachment.fileName.isNotBlank()) {
                    Text(
                        text = attachment.fileName,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = SecondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onRemove, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = tr("Remove attachment"), tint = SecondaryText)
            }
        }
    }
}

@Composable
private fun AttachMenu(
    onPhoto: () -> Unit,
    onVideo: () -> Unit,
    onAudioFile: () -> Unit,
    onVoice: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        AttachOption(tr("Photo"), Icons.Outlined.Image, onPhoto)
        AttachOption(tr("Video"), Icons.Outlined.Videocam, onVideo)
        AttachOption(tr("Voice"), Icons.Outlined.Mic, onVoice)
        AttachOption(tr("Audio file"), Icons.Outlined.Mic, onAudioFile)
    }
}

@Composable
private fun AttachOption(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(PurpleContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = PrimaryPurple, modifier = Modifier.size(21.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(tr(label), style = MaterialTheme.typography.labelSmall, color = MainText)
    }
}

@Composable
private fun RecordingBar(seconds: Int, onCancel: () -> Unit, onSend: () -> Unit) {
    val pulse = rememberInfiniteTransition(label = "recordPulse")
    val alpha by pulse.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "recordAlpha"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(Color(0xFFE53935).copy(alpha = alpha))
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tr("Recording {0}", " ${formatClock(seconds)}"),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MainText
            )
            Text(
                text = tr("Tap the tick to send"),
                style = MaterialTheme.typography.labelSmall,
                color = SecondaryText
            )
        }
        IconButton(onClick = onCancel, modifier = Modifier.testTag("support_chat_record_cancel")) {
            Icon(Icons.Rounded.Delete, contentDescription = tr("Cancel recording"), tint = SecondaryText)
        }
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(RoyalButtonGradient)
                .clickable(onClick = onSend)
                .testTag("support_chat_record_send"),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Check, contentDescription = tr("Send voice note"), tint = Color.White, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun ChatBubble(
    message: SupportChatMessage,
    onOpenAttachment: (String) -> Unit
) {
    val fromAdmin = message.isFromAdmin
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (fromAdmin) Arrangement.Start else Arrangement.End
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (fromAdmin) 4.dp else 16.dp,
                bottomEnd = if (fromAdmin) 16.dp else 4.dp
            ),
            color = if (fromAdmin) ChatCardBg else PrimaryPurple,
            border = if (fromAdmin) BorderStroke(1.dp, WarmDivider) else null,
            shadowElevation = if (fromAdmin) 1.dp else 2.dp,
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(if (fromAdmin) PurpleContainer else Color.White.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.SupportAgent,
                            contentDescription = null,
                            tint = if (fromAdmin) PrimaryPurple else Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (fromAdmin) message.senderName.ifBlank { tr("Support Team") } else tr("You"),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (fromAdmin) PrimaryPurple else Color.White.copy(alpha = 0.95f)
                    )
                    if (fromAdmin) {
                        Spacer(Modifier.width(3.dp))
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(11.dp))
                    }
                }
                if (message.body.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (fromAdmin) trServer(message.body) else message.body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (fromAdmin) MainText else Color.White
                    )
                }
                message.attachment?.let { attachment ->
                    Spacer(Modifier.height(6.dp))
                    val url = supportChatFileUrl(attachment.url)
                    when (attachment.kind) {
                        "IMAGE" -> AsyncImage(
                            model = url,
                            contentDescription = tr("Chat photo"),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(170.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onOpenAttachment(url) }
                        )
                        "VIDEO" -> Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (fromAdmin) SoftBackground else Color.White.copy(alpha = 0.16f))
                                .clickable { onOpenAttachment(url) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (fromAdmin) PurpleContainer else Color.White.copy(alpha = 0.3f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = if (fromAdmin) PrimaryPurple else Color.White)
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr("Video"),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (fromAdmin) MainText else Color.White
                                )
                                Text(
                                    text = tr("Tap to play"),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = if (fromAdmin) SecondaryText else Color.White.copy(alpha = 0.75f)
                                )
                            }
                        }
                        else -> VoiceNoteRow(
                            url = url,
                            fromAdmin = fromAdmin,
                            onOpenExternal = { onOpenAttachment(url) }
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = chatTimeLabel(message.createdAt),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = if (fromAdmin) SecondaryText else Color.White.copy(alpha = 0.8f)
                    )
                    if (!fromAdmin) {
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = tr("✓✓"),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = BrightGold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceNoteRow(url: String, fromAdmin: Boolean, onOpenExternal: () -> Unit) {
    val context = LocalContext.current
    var isPlaying by remember { mutableStateOf(false) }
    var isPreparing by remember { mutableStateOf(false) }
    var positionMs by remember { mutableIntStateOf(0) }
    var durationMs by remember { mutableIntStateOf(0) }
    var failed by remember { mutableStateOf(false) }
    val player = remember { MediaPlayer() }
    val progress = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f

    DisposableEffect(url) {
        onDispose {
            runCatching { player.reset() }
            runCatching { player.release() }
        }
    }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            positionMs = runCatching { player.currentPosition }.getOrDefault(0)
            delay(200)
        }
    }

    fun togglePlay() {
        if (isPlaying) {
            runCatching { player.pause() }
            isPlaying = false
            return
        }
        if (isPreparing) return
        isPreparing = true
        failed = false
        runCatching {
            player.reset()
            player.setAudioAttributes(
                android.media.AudioAttributes.Builder()
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            player.setDataSource(url)
            player.setOnPreparedListener { mp ->
                durationMs = mp.duration.coerceAtLeast(0)
                isPreparing = false
                mp.start()
                isPlaying = true
            }
            player.setOnCompletionListener {
                isPlaying = false
                positionMs = 0
                runCatching { it.seekTo(0) }
            }
            player.setOnErrorListener { _, _, _ ->
                isPreparing = false
                isPlaying = false
                failed = true
                Toast.makeText(context, tr("Could not play this voice note."), Toast.LENGTH_SHORT).show()
                true
            }
            player.prepareAsync()
        }.onFailure {
            isPreparing = false
            failed = true
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(if (fromAdmin) PrimaryPurple else Color.White.copy(alpha = 0.26f))
                .clickable { togglePlay() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) tr("Pause voice note") else tr("Play voice note"),
                tint = if (fromAdmin) Color.White else Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.height(26.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                repeat(VOICE_BARS) { index ->
                    val factor = voiceBarHeight(index)
                    val filled = index <= (progress * (VOICE_BARS - 1)).toInt()
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height((8 + factor * 16).dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(
                                when {
                                    fromAdmin && filled -> PrimaryPurple
                                    fromAdmin -> WarmOutline
                                    filled -> Color.White
                                    else -> Color.White.copy(alpha = 0.4f)
                                }
                            )
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (durationMs > 0) formatClock((positionMs / 1000)) + " / " + formatClock(durationMs / 1000)
                else if (isPreparing) tr("Loading…") else tr("Voice note"),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = if (fromAdmin) SecondaryText else Color.White.copy(alpha = 0.8f)
            )
        }
        TextButton(onClick = onOpenExternal) {
            Text(
                text = if (failed) tr("Open") else tr("Save"),
                style = MaterialTheme.typography.labelSmall,
                color = if (fromAdmin) PrimaryPurple else Color.White
            )
        }
    }
}

private fun Modifier.chatWallpaper(dark: Boolean): Modifier = drawBehind {
    val step = 26.dp.toPx()
    val radius = 1.4.dp.toPx()
    val color = if (dark) Color.White.copy(alpha = 0.05f) else PrimaryPurpleLight.copy(alpha = 0.06f)
    var y = step / 2
    while (y < size.height) {
        var x = step / 2
        while (x < size.width) {
            drawCircle(color = color, radius = radius, center = Offset(x, y))
            x += step
        }
        y += step
    }
}

private fun chatTimeLabel(raw: String): String {
    if (raw.isBlank()) return ""
    val time = raw.substringAfter("•").trim()
    return time.ifBlank { raw }
}

private fun chatDayLabel(raw: String): String {
    val date = raw.substringBefore("•").trim()
    if (date.isBlank()) return ""
    val format = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    val parsed = runCatching { format.parse(date) }.getOrNull() ?: return date
    val today = format.format(Date())
    val yesterday = format.format(Date(System.currentTimeMillis() - 24L * 60 * 60 * 1000))
    return when (format.format(parsed)) {
        today -> tr("Today")
        yesterday -> tr("Yesterday")
        else -> date
    }
}

private fun formatClock(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val minutes = safe / 60
    val seconds = safe % 60
    return "%d:%02d".format(Locale.US, minutes, seconds)
}

private fun voiceBarHeight(index: Int): Float {
    val pattern = floatArrayOf(0.3f, 0.55f, 0.85f, 0.45f, 0.7f, 1f, 0.4f, 0.65f, 0.25f, 0.8f, 0.5f, 0.7f, 0.35f, 0.9f, 0.55f, 0.75f, 0.4f, 0.6f)
    return pattern[index % pattern.size]
}

private fun voiceAttachmentFromFile(file: File): SupportChatDraftAttachment? {
    return runCatching {
        if (!file.exists()) return null
        val bytes = file.readBytes()
        if (bytes.isEmpty() || bytes.size > MAX_VOICE_FILE_BYTES) {
            file.delete()
            return null
        }
        val draft = SupportChatDraftAttachment(
            kind = "AUDIO",
            mime = "audio/mp4",
            fileName = "voice-note.m4a",
            dataBase64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
        )
        file.delete()
        draft
    }.getOrNull()
}

/** Records a voice note into the app cache and gives back the finished file. */
private class VoiceNoteRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var output: File? = null

    fun start(): Boolean {
        cancel()
        return runCatching {
            val dir = File(context.cacheDir, "support_voice").apply { mkdirs() }
            val file = File(dir, "voice_${System.currentTimeMillis()}.m4a")
            @Suppress("DEPRECATION")
            val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else MediaRecorder()
            rec.setAudioSource(MediaRecorder.AudioSource.MIC)
            rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            rec.setAudioEncodingBitRate(64_000)
            rec.setAudioSamplingRate(44_100)
            rec.setOutputFile(file.absolutePath)
            rec.prepare()
            rec.start()
            recorder = rec
            output = file
            true
        }.getOrElse {
            cancel()
            false
        }
    }

    fun stop(): File? {
        val rec = recorder ?: return null
        recorder = null
        val file = output
        output = null
        return runCatching {
            rec.stop()
            rec.release()
            file?.takeIf { it.length() > 0 }
        }.getOrElse {
            runCatching { rec.release() }
            file?.delete()
            null
        }
    }

    fun cancel() {
        val rec = recorder
        recorder = null
        output?.delete()
        output = null
        runCatching { rec?.stop() }
        runCatching { rec?.release() }
    }
}
