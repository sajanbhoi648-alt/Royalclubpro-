package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.AdminPaymentGateway
import com.example.domain.model.AdminUserRecord
import com.example.domain.model.MarketScheduleItem
import com.example.domain.model.NotificationCategory
import com.example.domain.model.PaymentGatewayInput
import com.example.domain.model.SupportTicket
import com.example.ui.viewmodel.RoyalClubUiState
import kotlinx.coroutines.launch

/**
 * Exact 1:1 recreation of RoyalClub Admin Panel (#dashboardView):
 * - 255dp collapsible Sidebar with RC badge & expandable groups (App Data, Markets, Star Line Markets)
 * - 56dp Topbar with toggle menu button, active page title, admin chip, and logout button
 * - #F4F6F9 canvas with 8 KPI cards, Single Ank 0-9 pastel grid, and mapped management screens
 */
@Composable
fun AdminPanelScreen(
    uiState: RoyalClubUiState,
    onBack: () -> Unit,
    onRequireAdminLogin: () -> Unit,
    onDismissError: () -> Unit,
    onUpdateMarketSchedule: (marketId: String, resultDisplay: String, isOpen: Boolean) -> Unit,
    onToggleUserStatus: (userId: String) -> Unit,
    onAddAnnouncement: (title: String, summary: String, badge: String) -> Unit,
    onBroadcastNotification: (title: String, body: String, category: NotificationCategory) -> Unit,
    onAdvanceTicketStatus: (ticketId: String) -> Unit,
    onReplyToTicket: (ticketId: String, reply: String) -> Unit,
    onLoadPaymentGateways: () -> Unit = {},
    onConnectPaymentGateway: (PaymentGatewayInput) -> Unit = {},
    onTogglePaymentGateway: (AdminPaymentGateway, Boolean) -> Unit = { _, _ -> },
    onDeletePaymentGateway: (String) -> Unit = {},
    onToggleSimulatedOffline: (Boolean) -> Unit,
    onAdminSignOut: () -> Unit
) {
    if (!uiState.isAdminAuthenticated) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AdminColors.BgPage)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            AdminPanelCard(
                modifier = Modifier.widthIn(max = 390.dp),
                contentPadding = PaddingValues(24.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = AdminColors.RoseText
                    )
                    Text(
                        text = "Administrator Login Required",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = AdminColors.TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Sign in with authorized administrator credentials to open RoyalClub Admin.",
                        fontSize = 13.sp,
                        color = AdminColors.TextMuted,
                        textAlign = TextAlign.Center
                    )
                    AdminPrimaryButton(
                        text = "Login",
                        icon = Icons.Outlined.AdminPanelSettings,
                        fullWidth = true,
                        onClick = onRequireAdminLogin,
                        modifier = Modifier.testTag("admin_guard_login_button")
                    )
                    AdminOutlineButton(text = "Back to Member App", fullWidth = true, onClick = onBack)
                }
            }
        }
        return
    }

    var activeRouteId by rememberSaveable { mutableStateOf("dashboard") }
    var currentPageTitle by rememberSaveable { mutableStateOf("Dashboard") }
    var openGroupsList by rememberSaveable { mutableStateOf(listOf("markets", "starline")) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    var selectedUser by rememberSaveable { mutableStateOf<String?>(null) }
    var editingMarket by rememberSaveable { mutableStateOf<String?>(null) }
    var showAddAnnouncementModal by rememberSaveable { mutableStateOf(false) }
    var selectedTicketId by rememberSaveable { mutableStateOf<String?>(null) }

    val userRecord: AdminUserRecord? = uiState.adminUsers.firstOrNull { it.id == selectedUser }
    val marketRecord: MarketScheduleItem? = uiState.markets.firstOrNull { it.id == editingMarket }
    val ticketRecord: SupportTicket? = uiState.supportTickets.firstOrNull { it.id == selectedTicketId }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    fun toggleGroup(groupId: String) {
        openGroupsList = if (openGroupsList.contains(groupId)) {
            openGroupsList - groupId
        } else {
            openGroupsList + groupId
        }
    }

    fun selectRoute(routeId: String, title: String) {
        activeRouteId = routeId
        currentPageTitle = title
        searchQuery = ""
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(AdminColors.BgPage)
    ) {
        val usePermanentSidebar = maxWidth >= 900.dp

        val mainContentPane: @Composable () -> Unit = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AdminColors.BgPage)
                    .navigationBarsPadding()
            ) {
                AdminTopBar(
                    pageTitle = currentPageTitle,
                    adminBadgeText = uiState.adminProfile?.fullName?.split(" ")?.firstOrNull() ?: "Admin",
                    showMenuButton = !usePermanentSidebar,
                    onOpenMenu = { coroutineScope.launch { drawerState.open() } },
                    onLogout = onAdminSignOut
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 1380.dp)
                            .fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (uiState.activeError != null) {
                            AdminErrorBannerStrip(error = uiState.activeError, onDismiss = onDismissError)
                        }

                        when (activeRouteId) {
                            "dashboard" -> AdminDashboardPage(
                                uiState = uiState,
                                onNavigateRoute = ::selectRoute
                            )
                            "users" -> AdminUsersPage(
                                users = uiState.adminUsers,
                                searchQuery = searchQuery,
                                onSearchChange = { searchQuery = it },
                                onSelectUser = { selectedUser = it.id }
                            )
                            "markets-list", "markets-declare", "starline-markets", "starline-declare" -> AdminMarketsPage(
                                title = currentPageTitle,
                                markets = uiState.markets,
                                searchQuery = searchQuery,
                                onSearchChange = { searchQuery = it },
                                onEditMarket = { editingMarket = it.id }
                            )
                            "game-types" -> AdminGameTypesPage()
                            "announcements" -> AdminAnnouncementsPage(
                                uiState = uiState,
                                onOpenAddDialog = { showAddAnnouncementModal = true }
                            )
                            "notifications" -> AdminNotificationsPage(
                                uiState = uiState,
                                onBroadcast = onBroadcastNotification
                            )
                            "support" -> AdminSupportPage(
                                tickets = uiState.supportTickets,
                                onSelectTicket = { selectedTicketId = it.id },
                                onReplyToTicket = onReplyToTicket
                            )
                            "payment-gateway" -> AdminPaymentGatewayPage(
                                gateways = uiState.adminPaymentGateways,
                                onLoad = onLoadPaymentGateways,
                                onConnect = onConnectPaymentGateway,
                                onToggleActive = onTogglePaymentGateway,
                                onDelete = onDeletePaymentGateway
                            )
                            "service-settings" -> AdminSettingsPage(
                                uiState = uiState,
                                onToggleSimulatedOffline = onToggleSimulatedOffline
                            )
                            "audit" -> AdminAuditPage(
                                logs = uiState.adminAuditLogs,
                                searchQuery = searchQuery,
                                onSearchChange = { searchQuery = it }
                            )
                            "profile" -> AdminProfilePage(
                                adminProfile = uiState.adminProfile,
                                backendConfigured = uiState.backendConfigured,
                                onAdminSignOut = onAdminSignOut
                            )
                            else -> AdminGenericSectionPage(
                                title = currentPageTitle,
                                onReturnToDashboard = { selectRoute("dashboard", "Dashboard") }
                            )
                        }
                    }
                }
            }
        }

        if (usePermanentSidebar) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .width(255.dp)
                        .fillMaxHeight()
                ) {
                    AdminSidebarContent(
                        activeRouteId = activeRouteId,
                        openGroups = openGroupsList.toSet(),
                        onToggleGroup = ::toggleGroup,
                        onSelectRoute = ::selectRoute,
                        onExitToMemberApp = onBack,
                        onAdminSignOut = onAdminSignOut
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    mainContentPane()
                }
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                gesturesEnabled = false,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = AdminColors.BgSurface,
                        modifier = Modifier.width(265.dp)
                    ) {
                        AdminSidebarContent(
                            activeRouteId = activeRouteId,
                            openGroups = openGroupsList.toSet(),
                            onToggleGroup = ::toggleGroup,
                            onSelectRoute = { id, title ->
                                selectRoute(id, title)
                                coroutineScope.launch { drawerState.close() }
                            },
                            onCloseDrawer = { coroutineScope.launch { drawerState.close() } },
                            onExitToMemberApp = {
                                coroutineScope.launch { drawerState.close() }
                                onBack()
                            },
                            onAdminSignOut = {
                                coroutineScope.launch { drawerState.close() }
                                onAdminSignOut()
                            }
                        )
                    }
                }
            ) {
                mainContentPane()
            }
        }
    }

    // User Detail & Status Modal
    if (userRecord != null) {
        AdminModalDialog(
            title = userRecord.fullName,
            subtitle = "Member ID: ${userRecord.id} • ${userRecord.phone}",
            confirmText = if (userRecord.status == "Active") "Suspend" else "Activate",
            cancelText = "Close",
            onDismiss = { selectedUser = null },
            onConfirm = {
                onToggleUserStatus(userRecord.id)
                selectedUser = null
            }
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = AdminColors.BgSubtle,
                border = BorderStroke(1.dp, AdminColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Tier: ${userRecord.tier}", fontSize = 13.sp, color = AdminColors.TextPrimary)
                    Text("Status: ${userRecord.status}", fontSize = 13.sp, color = AdminColors.Primary, fontWeight = FontWeight.Bold)
                    Text("Last Active: ${userRecord.lastActive}", fontSize = 12.5.sp, color = AdminColors.TextMuted)
                }
            }
        }
    }

    // Market Schedule Result Edit Modal
    if (marketRecord != null) {
        var resultInput by rememberSaveable(marketRecord.id) { mutableStateOf(marketRecord.resultDisplay) }
        var openToggle by rememberSaveable(marketRecord.id) { mutableStateOf(marketRecord.isOpen) }
        AdminModalDialog(
            title = marketRecord.marketName,
            subtitle = "Schedule: ${marketRecord.openTime} – ${marketRecord.closeTime} (Informational)",
            confirmText = "Save Result",
            onDismiss = { editingMarket = null },
            onConfirm = {
                onUpdateMarketSchedule(marketRecord.id, resultInput, openToggle)
                editingMarket = null
            }
        ) {
            AdminInputField(
                value = resultInput,
                onValueChange = { resultInput = it },
                label = "Result Display",
                placeholder = "248 - 46 - 150"
            )
            Spacer(Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = AdminColors.BgSubtle,
                border = BorderStroke(1.dp, AdminColors.BorderStrong),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Market Status: ${if (openToggle) "OPEN" else "CLOSED"}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = AdminColors.TextPrimary
                    )
                    Switch(
                        checked = openToggle,
                        onCheckedChange = { openToggle = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = AdminColors.Primary)
                    )
                }
            }
        }
    }

    // Add Announcement Modal
    if (showAddAnnouncementModal) {
        var annTitle by rememberSaveable { mutableStateOf("") }
        var annSummary by rememberSaveable { mutableStateOf("") }
        var annBadge by rememberSaveable { mutableStateOf("NOTICE") }
        var localError by rememberSaveable { mutableStateOf<String?>(null) }
        AdminModalDialog(
            title = "Publish Announcement",
            subtitle = "Adds an official notice to the Home ticker and Announcement Center.",
            confirmText = "Publish",
            onDismiss = { showAddAnnouncementModal = false },
            onConfirm = {
                if (annTitle.isBlank() || annSummary.isBlank()) {
                    localError = "Enter both a title and summary before publishing."
                } else {
                    onAddAnnouncement(annTitle, annSummary, annBadge)
                    showAddAnnouncementModal = false
                }
            }
        ) {
            if (localError != null) {
                AdminNoticeBanner(message = localError!!, isError = true)
                Spacer(Modifier.height(10.dp))
            }
            AdminInputField(value = annBadge, onValueChange = { annBadge = it }, label = "Badge")
            Spacer(Modifier.height(10.dp))
            AdminInputField(
                value = annTitle,
                onValueChange = {
                    annTitle = it
                    localError = null
                },
                label = "Title"
            )
            Spacer(Modifier.height(10.dp))
            AdminInputField(
                value = annSummary,
                onValueChange = {
                    annSummary = it
                    localError = null
                },
                label = "Summary",
                singleLine = false,
                minLines = 3
            )
        }
    }

    // Support Ticket Status Modal
    if (ticketRecord != null) {
        AdminModalDialog(
            title = ticketRecord.subject,
            subtitle = "${ticketRecord.id} • ${ticketRecord.category.label} • ${ticketRecord.priority.label}",
            confirmText = "Advance Status",
            cancelText = "Close",
            onDismiss = { selectedTicketId = null },
            onConfirm = {
                onAdvanceTicketStatus(ticketRecord.id)
                selectedTicketId = null
            }
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = AdminColors.BgSubtle,
                border = BorderStroke(1.dp, AdminColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Current Status: ${ticketRecord.status.label}",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = AdminColors.Primary
                    )
                    Text(ticketRecord.message, fontSize = 13.sp, color = AdminColors.TextPrimary)
                }
            }
        }
    }
}
