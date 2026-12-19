package com.example.ui.screens.support

import android.content.Context
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Headset
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.RoyalClubApiConfig
import com.example.domain.model.SupportCategory
import com.example.domain.model.SupportChatDraftAttachment
import com.example.domain.model.SupportChatThread
import com.example.ui.components.ApiErrorBanner
import com.example.ui.components.cinematicBackground
import com.example.ui.i18n.tr
import com.example.ui.theme.DarkBorderColor
import com.example.ui.theme.DarkCardColor
import com.example.ui.theme.DarkInk
import com.example.ui.theme.DarkMutedInk
import com.example.ui.theme.LocalDarkMode
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.viewmodel.RoyalClubUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MAX_CHAT_ATTACHMENT_BYTES = 6 * 1024 * 1024

private val SupportOrange = Color(0xFFF5A300)
private val SupportPageBg = Color(0xFFFFFDF9)
private val SupportHeadline = Color(0xFF161616)
private val SupportMuted = Color(0xFF6E6E6E)
private val SupportCardBorder = Color(0xFFF1E8DA)
private val SupportGreetingBg = Color(0xFFFFF6DC)
private val SupportGreetingBorder = Color(0xFFF1D48C)
private val SupportGreetingText = Color(0xFFDF9608)

private val DepositAccent = Color(0xFF1B8A4B)
private val DepositSoft = Color(0xFFE9F6EF)
private val WithdrawAccent = Color(0xFFD11F1F)
private val WithdrawSoft = Color(0xFFFDE8E8)
private val OthersAccent = Color(0xFFD88F0B)
private val OthersSoft = Color(0xFFFFF2D9)

private data class SupportTopic(
    val key: String,
    val title: String,
    val subtitle: String,
    val category: SupportCategory,
    val reason: String,
    val icon: ImageVector,
    val accent: Color,
    val soft: Color
)

private val supportTopics = listOf(
    SupportTopic(
        key = "deposit",
        title = "Deposit",
        subtitle = "Money added but not credited yet",
        category = SupportCategory.TECHNICAL,
        reason = "Deposit",
        icon = Icons.Outlined.AccountBalanceWallet,
        accent = DepositAccent,
        soft = DepositSoft
    ),
    SupportTopic(
        key = "withdraw",
        title = "Withdraw",
        subtitle = "Payout delayed or transfer failed",
        category = SupportCategory.TECHNICAL,
        reason = "Withdraw",
        icon = Icons.Outlined.Payments,
        accent = WithdrawAccent,
        soft = WithdrawSoft
    ),
    SupportTopic(
        key = "others",
        title = "Others",
        subtitle = "Account, bidding or anything else",
        category = SupportCategory.ACCOUNT_ACCESS,
        reason = "Others",
        icon = Icons.Outlined.Edit,
        accent = OthersAccent,
        soft = OthersSoft
    )
)

@Composable
fun CustomerSupportScreen(
    uiState: RoyalClubUiState,
    onBack: (() -> Unit)?,
    onOpenDrawer: () -> Unit = {},
    onOpenAddFunds: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onDismissError: () -> Unit,
    onLoadChats: () -> Unit,
    onOpenChat: (String) -> Unit,
    onStartChat: (SupportCategory, String, String, () -> Unit) -> Unit,
    onSendChatMessage: (String, SupportChatDraftAttachment?, () -> Unit) -> Unit,
    onRefreshChat: () -> Unit,
    onLeaveChat: () -> Unit,
    onCloseChat: (() -> Unit) -> Unit = { it() },
    onRateChat: (Int, () -> Unit) -> Unit = { _, done -> done() },
    onOpenFaq: () -> Unit,
    onExternalLaunchFallback: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var chatText by rememberSaveable { mutableStateOf("") }
    var pendingAttachment by remember { mutableStateOf<SupportChatDraftAttachment?>(null) }
    var pickerKind by remember { mutableStateOf("IMAGE") }
    val activeChat = uiState.activeSupportChat

    fun showToast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val kind = pickerKind
        val fallbackMime = when (kind) {
            "IMAGE" -> "image/*"
            "VIDEO" -> "video/*"
            else -> "audio/*"
        }
        scope.launch {
            val mime = context.contentResolver.getType(uri) ?: fallbackMime
            val draft = withContext(Dispatchers.IO) {
                readChatAttachment(context, uri, kind, mime)
            }
            if (draft == null) {
                showToast(tr("Could not add this file. Use a file below 6 MB."))
            } else {
                pendingAttachment = draft
            }
        }
    }

    fun attach(kind: String) {
        pickerKind = kind
        pickFile.launch(
            when (kind) {
                "IMAGE" -> "image/*"
                "VIDEO" -> "video/*"
                else -> "audio/*"
            }
        )
    }

    LaunchedEffect(Unit) { onLoadChats() }

    LaunchedEffect(activeChat?.id) {
        if (activeChat != null) {
            while (true) {
                delay(8000)
                onRefreshChat()
            }
        }
    }

    if (activeChat != null) {
        SupportChatThreadScreen(
            chat = activeChat,
            chatText = chatText,
            onChatTextChange = { chatText = it },
            pendingAttachment = pendingAttachment,
            onClearAttachment = { pendingAttachment = null },
            onVoiceRecorded = { pendingAttachment = it },
            isSending = uiState.isSendingSupportChat,
            onBack = onLeaveChat,
            onAttach = { kind -> attach(kind) },
            onSend = {
                onSendChatMessage(chatText, pendingAttachment) {
                    chatText = ""
                    pendingAttachment = null
                }
            },
            onNewChat = {
                onLeaveChat()
                chatText = ""
                pendingAttachment = null
            },
            onEndChat = { onCloseChat {} },
            onSubmitRating = { rating ->
                onRateChat(rating) {
                    chatText = ""
                    pendingAttachment = null
                }
            }
        )
        return
    }

    val dark = LocalDarkMode.current
    val ink = if (dark) DarkInk else SupportHeadline
    val muted = if (dark) DarkMutedInk else SupportMuted
    val cardBg = if (dark) DarkCardColor else Color.White
    val cardBorder = if (dark) DarkBorderColor else SupportCardBorder
    val memberName = uiState.memberProfile?.fullName?.trim().orEmpty().ifBlank { tr("Member") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(if (dark) Modifier.cinematicBackground() else Modifier.background(SupportPageBg))
            .testTag("screen_support_center")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(42.dp)
                            .testTag("top_bar_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = tr("Back"),
                            tint = ink,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 560.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (uiState.activeError != null) {
                        Spacer(Modifier.height(6.dp))
                        ApiErrorBanner(error = uiState.activeError, onDismiss = onDismissError)
                    }

                    Spacer(Modifier.height(6.dp))

                    // Orange headset badge.
                    Box(
                        modifier = Modifier
                            .size(104.dp)
                            .clip(CircleShape)
                            .background(SupportOrange),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Headset,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(52.dp)
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    Text(
                        text = tr("CHAT SUPPORT"),
                        fontFamily = MontserratFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 25.sp,
                        letterSpacing = 0.4.sp,
                        color = ink,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(13.dp))

                    // Greeting pill with the member name.
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (dark) Color(0xFF3A2F14) else SupportGreetingBg,
                        border = BorderStroke(1.dp, if (dark) Color(0xFF6B5520) else SupportGreetingBorder)
                    ) {
                        Text(
                            text = tr("Hello {0}!", memberName),
                            fontFamily = MontserratFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp,
                            color = if (dark) Color(0xFFF4C558) else SupportGreetingText,
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 9.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.height(15.dp))

                    Text(
                        text = tr("Pick a topic and our team will take it from there."),
                        fontSize = 14.5.sp,
                        lineHeight = 20.sp,
                        color = muted,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(26.dp))

                    // Three topic cards: Deposit, Withdraw, Others.
                    supportTopics.forEachIndexed { index, topic ->
                        if (index > 0) Spacer(Modifier.height(14.dp))
                        SupportTopicCard(
                            topic = topic,
                            dark = dark,
                            cardBg = cardBg,
                            cardBorder = cardBorder,
                            enabled = !uiState.isSupportChatLoading,
                            onClick = {
                                if (!uiState.isSupportChatLoading) {
                                    onStartChat(topic.category, topic.reason, "") {}
                                }
                            }
                        )
                    }

                    val pastChats = uiState.supportChatThreads
                    if (pastChats.isNotEmpty()) {
                        Spacer(Modifier.height(24.dp))
                        Text(
                            text = tr("Your chats"),
                            fontFamily = MontserratFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            letterSpacing = 0.3.sp,
                            color = muted,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 4.dp, bottom = 8.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            pastChats.take(8).forEach { thread ->
                                SupportChatThreadRow(
                                    thread = thread,
                                    dark = dark,
                                    cardBg = cardBg,
                                    cardBorder = cardBorder,
                                    ink = ink,
                                    muted = muted,
                                    onClick = {
                                        if (!uiState.isSupportChatLoading) onOpenChat(thread.id)
                                    }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(28.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = muted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = tr("Our team usually replies within a few minutes"),
                            fontSize = 12.5.sp,
                            color = muted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SupportTopicCard(
    topic: SupportTopic,
    dark: Boolean,
    cardBg: Color,
    cardBorder: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val accent = if (dark) {
        when (topic.key) {
            "deposit" -> Color(0xFF56D48F)
            "withdraw" -> Color(0xFFF87171)
            else -> Color(0xFFF5B93B)
        }
    } else {
        topic.accent
    }
    val soft = if (dark) {
        when (topic.key) {
            "deposit" -> Color(0xFF16301F)
            "withdraw" -> Color(0xFF3A1B1B)
            else -> Color(0xFF3A2E12)
        }
    } else {
        topic.soft
    }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder),
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag("support_topic_${topic.key}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(soft),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = topic.icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr(topic.title),
                    fontFamily = MontserratFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.5.sp,
                    color = accent
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = tr(topic.subtitle),
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                    color = if (dark) DarkMutedInk else SupportMuted
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(soft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun SupportChatThreadRow(
    thread: SupportChatThread,
    dark: Boolean,
    cardBg: Color,
    cardBorder: Color,
    ink: Color,
    muted: Color,
    onClick: () -> Unit
) {
    val closed = thread.status == com.example.domain.model.TicketStatus.RESOLVED
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("support_chat_thread_${thread.id}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (dark) Color(0xFF3A2E12) else OthersSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Headset,
                    contentDescription = null,
                    tint = if (dark) Color(0xFFF5B93B) else OthersAccent,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = thread.reason.ifBlank { tr("Support chat") },
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (thread.lastMessage.isNotBlank()) {
                    Text(
                        text = thread.lastMessage,
                        fontSize = 11.5.sp,
                        color = muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = if (closed) (if (dark) Color(0xFF2A2A2A) else Color(0xFFF0F0F0)) else (if (dark) Color(0xFF16301F) else DepositSoft)
            ) {
                Text(
                    text = if (closed) tr("Closed") else tr("Open"),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (closed) muted else (if (dark) Color(0xFF56D48F) else DepositAccent),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
            if (thread.unread > 0) {
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(SupportOrange),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = thread.unread.toString(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

internal fun supportChatFileUrl(path: String): String {
    if (path.isBlank()) return ""
    if (path.startsWith("http", ignoreCase = true)) return path
    return RoyalClubApiConfig.BASE_URL.trimEnd('/') + "/" + path.trimStart('/')
}

private fun readChatAttachment(
    context: Context,
    uri: Uri,
    kind: String,
    mime: String
): SupportChatDraftAttachment? {
    return runCatching {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        if (bytes.isEmpty() || bytes.size > MAX_CHAT_ATTACHMENT_BYTES) return null
        val fileName = uri.lastPathSegment?.substringAfterLast('/').orEmpty()
            .ifBlank { "attachment" }
        SupportChatDraftAttachment(
            kind = kind,
            mime = mime,
            fileName = fileName,
            dataBase64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
        )
    }.getOrNull()
}
