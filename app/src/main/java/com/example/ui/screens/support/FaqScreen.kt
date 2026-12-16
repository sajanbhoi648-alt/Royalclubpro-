package com.example.ui.screens.support

import com.example.ui.components.cinematicBackground
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.FaqItem
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalPrimaryButton
import com.example.ui.components.RoyalTextField
import com.example.ui.components.RoyalPageBadge
import com.example.ui.components.RoyalTopBar
import com.example.ui.theme.CardBackground
import com.example.ui.theme.MainBackground
import com.example.ui.theme.MainText
import com.example.ui.theme.OnPurpleContainer
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PurpleContainer
import com.example.ui.theme.PurpleInk
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftBackground
import com.example.ui.theme.WarmOutline
import com.example.ui.i18n.tr

@Composable
fun FaqScreen(
    faqs: List<FaqItem>,
    onBack: () -> Unit,
    onContactSupport: () -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    var expandedId by rememberSaveable { mutableStateOf<String?>(faqs.firstOrNull()?.id) }

    val categories = FAQ_CATEGORIES

    val filteredFaqs = remember(faqs, searchQuery, selectedCategory) {
        faqs.filter { item ->
            val matchesCategory = selectedCategory == "All" || item.category.equals(selectedCategory, ignoreCase = true)
            val matchesQuery = searchQuery.isBlank() ||
                tr(item.question).contains(searchQuery, ignoreCase = true) ||
                tr(item.answer).contains(searchQuery, ignoreCase = true)
            matchesCategory && matchesQuery
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground(),
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            RoyalTopBar(
                badge = RoyalPageBadge.HELP,
                title = tr("HELP & FAQ"),
                subtitle = tr("Frequently Asked Questions"),
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                                .padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
            ) {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
                    RoyalTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = tr("Search questions"),
                        placeholder = tr("Search MPIN, biometrics, notifications..."),
                        leadingIcon = Icons.Outlined.Search,
                        modifier = Modifier.testTag("faq_search_input")
                    )

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { category ->
                            val selected = selectedCategory == category
                            FilterChip(
                                selected = selected,
                                onClick = { selectedCategory = category },
                                label = { Text(tr(category), style = MaterialTheme.typography.labelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PrimaryPurple,
                                    selectedLabelColor = Color.White,
                                    containerColor = CardBackground,
                                    labelColor = MainText
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = WarmOutline
                                )
                            )
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (filteredFaqs.isEmpty()) {
                        item(key = "faq_empty", contentType = "faq_empty") {
                            RoyalCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = tr("No matching help articles found."),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MainText
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = tr("Try a different keyword or reach out directly to our Concierge Support team."),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SecondaryText
                                )
                            }
                        }
                    } else {
                        items(
                            items = filteredFaqs,
                            key = { it.id },
                            contentType = { "faq_item" }
                        ) { item ->
                            val isExpanded = expandedId == item.id
                            RoyalCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable {
                                        expandedId = if (isExpanded) null else item.id
                                    },
                                contentPadding = PaddingValues(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = PurpleContainer
                                    ) {
                                        Text(
                                            text = tr(item.category).uppercase(),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = OnPurpleContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Icon(
                                        imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = if (isExpanded) tr("Collapse") else tr("Expand"),
                                        tint = PurpleInk
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = tr(item.question),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MainText
                                )
                                AnimatedVisibility(visible = isExpanded) {
                                    Column {
                                        Spacer(Modifier.height(10.dp))
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = SoftBackground
                                        ) {
                                            Text(
                                                text = tr(item.answer),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = SecondaryText,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "faq_support_footer", contentType = "faq_support_footer") {
                        Spacer(Modifier.height(6.dp))
                        RoyalCard(contentPadding = PaddingValues(18.dp)) {
                            Text(
                                text = tr("Still Need Assistance?"),
                                style = MaterialTheme.typography.titleMedium,
                                color = MainText
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = tr("Our 24/7 concierge specialists are ready via WhatsApp, Telegram, or in-app tickets."),
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryText
                            )
                            Spacer(Modifier.height(14.dp))
                            RoyalPrimaryButton(
                                text = tr("Contact Customer Support"),
                                icon = Icons.Outlined.SupportAgent,
                                onClick = onContactSupport,
                                modifier = Modifier.testTag("faq_contact_support_button")
                            )
                        }
                        Spacer(Modifier.height(18.dp))
                    }
                }
            }
        }
    }
}

private val FAQ_CATEGORIES = listOf("All", "Account", "Security", "Notifications", "Membership")
