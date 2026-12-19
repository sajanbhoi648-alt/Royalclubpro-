package com.example.ui.screens.support

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.domain.model.SupportChatDraftAttachment
import com.example.domain.model.SupportChatMessage
import com.example.domain.model.SupportChatThread
import com.example.domain.model.TicketStatus
import com.example.ui.i18n.tr
import com.example.ui.i18n.trServer
import com.example.ui.screens.dashboard.launchExternalUrl
import com.example.ui.theme.LocalDarkMode
import com.example.ui.theme.MontserratFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import kotlin.coroutines.resume
import java.util.Date
import java.util.Locale

private const val MAX_VOICE_FILE_BYTES = 6 * 1024 * 1024
private const val VOICE_BARS = 18

private val SupportOrange = Color(0xFFF5A300)
private val SupportGold = Color(0xFFE0A526)
private val OutgoingBubble = Color(0xFFF2B544)
private val OutgoingInk = Color(0xFF3B2A08)
private val OnlineGreen = Color(0xFF19A64A)
private val WallpaperCream = Color(0xFFF8F1E5)
private val DoodleLine = Color(0xFFECDCC4)
private val DisabledSaveBg = Color(0xFFF7E8D6)
private val DisabledSaveInk = Color(0xFF9B7B4C)

private data class RatingOption(val value: Int, val emoji: String, val label: String)

private val ratingOptions = listOf(
    RatingOption(1, "\uD83D\uDE21", "Very Poor"),
    RatingOption(2, "\uD83D\uDE20", "Poor"),
    RatingOption(3, "\uD83D\uDE10", "Average"),
    RatingOption(4, "\uD83D\uDE0A", "Satisfied"),
    RatingOption(5, "\uD83E\uDD29", "Happy")
)

/**
 * Chat thread in the style of the reference screen: white header with an agent avatar,
 * cream doodle wallpaper, incoming white bubbles and a golden outgoing bubble.
 * End Chat closes the thread and opens the rating bottom sheet.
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
    onNewChat: () -> Unit,
    onEndChat: () -> Unit = {},
    onSubmitRating: (Int) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dark = LocalDarkMode.current
    val listState = rememberLazyListState()
    var showAttachMenu by remember { mutableStateOf(false) }
    var showEmojiPicker by remember { mutableStateOf(false) }
    var isRecording by remember { mutableStateOf(false) }
    var recordSeconds by remember { mutableIntStateOf(0) }
    var isPreparingVoice by remember { mutableStateOf(false) }
    var micGranted by remember { mutableStateOf(false) }
    var showRatingSheet by remember { mutableStateOf(false) }
    var selectedRating by remember { mutableStateOf<Int?>(null) }
    var isSavingRating by remember { mutableStateOf(false) }
    val recorder = remember { VoiceNoteRecorder(context) }
    val closed = chat.status == TicketStatus.RESOLVED
    val canType = chatText.isNotBlank() || pendingAttachment != null
    val canSend = !closed && !isSending && canType && !isPreparingVoice

    val headerBg = if (dark) Color(0xFF171B21) else Color.White
    val ink = if (dark) Color(0xFFF5F1E8) else Color(0xFF171717)
    val muted = if (dark) Color(0xFF9AA0A6) else Color(0xFF6B6B6B)
    val bubbleAdmin = if (dark) Color(0xFF1E242C) else Color.White
    val wallpaperBg = if (dark) Color(0xFF0E1216) else WallpaperCream
    val inputBorder = if (dark) Color(0xFF333B45) else Color(0xFFE3D6C2)
    val sheetBg = if (dark) Color(0xFF171B21) else Color.White
    val optionBg = if (dark) Color(0xFF1E242C) else Color.White
    val optionBorder = if (dark) Color(0xFF333B45) else Color(0xFFECE5DA)

    val agentName = chat.messages
        .lastOrNull { it.isFromAdmin && it.senderName.isNotBlank() }
        ?.senderName
        ?.trim()
        ?.ifBlank { null }
        ?: tr("Support Team")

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
        showEmojiPicker = false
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(wallpaperBg)
            .testTag("screen_support_chat")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
        ) {
            ChatHeader(
                agentName = agentName,
                closed = closed,
                dark = dark,
                headerBg = headerBg,
                ink = ink,
                muted = muted,
                onBack = onBack,
                onNewChat = onNewChat,
                onEndChat = {
                    showRatingSheet = true
                    onEndChat()
                }
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .chatWallpaper(dark, wallpaperBg)
            ) {
                if (chat.messages.isEmpty()) {
                    ChatEmptyState(ink, muted, dark)
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(chat.messages, key = { _, message -> message.id }) { index, message ->
                            val previousDay = if (index == 0) "" else chatDayLabel(chat.messages[index - 1].createdAt)
                            val day = chatDayLabel(message.createdAt)
                            if (day.isNotEmpty() && day != previousDay) {
                                DayChip(day = day, dark = dark, ink = ink)
                            }
                            ChatBubble(
                                message = message,
                                agentName = agentName,
                                dark = dark,
                                ink = ink,
                                muted = muted,
                                bubbleAdmin = bubbleAdmin,
                                onOpenAttachment = { url ->
                                    launchExternalUrl(context, url) {
                                        Toast.makeText(context, tr("No app can open this file."), Toast.LENGTH_SHORT).show()
                                    }
                                }
                            )
                        }
                        item { Spacer(Modifier.height(2.dp)) }
                    }
                }
            }

            Surface(
                color = headerBg,
                shadowElevation = 10.dp,
                modifier = Modifier.navigationBarsPadding()
            ) {
                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
                    pendingAttachment?.let { attachment ->
                        AttachmentPreviewCard(
                            attachment = attachment,
                            dark = dark,
                            ink = ink,
                            muted = muted,
                            onRemove = onClearAttachment
                        )
                        Spacer(Modifier.height(6.dp))
                    }

                    if (closed) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = OnlineGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = tr("This chat is closed. Tap New chat to start again."),
                                fontSize = 12.5.sp,
                                color = muted,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onNewChat) {
                                Text(tr("New chat"), color = SupportGold, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else if (isRecording) {
                        RecordingBar(
                            seconds = recordSeconds,
                            dark = dark,
                            ink = ink,
                            muted = muted,
                            onCancel = { cancelVoiceNote() },
                            onSend = { finishVoiceNote() }
                        )
                    } else {
                        if (showEmojiPicker) {
                            EmojiPickerRow(onPick = { emoji -> onChatTextChange(chatText + emoji) })
                            Spacer(Modifier.height(6.dp))
                        }
                        if (showAttachMenu) {
                            AttachMenu(
                                dark = dark,
                                ink = ink,
                                onPhoto = { showAttachMenu = false; onAttach("IMAGE") },
                                onVideo = { showAttachMenu = false; onAttach("VIDEO") },
                                onAudioFile = { showAttachMenu = false; onAttach("AUDIO") },
                                onVoice = { startVoiceNote() }
                            )
                            Spacer(Modifier.height(6.dp))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // Rounded input pill: emoji icon, text field, paperclip.
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = headerBg,
                                border = BorderStroke(1.dp, inputBorder),
                                shadowElevation = 2.dp,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .padding(start = 4.dp, end = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = {
                                            showEmojiPicker = !showEmojiPicker
                                            showAttachMenu = false
                                        },
                                        modifier = Modifier
                                            .size(38.dp)
                                            .testTag("support_chat_emoji_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.EmojiEmotions,
                                            contentDescription = tr("Add emoji"),
                                            tint = if (showEmojiPicker) SupportGold else muted,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(2.dp))
                                    BasicTextField(
                                        value = chatText,
                                        onValueChange = onChatTextChange,
                                        textStyle = TextStyle(
                                            color = ink,
                                            fontSize = 14.5.sp,
                                            lineHeight = 20.sp
                                        ),
                                        maxLines = 4,
                                        cursorBrush = SolidColor(SupportGold),
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(vertical = 9.dp)
                                            .testTag("support_chat_input"),
                                        decorationBox = { innerTextField ->
                                            Box(contentAlignment = Alignment.CenterStart) {
                                                if (chatText.isEmpty()) {
                                                    Text(
                                                        text = tr("Type message..."),
                                                        color = muted,
                                                        fontSize = 14.5.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                innerTextField()
                                            }
                                        }
                                    )
                                    IconButton(
                                        onClick = {
                                            showAttachMenu = !showAttachMenu
                                            showEmojiPicker = false
                                        },
                                        modifier = Modifier
                                            .size(40.dp)
                                            .testTag("support_chat_attach")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AttachFile,
                                            contentDescription = tr("Add photo, video or voice"),
                                            tint = muted,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            if (canType) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(if (canSend) OnlineGreen else OnlineGreen.copy(alpha = 0.45f))
                                        .clickable(enabled = canSend, onClick = onSend)
                                        .testTag("support_chat_send_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = tr("Send"),
                                        tint = Color.White,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(OnlineGreen)
                                        .clickable(enabled = !isPreparingVoice, onClick = { startVoiceNote() })
                                        .testTag("support_chat_mic_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Mic,
                                        contentDescription = tr("Record a voice note"),
                                        tint = Color.White,
                                        modifier = Modifier.size(23.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // End Chat rating bottom sheet.
        if (showRatingSheet) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(enabled = false) {}
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(0.93f)
                    .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                    .background(sheetBg)
                    .navigationBarsPadding()
                    .testTag("support_rating_sheet")
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(top = 10.dp, bottom = 16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .width(64.dp)
                                .height(5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFFBDBDBD))
                        )

                        Spacer(Modifier.height(20.dp))

                        Text(
                            text = tr("Thanks for chatting with us.\nPlease rate your experience!"),
                            fontFamily = MontserratFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 19.5.sp,
                            lineHeight = 26.sp,
                            color = ink,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 42.dp)
                        )

                        Spacer(Modifier.height(16.dp))

                        ratingOptions.forEachIndexed { index, option ->
                            if (index > 0) Spacer(Modifier.height(10.dp))
                            val selected = selectedRating == option.value
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) {
                                    if (dark) Color(0xFF3A2E12) else Color(0xFFFFF8E8)
                                } else {
                                    optionBg
                                },
                                border = BorderStroke(
                                    width = if (selected) 1.6.dp else 1.dp,
                                    color = if (selected) SupportGold else optionBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(enabled = !isSavingRating) { selectedRating = option.value }
                                    .testTag("support_rating_${option.value}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(text = option.emoji, fontSize = 27.sp)
                                    Spacer(Modifier.width(16.dp))
                                    Text(
                                        text = tr(option.label),
                                        fontSize = 15.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = ink
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.weight(1f))

                        val saveEnabled = selectedRating != null && !isSavingRating
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (saveEnabled) SupportGold else (if (dark) Color(0xFF3A3226) else DisabledSaveBg),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = saveEnabled) {
                                    val rating = selectedRating ?: return@clickable
                                    isSavingRating = true
                                    onSubmitRating(rating)
                                }
                                .testTag("support_rating_save_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = tr("Save"),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (saveEnabled) Color.White else (if (dark) Color(0xFFC8A46A) else DisabledSaveInk)
                                )
                            }
                        }
                    }

                    // Gold outlined close button at the top-right corner.
                    Surface(
                        shape = CircleShape,
                        color = if (dark) Color(0xFF171B21) else Color.White,
                        border = BorderStroke(1.5.dp, SupportGold),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 12.dp, end = 12.dp)
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable(enabled = !isSavingRating) { showRatingSheet = false }
                            .testTag("support_rating_close")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = tr("Close"),
                                tint = SupportGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatHeader(
    agentName: String,
    closed: Boolean,
    dark: Boolean,
    headerBg: Color,
    ink: Color,
    muted: Color,
    onBack: () -> Unit,
    onNewChat: () -> Unit,
    onEndChat: () -> Unit
) {
    Surface(
        color = headerBg,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(42.dp)
                    .testTag("support_chat_back")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = tr("Back"),
                    tint = ink,
                    modifier = Modifier.size(24.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(SupportOrange),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initialsOf(agentName),
                    fontFamily = MontserratFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.5.sp,
                    color = Color.White
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = agentName,
                    fontFamily = MontserratFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.5.sp,
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(1.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (closed) Color(0xFF9E9E9E) else OnlineGreen)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (closed) tr("Offline") else tr("Online"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (closed) muted else ink
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            if (!closed) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.2.dp, SupportGold),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onEndChat)
                        .testTag("support_chat_end_button")
                ) {
                    Text(
                        text = tr("End Chat"),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = SupportGold,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                    )
                }
            } else {
                TextButton(
                    onClick = onNewChat,
                    modifier = Modifier.testTag("support_new_chat_from_thread")
                ) {
                    Text(
                        text = tr("New chat"),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = SupportGold
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
        }
    }
}

@Composable
private fun ChatEmptyState(ink: Color, muted: Color, dark: Boolean) {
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
                .background(if (dark) Color(0xFF2A2F38) else Color(0xFFFFF2D9)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.SupportAgent,
                contentDescription = null,
                tint = SupportGold,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = tr("Chat is ready"),
            fontFamily = MontserratFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = ink
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = tr("Write your problem, send a screenshot, or hold the mic to record a voice note."),
            fontSize = 12.sp,
            color = muted,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun DayChip(day: String, dark: Boolean, ink: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = if (dark) Color(0xFF232A33) else Color.White,
            shadowElevation = 1.dp
        ) {
            Text(
                text = tr(day),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = ink,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
private fun ChatBubble(
    message: SupportChatMessage,
    agentName: String,
    dark: Boolean,
    ink: Color,
    muted: Color,
    bubbleAdmin: Color,
    onOpenAttachment: (String) -> Unit
) {
    val fromAdmin = message.isFromAdmin
    if (fromAdmin) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.Top
        ) {
            // Support avatar circle with initials, like the "SE" avatar in the reference.
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (dark) Color(0xFF2A2F38) else Color(0xFFF4EFE6)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initialsOf(
                        message.senderName.ifBlank {
                            if (agentName.isNotBlank()) agentName else "Support Team"
                        }
                    ),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (dark) Color(0xFFEBD9B4) else Color(0xFF4A3B22)
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(
                modifier = Modifier.weight(1f, fill = false),
                horizontalAlignment = Alignment.Start
            ) {
                Surface(
                    shape = RoundedCornerShape(
                        topStart = 4.dp,
                        topEnd = 12.dp,
                        bottomStart = 12.dp,
                        bottomEnd = 12.dp
                    ),
                    color = bubbleAdmin,
                    shadowElevation = 1.dp,
                    border = if (dark) BorderStroke(1.dp, Color(0xFF2A323C)) else null
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        if (message.body.isNotBlank()) {
                            Text(
                                text = trServer(message.body),
                                fontSize = 14.5.sp,
                                lineHeight = 21.sp,
                                color = ink
                            )
                        }
                        message.attachment?.let { attachment ->
                            if (message.body.isNotBlank()) Spacer(Modifier.height(7.dp))
                            val url = supportChatFileUrl(attachment.url)
                            when (attachment.kind) {
                                "IMAGE" -> AsyncImage(
                                    model = url,
                                    contentDescription = tr("Chat photo"),
                                    modifier = Modifier
                                        .width(220.dp)
                                        .height(160.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onOpenAttachment(url) }
                                )
                                "VIDEO" -> VideoAttachmentRow(
                                    url = url,
                                    fromAdmin = true,
                                    dark = dark,
                                    ink = ink,
                                    muted = muted,
                                    onOpenAttachment = onOpenAttachment
                                )
                                else -> VoiceNoteRow(
                                    url = url,
                                    fromAdmin = true,
                                    onOpenExternal = { onOpenAttachment(url) }
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = chatTimeLabel(message.createdAt),
                    fontSize = 10.5.sp,
                    color = muted,
                    modifier = Modifier.padding(start = 2.dp)
                )
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Column(
                modifier = Modifier.widthIn(max = 292.dp),
                horizontalAlignment = Alignment.End
            ) {
                Surface(
                    shape = RoundedCornerShape(
                        topStart = 12.dp,
                        topEnd = 4.dp,
                        bottomStart = 12.dp,
                        bottomEnd = 12.dp
                    ),
                    color = OutgoingBubble,
                    shadowElevation = 1.dp
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        if (message.body.isNotBlank()) {
                            Text(
                                text = message.body,
                                fontSize = 14.5.sp,
                                lineHeight = 21.sp,
                                color = OutgoingInk
                            )
                        }
                        message.attachment?.let { attachment ->
                            if (message.body.isNotBlank()) Spacer(Modifier.height(7.dp))
                            val url = supportChatFileUrl(attachment.url)
                            when (attachment.kind) {
                                "IMAGE" -> AsyncImage(
                                    model = url,
                                    contentDescription = tr("Chat photo"),
                                    modifier = Modifier
                                        .width(210.dp)
                                        .height(155.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onOpenAttachment(url) }
                                )
                                "VIDEO" -> VideoAttachmentRow(
                                    url = url,
                                    fromAdmin = false,
                                    dark = dark,
                                    ink = ink,
                                    muted = muted,
                                    onOpenAttachment = onOpenAttachment
                                )
                                else -> VoiceNoteRow(
                                    url = url,
                                    fromAdmin = false,
                                    onOpenExternal = { onOpenAttachment(url) }
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = chatTimeLabel(message.createdAt),
                        fontSize = 10.5.sp,
                        color = muted
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "✓✓",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = SupportGold
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoAttachmentRow(
    url: String,
    fromAdmin: Boolean,
    dark: Boolean,
    ink: Color,
    muted: Color,
    onOpenAttachment: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .width(215.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (fromAdmin) (if (dark) Color(0xFF262D37) else Color(0xFFF6F1E8))
                else OutgoingInk.copy(alpha = 0.10f)
            )
            .clickable { onOpenAttachment(url) }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(if (fromAdmin) SupportGold else OutgoingInk.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = if (fromAdmin) Color.White else OutgoingInk
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tr("Video"),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (fromAdmin) ink else OutgoingInk
            )
            Text(
                text = tr("Tap to play"),
                fontSize = 10.sp,
                color = if (fromAdmin) muted else OutgoingInk.copy(alpha = 0.75f)
            )
        }
    }
}

@Composable
private fun AttachmentPreviewCard(
    attachment: SupportChatDraftAttachment,
    dark: Boolean,
    ink: Color,
    muted: Color,
    onRemove: () -> Unit
) {
    val label = when (attachment.kind) {
        "IMAGE" -> tr("Photo ready to send")
        "VIDEO" -> tr("Video ready to send")
        else -> tr("Voice note ready to send")
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (dark) Color(0xFF2A2F38) else Color(0xFFFFF2D9),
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
                    .background(if (dark) Color(0xFF171B21) else Color.White),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (attachment.kind) {
                        "IMAGE" -> Icons.Outlined.Image
                        "VIDEO" -> Icons.Outlined.Videocam
                        else -> Icons.Outlined.Mic
                    },
                    contentDescription = null,
                    tint = SupportGold,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = ink
                )
                if (attachment.fileName.isNotBlank()) {
                    Text(
                        text = attachment.fileName,
                        fontSize = 10.sp,
                        color = muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onRemove, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = tr("Remove attachment"), tint = muted)
            }
        }
    }
}

private val chatEmojis = listOf(
    "\uD83D\uDE00", "\uD83D\uDE01", "\uD83D\uDE02", "\uD83E\uDD23", "\uD83D\uDE0A", "\uD83D\uDE0D",
    "\uD83E\uDD70", "\uD83D\uDE0E", "\uD83E\uDD14", "\uD83D\uDE05", "\uD83D\uDE22", "\uD83D\uDE2D",
    "\uD83D\uDE21", "\uD83D\uDC4D", "\uD83D\uDC4E", "\uD83D\uDC4F", "\uD83D\uDE4F", "\uD83E\uDD1D",
    "\u2764\uFE0F", "\uD83D\uDD25", "\uD83C\uDF89", "\uD83D\uDCAF", "\u2705", "\uD83D\uDC4C",
    "\uD83E\uDD73", "\uD83D\uDE07", "\uD83E\uDD17", "\uD83D\uDE34", "\uD83D\uDCAA", "\uD83C\uDF39",
    "\u2B50", "\uD83D\uDE18"
)

/** Horizontal emoji bar above the message field. Tapping one adds it to the text. */
@Composable
private fun EmojiPickerRow(onPick: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        chatEmojis.forEach { emoji ->
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .clickable { onPick(emoji) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = emoji,
                    fontSize = 23.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun AttachMenu(
    dark: Boolean,
    ink: Color,
    onPhoto: () -> Unit,
    onVideo: () -> Unit,
    onAudioFile: () -> Unit,
    onVoice: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        AttachOption(tr("Photo"), Icons.Outlined.Image, dark, ink, onPhoto)
        AttachOption(tr("Video"), Icons.Outlined.Videocam, dark, ink, onVideo)
        AttachOption(tr("Voice"), Icons.Outlined.Mic, dark, ink, onVoice)
        AttachOption(tr("Audio file"), Icons.Outlined.Mic, dark, ink, onAudioFile)
    }
}

@Composable
private fun AttachOption(
    label: String,
    icon: ImageVector,
    dark: Boolean,
    ink: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(if (dark) Color(0xFF2A2F38) else Color(0xFFFFF2D9)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = SupportGold, modifier = Modifier.size(21.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(text = tr(label), fontSize = 10.5.sp, color = ink)
    }
}

@Composable
private fun RecordingBar(
    seconds: Int,
    dark: Boolean,
    ink: Color,
    muted: Color,
    onCancel: () -> Unit,
    onSend: () -> Unit
) {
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
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = ink
            )
            Text(
                text = tr("Tap the tick to send"),
                fontSize = 10.5.sp,
                color = muted
            )
        }
        IconButton(onClick = onCancel, modifier = Modifier.testTag("support_chat_record_cancel")) {
            Icon(Icons.Rounded.Delete, contentDescription = tr("Cancel recording"), tint = muted)
        }
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(OnlineGreen)
                .clickable(onClick = onSend)
                .testTag("support_chat_record_send"),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Check, contentDescription = tr("Send voice note"), tint = Color.White, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun VoiceNoteRow(url: String, fromAdmin: Boolean, onOpenExternal: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isPlaying by remember { mutableStateOf(false) }
    var isPreparing by remember { mutableStateOf(false) }
    var isPrepared by remember { mutableStateOf(false) }
    var positionMs by remember { mutableIntStateOf(0) }
    var durationMs by remember { mutableIntStateOf(0) }
    var failed by remember { mutableStateOf(false) }
    var localPath by remember { mutableStateOf<String?>(null) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    val progress = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val playBg = if (fromAdmin) SupportGold else OutgoingInk.copy(alpha = 0.22f)
    val filledColor = if (fromAdmin) SupportGold else OutgoingInk
    val trackColor = if (fromAdmin) Color(0xFFE4D9C6) else OutgoingInk.copy(alpha = 0.3f)
    val labelColor = if (fromAdmin) Color(0xFF6B6B6B) else OutgoingInk.copy(alpha = 0.85f)
    val iconTint = if (fromAdmin) Color.White else OutgoingInk

    fun releasePlayer() {
        val mp = player
        player = null
        isPrepared = false
        isPreparing = false
        isPlaying = false
        if (mp != null) {
            runCatching { mp.stop() }
            runCatching { mp.reset() }
            runCatching { mp.release() }
        }
    }

    DisposableEffect(url) {
        onDispose {
            val mp = player
            player = null
            if (mp != null) {
                runCatching { mp.stop() }
                runCatching { mp.reset() }
                runCatching { mp.release() }
            }
        }
    }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            positionMs = runCatching { player?.currentPosition ?: 0 }.getOrDefault(0)
            delay(200)
        }
    }

    // Starts playback and reports true when audio is really running.
    suspend fun prepareAndStart(source: String): Boolean {
        val mp = MediaPlayer()
        player = mp
        return suspendCancellableCoroutine { cont ->
            var done = false
            fun finish(ok: Boolean) {
                if (done) return
                done = true
                if (cont.isActive) cont.resume(ok)
            }
            try {
                mp.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                mp.setDataSource(source)
                mp.setOnPreparedListener { ready ->
                    if (player !== ready) {
                        finish(false)
                        return@setOnPreparedListener
                    }
                    durationMs = ready.duration.coerceAtLeast(0)
                    val started = runCatching { ready.start() }.isSuccess
                    if (started) {
                        positionMs = 0
                        isPrepared = true
                        isPreparing = false
                        isPlaying = true
                    }
                    finish(started)
                }
                mp.setOnCompletionListener { finished ->
                    if (player === finished) {
                        isPlaying = false
                        positionMs = 0
                        runCatching { finished.seekTo(0) }
                    }
                }
                mp.setOnErrorListener { bad, _, _ ->
                    if (player === bad) finish(false)
                    true
                }
                mp.prepareAsync()
            } catch (_: Throwable) {
                finish(false)
            }
            cont.invokeOnCancellation {
                runCatching { mp.reset() }
                runCatching { mp.release() }
            }
        }
    }

    fun togglePlay() {
        if (isPlaying) {
            runCatching { player?.pause() }
            isPlaying = false
            return
        }
        if (isPreparing) return
        if (isPrepared && player != null) {
            runCatching { player?.start() }
                .onSuccess { isPlaying = true }
                .onFailure {
                    releasePlayer()
                    failed = true
                    Toast.makeText(context, tr("Could not play this voice note."), Toast.LENGTH_SHORT).show()
                }
            return
        }
        isPreparing = true
        failed = false
        scope.launch {
            val cached = localPath
            var ok = if (cached != null) prepareAndStart(cached) else prepareAndStart(url)
            if (!ok) {
                // Streaming failed, so save the file and play the local copy instead.
                releasePlayer()
                isPreparing = true
                val downloaded = withContext(Dispatchers.IO) { downloadVoiceNote(context, url) }
                if (downloaded != null) {
                    localPath = downloaded.absolutePath
                    ok = prepareAndStart(downloaded.absolutePath)
                }
            }
            if (!ok) {
                releasePlayer()
                failed = true
                Toast.makeText(context, tr("Could not play this voice note."), Toast.LENGTH_SHORT).show()
            }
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
                .size(36.dp)
                .clip(CircleShape)
                .background(playBg)
                .clickable { togglePlay() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) tr("Pause voice note") else tr("Play voice note"),
                tint = iconTint,
                modifier = Modifier.size(21.dp)
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.height(24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                repeat(VOICE_BARS) { index ->
                    val factor = voiceBarHeight(index)
                    val filled = index <= (progress * (VOICE_BARS - 1)).toInt()
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height((7 + factor * 15).dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (filled) filledColor else trackColor)
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (durationMs > 0) formatClock((positionMs / 1000)) + " / " + formatClock(durationMs / 1000)
                else if (isPreparing) tr("Loading…") else tr("Voice note"),
                fontSize = 9.5.sp,
                color = labelColor
            )
        }
        TextButton(onClick = onOpenExternal) {
            Text(
                text = if (failed) tr("Open") else tr("Save"),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (fromAdmin) SupportGold else OutgoingInk
            )
        }
    }
}

/** Saves a voice note in the app cache so playback still works when streaming fails. */
private fun downloadVoiceNote(context: Context, url: String): File? {
    if (url.isBlank()) return null
    return runCatching {
        val dir = File(context.cacheDir, "support_voice").apply { mkdirs() }
        val target = File(dir, "play_${Integer.toHexString(url.hashCode())}.m4a")
        if (target.exists() && target.length() > 0L) {
            target
        } else {
            val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 25_000
                instanceFollowRedirects = true
            }
            try {
                connection.inputStream.use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
            } finally {
                connection.disconnect()
            }
            if (target.length() > 0L) target else {
                target.delete()
                null
            }
        }
    }.getOrNull()
}

/** Warm cream doodle wallpaper: small looping shapes scattered on a grid. */
private fun Modifier.chatWallpaper(dark: Boolean, base: Color): Modifier = drawBehind {
    drawRect(base)
    val step = 58.dp.toPx()
    val line = if (dark) Color.White.copy(alpha = 0.06f) else DoodleLine
    val stroke = Stroke(width = 1.4.dp.toPx())
    var row = 0
    var y = step * 0.35f
    while (y < size.height + step) {
        var col = 0
        var x = step * 0.35f
        while (x < size.width + step) {
            val seed = (row * 31 + col * 17 + row * col * 3) % 6
            val r = 7.dp.toPx()
            when (seed) {
                0 -> drawCircle(color = line, radius = r, center = Offset(x, y), style = stroke)
                1 -> drawCircle(color = line, radius = r * 0.45f, center = Offset(x + r * 0.4f, y - r * 0.4f), style = stroke)
                2 -> {
                    drawLine(line, Offset(x - r, y), Offset(x + r, y), strokeWidth = stroke.width)
                    drawLine(line, Offset(x, y - r), Offset(x, y + r), strokeWidth = stroke.width)
                }
                3 -> {
                    drawLine(line, Offset(x - r, y + r * 0.6f), Offset(x, y - r * 0.7f), strokeWidth = stroke.width)
                    drawLine(line, Offset(x, y - r * 0.7f), Offset(x + r, y + r * 0.6f), strokeWidth = stroke.width)
                    drawLine(line, Offset(x - r * 0.6f, y + r * 0.1f), Offset(x + r * 0.6f, y + r * 0.1f), strokeWidth = stroke.width)
                }
                4 -> {
                    drawCircle(color = line, radius = r * 0.8f, center = Offset(x, y), style = Stroke(width = stroke.width))
                    drawCircle(color = line, radius = r * 0.25f, center = Offset(x, y), style = stroke)
                }
                else -> {
                    drawLine(line, Offset(x - r, y - r), Offset(x + r, y + r), strokeWidth = stroke.width)
                    drawLine(line, Offset(x + r, y - r), Offset(x - r, y + r), strokeWidth = stroke.width)
                    drawCircle(color = line, radius = r * 0.3f, center = Offset(x, y), style = stroke)
                }
            }
            col += 1
            x += step
        }
        row += 1
        y += step
    }
}

private fun initialsOf(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "SU"
        parts.size == 1 -> parts[0].take(2).uppercase(Locale.US)
        else -> (parts[0].take(1) + parts[1].take(1)).uppercase(Locale.US)
    }
}

private fun chatTimeLabel(raw: String): String {
    if (raw.isBlank()) return ""
    val time = raw.substringAfter("•").trim()
    return time.ifBlank { raw }
}

private fun chatDayLabel(raw: String): String {
    if (raw.isBlank()) return ""
    val datePart = raw.substringBefore("•").trim()
    val format = SimpleDateFormat("dd/MM/yyyy", Locale.US).apply { isLenient = false }
    val parsed = runCatching { format.parse(datePart) }.getOrNull() ?: return datePart
    val today = format.format(Date())
    val yesterday = format.format(Date(System.currentTimeMillis() - 24L * 60 * 60 * 1000))
    return when (datePart) {
        today -> "Today"
        yesterday -> "Yesterday"
        else -> datePart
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
            rec.setAudioChannels(1)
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
