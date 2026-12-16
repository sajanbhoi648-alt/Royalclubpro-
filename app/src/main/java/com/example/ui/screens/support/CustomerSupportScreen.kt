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
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.example.ui.i18n.tr
import com.example.ui.i18n.trServer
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.remote.RoyalClubApiConfig
import com.example.domain.model.SupportCategory
import com.example.domain.model.SupportChatDraftAttachment
import com.example.domain.model.SupportChatMessage
import com.example.domain.model.SupportChatThread
import com.example.domain.model.TicketStatus
import com.example.ui.components.ApiErrorBanner
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalPageBadge
import com.example.ui.components.RoyalPrimaryButton
import com.example.ui.components.RoyalTextField
import com.example.ui.components.PeachScreenHeader
import com.example.ui.components.SectionHeader
import com.example.ui.components.cinematicBackground
import com.example.ui.screens.dashboard.launchExternalUrl
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DarkPurple
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.MainText as MainTextLight
import com.example.ui.theme.DarkBorderColor
import com.example.ui.theme.DarkCanvasBrush
import com.example.ui.theme.DarkCardAlt
import com.example.ui.theme.DarkCardColor
import com.example.ui.theme.DarkDivider
import com.example.ui.theme.DarkInk
import com.example.ui.theme.DarkMutedInk
import com.example.ui.theme.LocalDarkMode
import com.example.ui.theme.MagentaGradientEnd
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.theme.PeachCanvasBrush as PeachCanvasBrushLight
import com.example.ui.theme.PeachGold
import com.example.ui.theme.PeachHairline as PeachHairlineLight
import com.example.ui.theme.PeachSoftFill as PeachSoftFillLight
import com.example.ui.theme.OnGoldContainer
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PurpleContainer
import com.example.ui.theme.PurpleInk
import com.example.ui.theme.RoyalButtonGradient
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SecondaryText as SecondaryTextLight
import com.example.ui.theme.SoftBackground
import com.example.ui.theme.WarmDivider as WarmDividerLight
import com.example.ui.theme.WarmOutline
import com.example.ui.viewmodel.RoyalClubUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val PeachCanvasBrush: Brush
    @Composable get() = if (LocalDarkMode.current) DarkCanvasBrush else PeachCanvasBrushLight
private val MainText: Color
    @Composable get() = if (LocalDarkMode.current) DarkInk else MainTextLight
private val SecondaryText: Color
    @Composable get() = if (LocalDarkMode.current) DarkMutedInk else SecondaryTextLight
private val PeachHairline: Color
    @Composable get() = if (LocalDarkMode.current) DarkBorderColor else PeachHairlineLight
private val PeachSoftFill: Color
    @Composable get() = if (LocalDarkMode.current) DarkCardAlt else PeachSoftFillLight
private val WarmDivider: Color
    @Composable get() = if (LocalDarkMode.current) DarkDivider else WarmDividerLight
private val PeachCardBg: Color
    @Composable get() = if (LocalDarkMode.current) DarkCardColor else Color.White


private const val MAX_CHAT_ATTACHMENT_BYTES = 6 * 1024 * 1024

private val supportChatReasons: Map<SupportCategory, List<String>> = mapOf(
    SupportCategory.ACCOUNT_ACCESS to listOf(
        "Login problem",
        "Wrong name or number",
        "Account blocked",
        "Password reset"
    ),
    SupportCategory.SECURITY_MPIN to listOf(
        "MPIN not working",
        "Biometric not working",
        "Security concern",
        "OTP not received"
    ),
    SupportCategory.NOTIFICATIONS to listOf(
        "No result alert",
        "No push notification",
        "Too many notifications"
    ),
    SupportCategory.MEMBERSHIP to listOf(
        "Tier not updated",
        "Referral problem",
        "Wallet balance issue"
    ),
    SupportCategory.TECHNICAL to listOf(
        "App crash",
        "Payment failed",
        "Bid not placed",
        "App is slow"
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
    onOpenFaq: () -> Unit,
    onExternalLaunchFallback: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showNewChat by rememberSaveable { mutableStateOf(false) }
    var selectedCategory by rememberSaveable { mutableStateOf(SupportCategory.ACCOUNT_ACCESS) }
    var selectedReason by rememberSaveable { mutableStateOf("") }
    var problemText by rememberSaveable { mutableStateOf("") }
    var chatText by rememberSaveable { mutableStateOf("") }
    var expandedFaqId by rememberSaveable { mutableStateOf<String?>(uiState.faqs.firstOrNull()?.id) }
    var pendingAttachment by remember { mutableStateOf<SupportChatDraftAttachment?>(null) }
    var pickerKind by remember { mutableStateOf("IMAGE") }
    val activeChat = uiState.activeSupportChat
    val reasons = supportChatReasons[selectedCategory].orEmpty()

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
                selectedReason = ""
                selectedCategory = SupportCategory.ACCOUNT_ACCESS
                showNewChat = true
            }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground()
            .testTag("screen_support_center")
    ) {
        PeachScreenHeader(
            title = tr("Chat Support"),
            onBack = onBack,
            onOpenMenu = null
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 700.dp)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ApiErrorBanner(error = uiState.activeError, onDismiss = onDismissError)

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = PeachCardBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                    SupportChatStartSection(
                        uiState = uiState,
                        showNewChat = showNewChat || uiState.supportChatThreads.isEmpty(),
                        selectedCategory = selectedCategory,
                        onSelectCategory = {
                            selectedCategory = it
                            selectedReason = ""
                        },
                        reasons = reasons,
                        selectedReason = selectedReason,
                        onSelectReason = { selectedReason = it },
                        problemText = problemText,
                        onProblemTextChange = { problemText = it },
                        onToggleNewChat = { showNewChat = !showNewChat },
                        onOpenChat = onOpenChat,
                        onStartChat = {
                            onStartChat(selectedCategory, selectedReason, problemText) {
                                problemText = ""
                                selectedReason = ""
                                showNewChat = false
                            }
                        }
                    )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = PeachCardBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                    SectionHeader(
                        title = tr("How can we help?"),
                        actionLabel = tr("All FAQs"),
                        onActionClick = onOpenFaq
                    )
                    Spacer(Modifier.height(8.dp))
                    uiState.faqs.take(4).forEachIndexed { idx, faq ->
                        val expanded = expandedFaqId == faq.id
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { expandedFaqId = if (expanded) null else faq.id }
                                .padding(vertical = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = trServer(faq.question),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MainText,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = PurpleInk
                                )
                            }
                            if (expanded) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = trServer(faq.answer),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SecondaryText
                                )
                            }
                        }
                        if (idx != uiState.faqs.take(4).lastIndex) {
                            HorizontalDivider(color = PeachHairline)
                        }
                    }
                    }
                }

                Spacer(Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun SupportChatStartSection(
    uiState: RoyalClubUiState,
    showNewChat: Boolean,
    selectedCategory: SupportCategory,
    onSelectCategory: (SupportCategory) -> Unit,
    reasons: List<String>,
    selectedReason: String,
    onSelectReason: (String) -> Unit,
    problemText: String,
    onProblemTextChange: (String) -> Unit,
    onToggleNewChat: () -> Unit,
    onOpenChat: (String) -> Unit,
    onStartChat: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(PeachGold),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.SupportAgent,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tr("Chat with Support"),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = MontserratFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MainText
            )
            Text(
                text = tr("Live chat • photo, video and voice note supported"),
                style = MaterialTheme.typography.labelSmall,
                color = SecondaryText
            )
        }
    }
    Spacer(Modifier.height(12.dp))

    if (uiState.supportChatThreads.isNotEmpty() && !showNewChat) {
        Text(
            text = tr("Your chats"),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = MainText
        )
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            uiState.supportChatThreads.forEach { thread ->
                SupportChatThreadRow(thread = thread, onClick = { onOpenChat(thread.id) })
            }
        }
        Spacer(Modifier.height(12.dp))
        RoyalPrimaryButton(
            text = tr("Start New Chat"),
            icon = Icons.AutoMirrored.Outlined.Chat,
            onClick = onToggleNewChat,
            modifier = Modifier.testTag("support_new_chat_button")
        )
        return
    }

    Text(
        text = tr("Step 1 • What is the problem?"),
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = MainText
    )
    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SupportCategory.entries.forEach { category ->
            val selected = selectedCategory == category
            FilterChip(
                selected = selected,
                onClick = { onSelectCategory(category) },
                label = { Text(tr(category.label), style = MaterialTheme.typography.labelSmall) },
                                                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = PeachGold,
                    selectedLabelColor = Color.White,
                    labelColor = if (LocalDarkMode.current) DarkInk else Color.Unspecified,
                    containerColor = PeachSoftFill
                )
            )
        }
    }

    Spacer(Modifier.height(12.dp))
    Text(
        text = tr("Step 2 • Choose the reason"),
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = MainText
    )
    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        reasons.forEach { reason ->
            FilterChip(
                selected = selectedReason == reason,
                onClick = { onSelectReason(reason) },
                label = { Text(tr(reason), style = MaterialTheme.typography.labelSmall) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = PeachGold,
                    selectedLabelColor = Color.White,
                    labelColor = if (LocalDarkMode.current) DarkInk else Color.Unspecified,
                    containerColor = PeachSoftFill
                )
            )
        }
    }

    Spacer(Modifier.height(12.dp))
    Text(
        text = tr("Step 3 • Write the problem"),
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = MainText
    )
    Spacer(Modifier.height(8.dp))
    RoyalTextField(
        value = problemText,
        onValueChange = onProblemTextChange,
        label = tr("Message"),
        placeholder = tr("Describe the problem. You can also share a photo, video or voice note in the chat."),
        singleLine = false,
        minLines = 3,
        modifier = Modifier.testTag("support_chat_start_message")
    )
    Spacer(Modifier.height(14.dp))
    RoyalPrimaryButton(
        text = tr("Start Chat"),
        icon = Icons.AutoMirrored.Rounded.Send,
        isLoading = uiState.isSupportChatLoading,
        onClick = onStartChat,
        modifier = Modifier.testTag("support_start_chat_button")
    )
    if (uiState.supportChatThreads.isNotEmpty()) {
        Spacer(Modifier.height(6.dp))
        TextButton(onClick = onToggleNewChat, modifier = Modifier.fillMaxWidth()) {
            Text(tr("Back to my chats"), color = PurpleInk)
        }
    }
}

@Composable
private fun SupportChatThreadRow(thread: SupportChatThread, onClick: () -> Unit) {
    val closed = thread.status == TicketStatus.RESOLVED
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = PeachCardBg,
        border = BorderStroke(1.dp, if (thread.unread > 0) PrimaryPurple.copy(alpha = 0.45f) else WarmOutline),
        shadowElevation = if (thread.unread > 0) 2.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(if (closed) SolidColor(if (LocalDarkMode.current) DarkCardAlt else SoftBackground) else RoyalButtonGradient),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.SupportAgent,
                    contentDescription = null,
                    tint = if (closed) SecondaryText else Color.White,
                    modifier = Modifier.size(23.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = thread.reason.takeIf { it.isNotBlank() }?.let { tr(it) } ?: tr(thread.category.label),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MainText,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = thread.lastMessageAt.substringBefore("•").trim(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = SecondaryText
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = thread.lastMessage.ifBlank { tr("Tap to open the chat") },
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText,
                    maxLines = 1
                )
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (closed) if (LocalDarkMode.current) DarkCardAlt else SoftBackground else GoldContainer
                ) {
                    Text(
                        text = if (closed) tr("Closed") else tr("Open"),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        color = if (closed) SecondaryText else OnGoldContainer,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                    )
                }
            }
            if (thread.unread > 0) {
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(PrimaryPurple),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = thread.unread.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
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
