package com.example.ui.screens.support

import com.example.ui.components.cinematicBackground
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.RoyalClubApiConfig
import com.example.domain.model.SupportCategory
import com.example.domain.model.SupportTicket
import com.example.domain.model.TicketPriority
import com.example.domain.model.TicketStatus
import com.example.ui.components.ApiErrorBanner
import com.example.ui.components.ProModalDialog
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalPrimaryButton
import com.example.ui.components.RoyalTextField
import com.example.ui.components.RoyalVipStickyBar
import com.example.ui.components.SectionHeader
import com.example.ui.screens.dashboard.launchExternalUrl
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CardBackground
import com.example.ui.theme.DarkPurple
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MagentaGradientEnd
import com.example.ui.theme.MainBackground
import com.example.ui.theme.MainText
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PurpleContainer
import com.example.ui.theme.RoyalButtonGradient
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftBackground
import com.example.ui.theme.WarmDivider
import com.example.ui.theme.WarmOutline
import com.example.ui.theme.WhatsAppGreen
import com.example.ui.viewmodel.RoyalClubUiState

@Composable
fun CustomerSupportScreen(
    uiState: RoyalClubUiState,
    onBack: (() -> Unit)?,
    onOpenDrawer: () -> Unit = {},
    onOpenAddFunds: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onDismissError: () -> Unit,
    onSubmitTicket: (
        subject: String,
        category: SupportCategory,
        priority: TicketPriority,
        message: String,
        onDone: () -> Unit
    ) -> Unit,
    onOpenFaq: () -> Unit,
    onExternalLaunchFallback: (String) -> Unit
) {
    val context = LocalContext.current
    var subject by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf(SupportCategory.ACCOUNT_ACCESS) }
    var selectedPriority by rememberSaveable { mutableStateOf(TicketPriority.NORMAL) }
    var selectedTicketId by rememberSaveable { mutableStateOf<String?>(null) }
    var expandedFaqId by rememberSaveable { mutableStateOf<String?>(uiState.faqs.firstOrNull()?.id) }
    val selectedTicket: SupportTicket? = uiState.supportTickets.firstOrNull { it.id == selectedTicketId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground()
            .testTag("screen_support_center")
    ) {
        RoyalVipStickyBar(
            title = "SUPPORT CENTER",
            subtitle = "ROYAL CONCIERGE & FAQ",
            walletDisplay = uiState.walletDisplay,
            unreadCount = uiState.unreadNotificationCount,
            onOpenMenu = if (onBack == null) onOpenDrawer else null,
            onBack = onBack,
            onWalletClick = onOpenAddFunds,
            onNotificationClick = onOpenNotifications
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

                // Purple "Royal Support Center" Card + Green "WhatsApp Chat >" CTA
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(RoyalButtonGradient)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(BrightGold.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.SupportAgent,
                                    contentDescription = null,
                                    tint = BrightGold,
                                    modifier = Modifier.size(25.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Royal Support Center",
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = MontserratFontFamily,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Text(
                                    text = "Average concierge reply under 15 mins",
                                    color = BrightGold,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }

                        Button(
                            onClick = {
                                launchExternalUrl(context, RoyalClubApiConfig.WHATSAPP_SUPPORT_URL) {
                                    onExternalLaunchFallback("WhatsApp app or browser unavailable.")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WhatsAppGreen,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("support_whatsapp_button")
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("WhatsApp Chat", fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // How can we help? Expandable FAQ List
                RoyalCard(contentPadding = PaddingValues(16.dp)) {
                    SectionHeader(
                        title = "How can we help?",
                        actionLabel = "All FAQs",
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
                                    text = faq.question,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MainText,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = PrimaryPurple
                                )
                            }
                            if (expanded) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = faq.answer,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SecondaryText
                                )
                            }
                        }
                        if (idx != uiState.faqs.take(4).lastIndex) {
                            HorizontalDivider(color = WarmDivider)
                        }
                    }
                }

                // Support Hours Info Card + Open WhatsApp Support CTA
                RoyalCard(contentPadding = PaddingValues(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(PurpleContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Schedule, contentDescription = null, tint = PrimaryPurple, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Support hours", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MainText)
                            Text("Mon – Sun • 08:00 AM – 11:30 PM IST (24/7 Priority Desk)", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            launchExternalUrl(context, RoyalClubApiConfig.WHATSAPP_SUPPORT_URL) {
                                onExternalLaunchFallback("WhatsApp app or browser unavailable.")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("support_open_whatsapp_full_button")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Open WhatsApp Support", fontWeight = FontWeight.Bold)
                    }
                }

                // Submit Support Ticket Form
                RoyalCard(contentPadding = PaddingValues(16.dp)) {
                    SectionHeader(title = "Submit Support Ticket")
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
                                onClick = { selectedCategory = category },
                                label = { Text(category.label, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MagentaGradientEnd,
                                    selectedLabelColor = CardBackground,
                                    containerColor = SoftBackground
                                )
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TicketPriority.entries.forEach { priority ->
                            val selected = selectedPriority == priority
                            FilterChip(
                                selected = selected,
                                onClick = { selectedPriority = priority },
                                label = { Text(priority.label, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MagentaGradientEnd,
                                    selectedLabelColor = Color.White,
                                    containerColor = SoftBackground
                                )
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    RoyalTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = "Subject",
                        placeholder = "Brief summary of your inquiry",
                        leadingIcon = Icons.Outlined.ConfirmationNumber,
                        modifier = Modifier.testTag("support_subject_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    RoyalTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = "Message Details",
                        placeholder = "Describe how our concierge team can help...",
                        singleLine = false,
                        minLines = 3,
                        modifier = Modifier.testTag("support_message_input")
                    )
                    Spacer(Modifier.height(14.dp))
                    RoyalPrimaryButton(
                        text = "Submit Request",
                        icon = Icons.AutoMirrored.Rounded.Send,
                        isLoading = uiState.isLoading,
                        onClick = {
                            onSubmitTicket(subject, selectedCategory, selectedPriority, message) {
                                subject = ""
                                message = ""
                            }
                        },
                        modifier = Modifier.testTag("support_submit_button")
                    )
                }

                // Recent Tickets
                if (uiState.supportTickets.isNotEmpty()) {
                    RoyalCard(contentPadding = PaddingValues(16.dp)) {
                        SectionHeader(title = "Recent Tickets")
                        Spacer(Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            uiState.supportTickets.forEach { ticket ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = SoftBackground,
                                    border = BorderStroke(1.dp, WarmOutline),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { selectedTicketId = ticket.id }
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = ticket.id,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = InterFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = PrimaryPurple
                                            )
                                            Surface(
                                                shape = CircleShape,
                                                color = if (ticket.status == TicketStatus.RESOLVED) EmeraldContainer else GoldContainer
                                            ) {
                                                Text(
                                                    text = ticket.status.label,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    color = if (ticket.status == TicketStatus.RESOLVED) EmeraldSuccess else DarkPurple,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(ticket.subject, style = MaterialTheme.typography.titleSmall, color = MainText)
                                        Text("${ticket.category.label} • ${ticket.createdAt}", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }

    if (selectedTicket != null) {
        ProModalDialog(
            badge = selectedTicket.id,
            title = selectedTicket.subject,
            description = "${selectedTicket.category.label} • ${selectedTicket.createdAt}",
            confirmText = "Done",
            showCancel = false,
            onDismiss = { selectedTicketId = null },
            onConfirm = { selectedTicketId = null }
        ) {
            Text(selectedTicket.message, style = MaterialTheme.typography.bodyMedium, color = MainText)
        }
    }
}
