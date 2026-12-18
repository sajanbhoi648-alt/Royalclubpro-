package com.example.ui.screens.admin

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.domain.model.ApiError
import androidx.compose.foundation.layout.heightIn
import com.example.ui.components.RoyalPopupDialogFrame

/**
 * Exact CSS tokens from the RoyalClub Admin Panel HTML reference.
 */
object AdminColors {
    val BgPage = Color(0xFFF4F6F9)
    val BgSurface = Color(0xFFFFFFFF)
    val BgSubtle = Color(0xFFF8FAFC)
    val BgHover = Color(0xFFF1F5F9)
    val BgActive = Color(0xFFEEF2FF)

    val TextPrimary = Color(0xFF1E293B)
    val TextSecondary = Color(0xFF475569)
    val TextMuted = Color(0xFF64748B)

    val Primary = Color(0xFF3B5BDB)
    val PrimaryHover = Color(0xFF2F4BC7)
    val PrimaryLight = Color(0xFFDBE4FF)
    val SafeBannerBorder = Color(0xFFC7D2FE)

    val Border = Color(0xFFE2E8F0)
    val BorderStrong = Color(0xFFCBD5E1)

    // 6 Pastel Tints for KPI icon tiles & Ank 0-9 cards
    val TintBlue = Color(0xFFEAF2FF)
    val TintMint = Color(0xFFE8F8F2)
    val TintRose = Color(0xFFFDECEF)
    val TintAmber = Color(0xFFFFF7E6)
    val TintLavender = Color(0xFFF3E8FF)
    val TintCyan = Color(0xFFE6F7FA)

    val PastelTints = listOf(TintBlue, TintMint, TintRose, TintAmber, TintLavender, TintCyan)

    // Status & Alert semantic colors
    val MintBg = TintMint
    val MintText = Color(0xFF0F766E)
    val BlueBg = Color(0xFFEFF6FF)
    val BlueBorder = Color(0xFFBFDBFE)
    val BlueText = Color(0xFF1D4ED8)
    val RoseBg = Color(0xFFFEF2F2)
    val RoseButtonBg = Color(0xFFFFF1F2)
    val RoseBorder = Color(0xFFFECACA)
    val RoseText = Color(0xFFB91C1C)
    val AmberBg = TintAmber
    val AmberText = Color(0xFFB45309)
    val NeutralBadgeBg = Color(0xFFF1F5F9)
}

enum class AdminBadgeTone {
    NEUTRAL,
    MINT,
    BLUE,
    ROSE,
    AMBER
}

@Composable
fun AdminBrandBadge(
    size: Dp = 30.dp,
    fontSizeSp: Float = 13f,
    cornerRadius: Dp = 8.dp
) {
    Surface(
        modifier = Modifier.size(size),
        shape = RoundedCornerShape(cornerRadius),
        color = AdminColors.TintBlue
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = "RC",
                color = AdminColors.Primary,
                fontWeight = FontWeight.ExtraBold,
                fontSize = fontSizeSp.sp
            )
        }
    }
}

@Composable
fun AdminPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    icon: ImageVector? = null,
    fullWidth: Boolean = false
) {
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        modifier = (if (fullWidth) modifier.fillMaxWidth() else modifier).height(42.dp),
        shape = RoundedCornerShape(6.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = AdminColors.Primary,
            contentColor = Color.White,
            disabledContainerColor = AdminColors.Primary.copy(alpha = 0.6f),
            disabledContentColor = Color.White
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = Color.White
            )
            Spacer(Modifier.width(8.dp))
        } else if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AdminOutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    fullWidth: Boolean = false
) {
    OutlinedButton(
        onClick = onClick,
        modifier = (if (fullWidth) modifier.fillMaxWidth() else modifier).height(42.dp),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, AdminColors.BorderStrong),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = AdminColors.BgSurface,
            contentColor = AdminColors.TextPrimary
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AdminSmallActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isDanger: Boolean = false
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(6.dp),
        color = if (isDanger) AdminColors.RoseButtonBg else AdminColors.BgSurface,
        border = BorderStroke(1.dp, if (isDanger) AdminColors.RoseBorder else AdminColors.BorderStrong)
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (isDanger) AdminColors.RoseText else AdminColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
        )
    }
}

@Composable
fun AdminInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    leadingIcon: ImageVector? = null,
    trailingContent: @Composable (() -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = true,
    minLines: Int = 1
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (label.isNotBlank()) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = AdminColors.TextSecondary
            )
        }
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                if (placeholder.isNotBlank()) {
                    Text(placeholder, color = AdminColors.TextMuted, fontSize = 14.sp)
                }
            },
            leadingIcon = leadingIcon?.let {
                { Icon(it, contentDescription = null, tint = AdminColors.TextMuted, modifier = Modifier.size(18.dp)) }
            },
            trailingIcon = trailingContent,
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            singleLine = singleLine,
            minLines = minLines,
            shape = RoundedCornerShape(6.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AdminColors.Primary,
                unfocusedBorderColor = AdminColors.BorderStrong,
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                cursorColor = AdminColors.Primary,
                focusedTextColor = AdminColors.TextPrimary,
                unfocusedTextColor = AdminColors.TextPrimary
            )
        )
    }
}

@Composable
fun AdminPanelCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = AdminColors.BgSurface,
        border = BorderStroke(1.dp, AdminColors.Border),
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

/**
 * Exact recreation of .kpi-card: white card with label, bold 20sp value, sublabel on left
 * and 38dp pastel-tinted icon container on right.
 */
@Composable
fun AdminKpiCard(
    label: String,
    value: String,
    subtitle: String,
    iconEmoji: String,
    tintColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = AdminColors.BgSurface,
        border = BorderStroke(1.dp, AdminColors.Border),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = AdminColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = value,
                    fontSize = 20.sp,
                    lineHeight = 25.sp,
                    fontWeight = FontWeight.Bold,
                    color = AdminColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    color = AdminColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tintColor),
                contentAlignment = Alignment.Center
            ) {
                Text(text = iconEmoji, fontSize = 18.sp)
            }
        }
    }
}

@Composable
fun AdminBadge(
    text: String,
    tone: AdminBadgeTone
) {
    val (bg, fg) = when (tone) {
        AdminBadgeTone.MINT -> AdminColors.MintBg to AdminColors.MintText
        AdminBadgeTone.BLUE -> AdminColors.TintBlue to AdminColors.BlueText
        AdminBadgeTone.ROSE -> AdminColors.TintRose to AdminColors.RoseText
        AdminBadgeTone.AMBER -> AdminColors.AmberBg to AdminColors.AmberText
        AdminBadgeTone.NEUTRAL -> AdminColors.NeutralBadgeBg to AdminColors.TextSecondary
    }
    Surface(shape = CircleShape, color = bg) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun AdminNoticeBanner(
    message: String,
    isError: Boolean = false,
    onDismiss: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (isError) AdminColors.RoseBg else AdminColors.BlueBg,
        border = BorderStroke(1.dp, if (isError) AdminColors.RoseBorder else AdminColors.BlueBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = message,
                fontSize = 13.sp,
                color = if (isError) AdminColors.RoseText else AdminColors.BlueText,
                modifier = Modifier.weight(1f)
            )
            if (onDismiss != null) {
                TextButton(onClick = onDismiss) {
                    Text(
                        text = "Dismiss",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isError) AdminColors.RoseText else AdminColors.BlueText
                    )
                }
            }
        }
    }
}

@Composable
fun AdminErrorBannerStrip(
    error: ApiError?,
    onDismiss: () -> Unit
) {
    if (error == null) return
    val text = when (error) {
        is ApiError.NetworkOffline -> "Connection offline. Restore network access and retry."
        is ApiError.BackendNotConfigured -> error.message
        is ApiError.ValidationError -> error.message
        is ApiError.Unauthorized -> error.message
        is ApiError.Forbidden -> error.message
        is ApiError.ServerError -> "Server error (${error.code}): ${error.message}"
    }
    AdminNoticeBanner(message = text, isError = true, onDismiss = onDismiss)
}

@Composable
fun AdminModalDialog(
    title: String,
    subtitle: String? = null,
    confirmText: String = "Save",
    cancelText: String = "Cancel",
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    RoyalPopupDialogFrame(onDismissRequest = onDismiss) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(200)) +
                scaleIn(
                    initialScale = 0.90f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ),
            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.94f)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 380.dp),
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                shadowElevation = 10.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 560.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = title,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = AdminColors.TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close",
                                tint = AdminColors.TextMuted
                            )
                        }
                    }
                    if (!subtitle.isNullOrBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(text = subtitle, fontSize = 12.5.sp, color = AdminColors.TextMuted)
                    }
                    Spacer(Modifier.height(12.dp))
                    content()
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AdminOutlineButton(text = cancelText, onClick = onDismiss, modifier = Modifier.weight(1f))
                        AdminPrimaryButton(text = confirmText, onClick = onConfirm, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

data class AdminNavChild(
    val id: String,
    val label: String
)

data class AdminNavItem(
    val id: String,
    val label: String,
    val iconSymbol: String,
    val children: List<AdminNavChild> = emptyList()
)

val ROYAL_CLUB_ADMIN_NAV_ITEMS = listOf(
    AdminNavItem("dashboard", "Dashboard", "⊞"),
    AdminNavItem("slider-images", "Slider Images", "🖼"),
    AdminNavItem("profile", "Profile", "👤"),
    AdminNavItem("users", "Users", "👥"),
    AdminNavItem(
        id = "app-data",
        label = "App Data",
        iconSymbol = "⚙",
        children = listOf(
            AdminNavChild("service-settings", "Service Settings"),
            AdminNavChild("announcements", "Announcements"),
            AdminNavChild("support", "Support Queue"),
            AdminNavChild("audit", "Audit Logs")
        )
    ),
    AdminNavItem("gifts", "Gifts", "🎁"),
    AdminNavItem(
        id = "markets",
        label = "Markets",
        iconSymbol = "📈",
        children = listOf(
            AdminNavChild("markets-list", "Markets"),
            AdminNavChild("markets-bids", "Bids"),
            AdminNavChild("markets-declare", "Declare Result"),
            AdminNavChild("markets-prediction", "Prediction"),
            AdminNavChild("markets-win-history", "Win History")
        )
    ),
    AdminNavItem(
        id = "starline",
        label = "Star Line Markets",
        iconSymbol = "★",
        children = listOf(
            AdminNavChild("starline-markets", "Markets"),
            AdminNavChild("starline-bids", "Bids"),
            AdminNavChild("starline-declare", "Declare Result"),
            AdminNavChild("starline-prediction", "Prediction"),
            AdminNavChild("starline-win-history", "Win History")
        )
    ),
    AdminNavItem("game-types", "Game Types", "🎮"),
    AdminNavItem("transactions", "Transactions", "💳"),
    AdminNavItem("payment-gateway", "Payment Gateway", "🏦"),
    AdminNavItem("notifications", "Notifications", "🔔"),
    AdminNavItem("sub-admins", "Sub Admins", "🛡"),
    AdminNavItem("withdraw-history", "Withdraw History", "↗"),
    AdminNavItem("deposit-history", "Deposit History", "↙"),
    AdminNavItem("change-password", "Change Password", "🔑")
)

@Composable
fun AdminSidebarContent(
    activeRouteId: String,
    openGroups: Set<String>,
    onToggleGroup: (String) -> Unit,
    onSelectRoute: (routeId: String, title: String) -> Unit,
    onCloseDrawer: (() -> Unit)? = null,
    onExitToMemberApp: () -> Unit,
    onAdminSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = AdminColors.BgSurface,
        border = BorderStroke(1.dp, AdminColors.Border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // .sidebar-header (56dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AdminBrandBadge()
                    Text(
                        text = "RoyalClub Admin",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = AdminColors.TextPrimary
                    )
                }
                if (onCloseDrawer != null) {
                    Surface(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onCloseDrawer),
                        shape = RoundedCornerShape(6.dp),
                        color = AdminColors.BgSurface,
                        border = BorderStroke(1.dp, AdminColors.Border)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("✕", fontSize = 14.sp, color = AdminColors.TextPrimary)
                        }
                    }
                }
            }
            HorizontalDivider(color = AdminColors.Border)

            // .nav-list
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 10.dp)
            ) {
                ROYAL_CLUB_ADMIN_NAV_ITEMS.forEach { item ->
                    if (item.children.isNotEmpty()) {
                        val isOpen = openGroups.contains(item.id)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onToggleGroup(item.id) }
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                                .testTag("admin_group_${item.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(item.iconSymbol, fontSize = 14.sp)
                                Text(
                                    text = item.label,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AdminColors.TextSecondary
                                )
                            }
                            Text(
                                text = if (isOpen) "▾" else "▸",
                                fontSize = 13.sp,
                                color = AdminColors.TextMuted
                            )
                        }

                        if (isOpen) {
                            Column(modifier = Modifier.padding(start = 28.dp, bottom = 4.dp)) {
                                item.children.forEach { child ->
                                    val selected = activeRouteId == child.id
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (selected) AdminColors.BgActive else Color.Transparent)
                                            .clickable {
                                                onSelectRoute(child.id, "${item.label} - ${child.label}")
                                            }
                                            .padding(horizontal = 10.dp, vertical = 7.dp)
                                            .testTag("admin_nav_${child.id}")
                                    ) {
                                        Text(
                                            text = child.label,
                                            fontSize = 13.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Bold,
                                            color = if (selected) AdminColors.Primary else AdminColors.TextMuted
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        val selected = activeRouteId == item.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (selected) AdminColors.BgActive else Color.Transparent)
                                .clickable { onSelectRoute(item.id, item.label) }
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                                .testTag("admin_nav_${item.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(item.iconSymbol, fontSize = 14.sp)
                            Text(
                                text = item.label,
                                fontSize = 13.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Bold,
                                color = if (selected) AdminColors.Primary else AdminColors.TextSecondary
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = AdminColors.Border)
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AdminOutlineButton(
                    text = "Back to Member App",
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    fullWidth = true,
                    onClick = onExitToMemberApp
                )
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onAdminSignOut)
                        .testTag("admin_sidebar_logout_button"),
                    shape = RoundedCornerShape(6.dp),
                    color = AdminColors.RoseButtonBg,
                    border = BorderStroke(1.dp, AdminColors.RoseBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 9.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            tint = AdminColors.RoseText,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Logout", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AdminColors.RoseText)
                    }
                }
            }
        }
    }
}

/**
 * Exact recreation of .topbar (56dp height, hamburger button, page title, admin-chip, logout icon button).
 */
@Composable
fun AdminTopBar(
    pageTitle: String,
    adminBadgeText: String,
    showMenuButton: Boolean,
    onOpenMenu: () -> Unit,
    onLogout: () -> Unit
) {
    Surface(
        color = AdminColors.BgSurface,
        border = BorderStroke(1.dp, AdminColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(56.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (showMenuButton) {
                    Surface(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onOpenMenu)
                            .testTag("admin_drawer_menu_button"),
                        shape = RoundedCornerShape(6.dp),
                        color = AdminColors.BgSurface,
                        border = BorderStroke(1.dp, AdminColors.Border)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Menu,
                                contentDescription = "Toggle Menu",
                                tint = AdminColors.TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Text(
                    text = pageTitle,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = AdminColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = AdminColors.BgSubtle,
                    border = BorderStroke(1.dp, AdminColors.Border)
                ) {
                    Text(
                        text = adminBadgeText,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = AdminColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                Surface(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onLogout)
                        .testTag("admin_topbar_logout_button"),
                    shape = RoundedCornerShape(6.dp),
                    color = AdminColors.BgSurface,
                    border = BorderStroke(1.dp, AdminColors.Border)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = "Logout",
                            tint = AdminColors.TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
