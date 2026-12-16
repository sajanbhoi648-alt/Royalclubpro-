package com.example.ui.screens.announcements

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.AnnouncementItem
import com.example.ui.i18n.tr
import com.example.ui.i18n.trServer
import com.example.ui.components.ApiErrorBanner
import com.example.ui.components.PeachScreenHeader
import com.example.ui.components.ProModalDialog
import com.example.ui.components.RoyalPulseDot
import com.example.ui.components.RoyalSkeletonList
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.PeachCanvasBrush
import com.example.ui.theme.PeachGold
import com.example.ui.theme.PeachHairline
import com.example.ui.theme.PeachInk
import com.example.ui.theme.PeachMutedInk
import com.example.ui.theme.PeachSoftFill
import com.example.ui.theme.SecondaryText
import com.example.ui.viewmodel.RoyalClubUiState

@Composable
fun AnnouncementCenterScreen(
    uiState: RoyalClubUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onDismissError: () -> Unit,
    onOpenMarketResults: (() -> Unit)? = null
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedBadge by rememberSaveable { mutableStateOf("ALL") }
    var selectedAnnouncement by remember { mutableStateOf<AnnouncementItem?>(null) }

    val badges = remember(uiState.announcements) {
        listOf("ALL") + uiState.announcements.map { it.badge.uppercase() }.distinct()
    }

    val filtered = remember(uiState.announcements, searchQuery, selectedBadge) {
        uiState.announcements.filter { item ->
            val matchesBadge = selectedBadge == "ALL" || item.badge.equals(selectedBadge, ignoreCase = true)
            val matchesSearch = searchQuery.isBlank() ||
                item.title.contains(searchQuery, ignoreCase = true) ||
                item.summary.contains(searchQuery, ignoreCase = true)
            matchesBadge && matchesSearch
        }
    }

    // Admin panel Settings page: Notice Board / Rules & Regulations rich text.
    val noticeBoardText = remember(uiState.noticeBoardHtml) {
        htmlToPlainText(uiState.noticeBoardHtml)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground()
            .testTag("announcement_center_screen")
    ) {
        PeachScreenHeader(
            title = tr("Notice Board/ Rules & Regulations"),
            onBack = onBack,
            trailing = {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onRefresh),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = tr("Refresh announcements"),
                        tint = PeachInk,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (uiState.activeError != null) {
                    ApiErrorBanner(
                        error = uiState.activeError,
                        onDismiss = onDismissError,
                        onRetry = onRefresh
                    )
                }

                if (onOpenMarketResults != null) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = com.example.ui.theme.CardBackground,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onOpenMarketResults)
                            .testTag("notice_board_market_results_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr("Daily Market Results"),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                ),
                                color = PeachInk,
                                modifier = Modifier.weight(1f)
                            )
                            RoyalPulseDot(color = PeachGold, dotSize = 6.dp)
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = PeachGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                PeachSearchField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it }
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    badges.forEach { badge ->
                        val selected = selectedBadge == badge
                        FilterChip(
                            selected = selected,
                            onClick = { selectedBadge = badge },
                            label = {
                                Text(
                                    text = tr(badge),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = InterFontFamily
                                    )
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PeachGold,
                                selectedLabelColor = Color.White,
                                containerColor = com.example.ui.theme.CardBackground,
                                labelColor = PeachInk
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = PeachHairline
                            )
                        )
                    }
                }
            }

            val hasNoticeBoard = noticeBoardText.isNotBlank()
            when {
                filtered.isEmpty() && !hasNoticeBoard && uiState.isRefreshing -> {
                    RoyalSkeletonList(
                        count = 4,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
                filtered.isEmpty() && !hasNoticeBoard -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tr("Data Not Found"),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = InterFontFamily,
                                fontSize = 15.sp
                            ),
                            color = PeachMutedInk
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (hasNoticeBoard) {
                            item(key = "admin_notice_board", contentType = "notice_board") {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = com.example.ui.theme.CardBackground,
                                    border = BorderStroke(1.dp, PeachHairline),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("notice_board_admin_card")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = tr("Notice Board / Rules & Regulations"),
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp
                                            ),
                                            color = PeachGold
                                        )
                                        Text(
                                            text = trServer(noticeBoardText),
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontFamily = InterFontFamily,
                                                fontSize = 14.sp,
                                                lineHeight = 20.sp
                                            ),
                                            color = PeachInk
                                        )
                                    }
                                }
                            }
                        }
                        items(
                            items = filtered,
                            key = { it.id },
                            contentType = { "announcement_text" }
                        ) { ann ->
                            var expanded by remember(ann.id) { mutableStateOf(false) }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedAnnouncement = ann }
                                    .testTag("announcement_card_${ann.id}")
                            ) {
                                Text(
                                    text = trServer(ann.title),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        lineHeight = 21.sp
                                    ),
                                    color = PeachInk
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = trServer(ann.badge).uppercase() + "  •  " + ann.timestamp,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = InterFontFamily,
                                        fontSize = 11.sp
                                    ),
                                    color = PeachMutedInk
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = trServer(if (expanded && ann.fullContent.isNotBlank()) ann.fullContent else ann.summary),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = InterFontFamily,
                                        fontSize = 14.sp,
                                        lineHeight = 20.sp
                                    ),
                                    color = PeachInk
                                )
                                if (ann.fullContent.isNotBlank() && ann.fullContent != ann.summary) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = if (expanded) tr("Show Less") else tr("Read More"),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = PeachGold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .clickable { expanded = !expanded }
                                            .padding(vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        item(key = "announcements_bottom_spacer", contentType = "spacer") {
                            Spacer(Modifier.height(20.dp))
                        }
                    }
                }
            }
        }
    }

    if (selectedAnnouncement != null) {
        val ann = selectedAnnouncement!!
        ProModalDialog(
            badge = trServer(ann.badge),
            title = trServer(ann.title),
            description = ann.timestamp,
            confirmText = tr("Done"),
            showCancel = false,
            onDismiss = { selectedAnnouncement = null },
            onConfirm = { selectedAnnouncement = null }
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = PeachSoftFill,
                border = BorderStroke(1.dp, PeachHairline)
            ) {
                Text(
                    text = trServer(ann.fullContent.ifBlank { ann.summary }),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryText,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    }
}

@Composable
private fun PeachSearchField(
    value: String,
    onValueChange: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(com.example.ui.theme.CardBackground)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = InterFontFamily,
                fontSize = 14.sp,
                color = PeachInk
            ),
            cursorBrush = SolidColor(PeachInk),
            modifier = Modifier
                .weight(1f)
                .testTag("announcement_search_input"),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) {
                        Text(
                            text = tr("Search announcements"),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = InterFontFamily,
                                fontSize = 14.sp
                            ),
                            color = PeachMutedInk
                        )
                    }
                    inner()
                }
            }
        )
    }
}

/** Turns the admin rich text HTML into clean lines for the app notice board. */
private fun htmlToPlainText(html: String): String {
    if (html.isBlank()) return ""
    var text = html
    text = text.replace(Regex("(?i)<br\\s*/?>"), "\n")
    text = text.replace(Regex("(?i)</(p|div|h[1-6]|li|tr|ul|ol)>"), "\n")
    text = text.replace(Regex("(?i)<li[^>]*>"), "• ")
    text = text.replace(Regex("(?i)</t[dh]>"), "  ")
    text = text.replace(Regex("<[^>]+>"), "")
    text = text
        .replace("&nbsp;", " ")
        .replace("&#160;", " ")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
    text = text.replace(Regex("&#(\\d+);")) { match ->
        match.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: match.value
    }
    return text.lines()
        .map { it.replace(Regex("[ \\t]+"), " ").trim() }
        .filter { it.isNotEmpty() }
        .joinToString("\n")
}
