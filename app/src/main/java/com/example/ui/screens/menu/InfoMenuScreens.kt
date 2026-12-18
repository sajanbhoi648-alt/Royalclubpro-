package com.example.ui.screens.menu

import com.example.ui.components.cinematicBackground
import com.example.ui.components.pageReveal

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.GameModeDirectory
import com.example.domain.model.MarketScheduleItem
import com.example.domain.model.modesForMarket
import com.example.ui.i18n.AppLocale
import com.example.ui.i18n.tr
import com.example.ui.theme.BrightGold
import com.example.ui.theme.HomeActionGradient
import com.example.ui.theme.HomeBrandDeep
import com.example.ui.theme.HomeBrandMid
import com.example.ui.theme.HomeClosedRed
import com.example.ui.theme.HomeGold
import com.example.ui.theme.HomeGoldLight
import com.example.ui.theme.HomeIconGradient
import com.example.ui.theme.HomeLiveGreen
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MontserratFontFamily

private val MenuLanguages = listOf("English", "हिंदी", "ಕನ್ನಡ", "తెలుగు", "मराठी", "ગુજરાતી")

/** "How to Play" guide with a language selector in the top right. */
@Composable
fun HowToPlayMenuScreen(
    dark: Boolean,
    onBack: () -> Unit,
    initialLanguage: String = "English",
    onSelectLanguage: (String) -> Unit = {}
) {
    val language = AppLocale.language
    var menuOpen by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .menuCanvasBg(dark)
            .testTag("screen_how_to_play")
    ) {
        MenuTopBar(title = tr("How to Play"), icon = Icons.Outlined.HelpOutline, onBack = onBack, dark = dark) {
            Box {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(11.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(1.dp, HomeGold.copy(alpha = 0.45f), RoundedCornerShape(11.dp))
                        .clickable { menuOpen = true }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = language,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        ),
                        color = Color.White
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = tr("Choose language"),
                        tint = HomeGoldLight,
                        modifier = Modifier.size(16.dp)
                    )
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    MenuLanguages.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(text = option, fontSize = 14.sp) },
                            onClick = {
                                onSelectLanguage(option)
                                menuOpen = false
                            }
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .pageReveal(delayMillis = 70)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HowToPlayStep(
                number = "1",
                title = tr("Pick a market"),
                body = tr("Open Home and choose the market you want to play. Check the open and close bid timings before you start."),
                dark = dark
            )
            HowToPlayStep(
                number = "2",
                title = tr("Choose your game type"),
                body = tr("Single digit, Jodi, Panna, Sangam and more are available. Each game type shows its own rate."),
                dark = dark
            )
            HowToPlayStep(
                number = "3",
                title = tr("Enter your bid"),
                body = tr("Type your number and the amount. The app shows the possible win amount before you confirm."),
                dark = dark
            )
            HowToPlayStep(
                number = "4",
                title = tr("Check your bids"),
                body = tr("Your bids live in My Bids. Results appear in Charts after the market declares."),
                dark = dark
            )
            HowToPlayStep(
                number = "5",
                title = tr("Withdraw your winnings"),
                body = tr("A winning bid is added to your wallet. Use Funds to withdraw to your bank or UPI."),
                dark = dark
            )
            MenuCard(dark = dark) {
                MenuCardTitle(title = tr("Good to know"), dark = dark, icon = Icons.Outlined.Info)
                MenuEmptyNote(
                    text = tr("Bids close before the market open time. A market that is closed for the day stops taking bids. Play with care and never spend more than you can afford."),
                    dark = dark
                )
            }
        }
    }
}

@Composable
private fun HowToPlayStep(number: String, title: String, body: String, dark: Boolean) {
    MenuCard(dark = dark) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MenuGradientBadge(text = number, size = 28)
            Text(
                text = tr(title),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = MontserratFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp
                ),
                color = menuInk(dark)
            )
        }
        Spacer(Modifier.height(8.dp))
        MenuEmptyNote(text = body, dark = dark)
    }
}

/** "User's Idea": a guided idea form with topic chips, a live counter and a tips card. */
@Composable
fun UserIdeaMenuScreen(
    dark: Boolean,
    onBack: () -> Unit,
    isSubmitting: Boolean = false,
    submitSuccess: Boolean = false,
    submitError: String? = null,
    onSubmitIdea: (topic: String, message: String) -> Unit = { _, _ -> },
    onEditIdea: () -> Unit = {}
) {
    var idea by rememberSaveable { mutableStateOf("") }
    var selectedTopic by rememberSaveable { mutableStateOf("Feature") }
    val maxChars = 500
    val hasFeedback = submitSuccess || !submitError.isNullOrBlank()
    fun clearFeedback() {
        if (hasFeedback) onEditIdea()
    }
    // The box empties only after the backend confirms the save.
    LaunchedEffect(submitSuccess) {
        if (submitSuccess) idea = ""
    }
    val topics = listOf("Feature", "Design", "Game", "Other")
    val counterColor = when {
        idea.length >= maxChars -> if (dark) Color(0xFFF87171) else HomeClosedRed
        idea.length >= 450 -> if (dark) BrightGold else Color(0xFFB36A00)
        else -> menuMuted(dark)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .menuCanvasBg(dark)
            .testTag("screen_user_idea")
    ) {
        MenuTopBar(title = tr("User's Idea"), icon = Icons.Outlined.Lightbulb, onBack = onBack, dark = dark)

        Column(
            modifier = Modifier
                .weight(1f)
                .pageReveal(delayMillis = 70)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Gradient banner, same style as the Change MPIN security card.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(HomeActionGradient)
                    .padding(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(Color.White.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lightbulb,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("Share your idea"),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = MontserratFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.5.sp
                            ),
                            color = Color.White
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tr("Your ideas help us make ROYAL CLUB PRO better."),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = InterFontFamily,
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp
                            ),
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                }
            }

            // Idea form card.
            MenuCard(dark = dark) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(HomeIconGradient),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lightbulb,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("Your Idea"),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = MontserratFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            ),
                            color = menuInk(dark)
                        )
                        Text(
                            text = tr("Write in detail so we can understand it better."),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = InterFontFamily,
                                fontSize = 11.5.sp
                            ),
                            color = menuMuted(dark)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                MenuFieldLabel(text = tr("Topic"), dark = dark)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    topics.forEach { topic ->
                        val selected = topic == selectedTopic
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = Color.Transparent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .then(
                                    if (selected) Modifier.background(HomeActionGradient)
                                    else Modifier
                                        .background(menuSoftFill(dark))
                                        .border(1.dp, menuHairline(dark), RoundedCornerShape(99.dp))
                                )
                                .clickable {
                                    selectedTopic = topic
                                    clearFeedback()
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("user_idea_topic_$topic")
                        ) {
                            Text(
                                text = tr(topic),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = MontserratFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                ),
                                color = if (selected) Color.White else menuMuted(dark)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(menuSoftFill(dark))
                        .border(1.dp, menuHairline(dark), RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    BasicTextField(
                        value = idea,
                        onValueChange = {
                            idea = it.take(maxChars)
                            clearFeedback()
                        },
                        textStyle = TextStyle(
                            fontFamily = InterFontFamily,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = menuInk(dark)
                        ),
                        cursorBrush = SolidColor(HomeBrandMid),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("user_idea_input"),
                        decorationBox = { inner ->
                            if (idea.isEmpty()) {
                                Text(
                                    text = tr("Write your idea here..."),
                                    style = TextStyle(
                                        fontFamily = InterFontFamily,
                                        fontSize = 14.sp,
                                        color = menuMuted(dark)
                                    )
                                )
                            }
                            inner()
                        }
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr("Max {0} characters", maxChars.toString()),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = InterFontFamily,
                            fontSize = 11.5.sp
                        ),
                        color = menuMuted(dark),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${idea.length}/$maxChars",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = counterColor
                    )
                }
            }

            MenuPrimaryButton(
                text = tr("SUBMIT YOUR IDEA"),
                enabled = idea.isNotBlank() && !isSubmitting,
                onClick = { onSubmitIdea(selectedTopic, idea) },
                icon = Icons.AutoMirrored.Rounded.Send,
                loading = isSubmitting,
                modifier = Modifier.testTag("user_idea_submit_button")
            )

            if (!submitError.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (dark) Color(0xFF3A1820) else Color(0xFFFFECEF),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        (if (dark) Color(0xFFF87171) else HomeClosedRed).copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("user_idea_error_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(if (dark) Color(0xFFF87171) else HomeClosedRed),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ErrorOutline,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Could not send your idea"),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = MontserratFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.5.sp
                                ),
                                color = if (dark) Color(0xFFF87171) else HomeClosedRed
                            )
                            Text(
                                text = submitError,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                ),
                                color = menuMuted(dark)
                            )
                        }
                    }
                }
            }

            if (submitSuccess) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (dark) Color(0xFF12301F) else Color(0xFFEAF9F0),
                    border = androidx.compose.foundation.BorderStroke(1.dp, HomeLiveGreen.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("user_idea_success_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(HomeLiveGreen),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Thank you!"),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = MontserratFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.5.sp
                                ),
                                color = if (dark) Color(0xFF4ADE80) else Color(0xFF0F7A3E)
                            )
                            Text(
                                text = tr("Your idea is saved for the team."),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.sp
                                ),
                                color = menuMuted(dark)
                            )
                        }
                    }
                }
            }

            // Tips card.
            MenuCard(dark = dark) {
                MenuCardTitle(title = tr("Tips for a great idea"), dark = dark, icon = Icons.Outlined.Info)
                listOf(
                    "Tell us what you want to see in the app.",
                    "Say where in the app it should be.",
                    "Explain how it helps you play better."
                ).forEach { tip ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 5.dp)
                                .size(6.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(if (dark) BrightGold else HomeBrandMid)
                        )
                        Text(
                            text = tr(tip),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = InterFontFamily,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp
                            ),
                            color = menuMuted(dark)
                        )
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
        }
    }
}

// Games Rates reads the Home theme: purple gradient header, white card, warm outline.
private val RateTableHead = Color(0xFFFBEEDD)

/** "Games Rates": Home-matched rate-sheet card with the nine game rows. */
@Composable
fun GamesRatesMenuScreen(
    markets: List<MarketScheduleItem>,
    dark: Boolean,
    onBack: () -> Unit
) {
    var gameOpen by rememberSaveable { mutableStateOf(true) }
    val activeRates = remember(markets) {
        markets.firstOrNull { it.rateCard.isNotEmpty() }?.rateCard ?: emptyMap()
    }
    val modes = remember(activeRates) { modesForMarket(activeRates) }
    // Only the nine game rows from the rate-sheet design; each row keeps its live rate.
    val rateRows = remember(modes) {
        listOf(
            0 to "Single Digit",
            2 to "Jodi Digit",
            4 to "Single Pana",
            6 to "Double Pana",
            8 to "Triple Pana",
            12 to "Red Brackets",
            16 to "Half Sangam A",
            16 to "Half Sangam B",
            17 to "Full Sangam Digits"
        ).mapNotNull { (modeIndex, title) ->
            modes.getOrNull(modeIndex)?.let { mode -> Triple(modeIndex, title, mode) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .menuCanvasBg(dark)
            .testTag("screen_games_rates")
    ) {
        MenuTopBar(title = tr("Games Rates"), icon = Icons.Outlined.WorkspacePremium, onBack = onBack, dark = dark)

        Column(
            modifier = Modifier
                .weight(1f)
                .pageReveal(delayMillis = 70)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            RateSection(
                title = tr("Game"),
                subtitle = tr("Game Win Ratio For All Bids"),
                priceHeader = tr("Game Price"),
                open = gameOpen,
                dark = dark,
                onToggle = { gameOpen = !gameOpen }
            ) {
                rateRows.forEach { (modeIndex, title, mode) ->
                    RateRow(
                        label = tr(title),
                        value = ratePriceLabel(mode.rateLabel),
                        dark = dark,
                        leading = {
                            Image(
                                painter = painterResource(
                                    id = com.example.ui.screens.play.modeIconRes(modeIndex)
                                ),
                                contentDescription = null,
                                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(
                                    if (dark) BrightGold else HomeBrandMid
                                ),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    )
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}

/** "1 Ka 95" becomes "₹1 Ka ₹95"; thousands get a comma, like ₹1,000. */
private fun ratePriceLabel(rateLabel: String): String {
    val raw = rateLabel.removePrefix("1 Ka ").trim()
    val parts = raw.split(".")
    val whole = parts.getOrNull(0)?.toLongOrNull()
    val formatted = if (whole != null) {
        String.format(java.util.Locale.US, "%,d", whole) +
            if (parts.size > 1) "." + parts[1] else ""
    } else {
        raw
    }
    return "₹1 Ka ₹$formatted"
}

@Composable
private fun RateSection(
    title: String,
    subtitle: String,
    priceHeader: String,
    open: Boolean,
    dark: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = menuSurface(dark),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (dark) Color.White.copy(alpha = 0.14f) else com.example.ui.theme.HomeOutline
        ),
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Purple gradient header, same flow as the Home action buttons.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .background(HomeActionGradient)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = MontserratFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 20.sp
                        ),
                        color = Color.White
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = InterFontFamily,
                            fontSize = 13.sp
                        ),
                        color = Color.White.copy(alpha = 0.95f)
                    )
                }
                Icon(
                    imageVector = if (open) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = title,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
            if (open) {
                // Table head row: Game Type on the left, Game Price on the right.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (dark) Color(0xFF232C49) else RateTableHead)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr("Game Type"),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = MontserratFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.5.sp,
                            letterSpacing = 0.4.sp
                        ),
                        color = if (dark) HomeGoldLight else HomeBrandDeep,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = priceHeader,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = MontserratFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.5.sp,
                            letterSpacing = 0.4.sp
                        ),
                        color = if (dark) HomeGoldLight else HomeBrandDeep
                    )
                }
                content()
            }
        }
    }
}

@Composable
private fun RateRow(
    label: String,
    value: String,
    dark: Boolean,
    leading: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        leading()
        Spacer(Modifier.width(12.dp))
        Text(
            text = tr(label),
            style = MaterialTheme.typography.bodyLarge.copy(
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp
            ),
            color = menuInk(dark),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = tr(value),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                fontFeatureSettings = "tnum"
            ),
            color = if (dark) BrightGold else HomeBrandDeep
        )
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(1.dp)
            .background(
                if (dark) menuHairline(dark) else com.example.ui.theme.HomeOutline.copy(alpha = 0.55f)
            )
    )
}

private data class LegalSection(val title: String, val body: String)

private val PrivacySections = listOf(
    LegalSection(
        "1. Data We Collect",
        "We collect your name, phone number, email and the details you enter in your profile. We also store your bids, wallet activity, device model and app version so your account stays safe."
    ),
    LegalSection(
        "2. How We Use Your Data",
        "Your data runs the service: sign-in, bids, results, wallet and support. We use it to stop fraud, to send you the alerts you asked for, and to answer your messages."
    ),
    LegalSection(
        "3. Cookies and Local Storage",
        "The app keeps a small cache on your device so the last markets and results open fast. You can clear it by clearing the app data."
    ),
    LegalSection(
        "4. Sharing",
        "We do not sell your data. We share it only with service providers that run the app, such as the cloud database, the SMS gateway and the payment partners, and only what they need."
    ),
    LegalSection(
        "5. Security",
        "Your session and MPIN are stored in encrypted storage on the device. Data in transit uses HTTPS. No method is fully safe, so keep your MPIN and OTP private."
    ),
    LegalSection(
        "6. Your Rights",
        "You can view and correct your profile, ask for a copy of your data, or ask us to delete your account. Send the request from the support screen in the app."
    ),
    LegalSection(
        "7. Age Restriction",
        "ROYAL CLUB PRO is for users of 18 years and above. If we learn that a minor holds an account, we close it."
    ),
    LegalSection(
        "8. Policy Updates",
        "When this policy changes, the new version appears here with a new date. Keep using the app after a change and the new policy applies to you."
    )
)

private val TermsSections = listOf(
    LegalSection(
        "1. Definitions",
        "\"App\" means ROYAL CLUB PRO. \"Market\" means a game market shown in the app. \"Bid\" means an entry you place on a market. \"Wallet\" means your in-app balance."
    ),
    LegalSection(
        "2. Eligibility",
        "You must be 18 years or older and must give correct details when you register. One account per person."
    ),
    LegalSection(
        "3. Your Account",
        "You are responsible for your phone number, OTP and MPIN. Tell support at once if you think someone else used your account."
    ),
    LegalSection(
        "4. Bids and Results",
        "A bid is final once it is accepted. Bids close at the market time shown in the app. Results come from the market and cannot be changed by the app."
    ),
    LegalSection(
        "5. Wallet and Payments",
        "Add funds only through the payment options in the app. Withdrawals go to the bank or UPI details you add. Wrong details can delay a payout."
    ),
    LegalSection(
        "6. Fair Use",
        "Do not use bots, scripts, or multiple accounts to abuse the app. We can pause or close an account that breaks these rules."
    ),
    LegalSection(
        "7. Service Changes",
        "We can add, change or stop a market, a game type or a feature at any time. Timings shown in the app are the final word for that day."
    ),
    LegalSection(
        "8. Limit of Liability",
        "Play with care. You take your own decision on every bid. The app is not responsible for a loss caused by your own bid choice."
    ),
    LegalSection(
        "9. Governing Terms",
        "These terms are governed by the laws that apply where the operator is registered. If one clause fails, the other clauses still apply."
    )
)

@Composable
fun PrivacyPolicyMenuScreen(dark: Boolean, onBack: () -> Unit) {
    LegalMenuScreen(
        title = tr("Privacy Policy"),
        icon = Icons.Outlined.Info,
        intro = tr("This policy explains what ROYAL CLUB PRO collects, why it collects it, and the control you have over it."),
        sections = PrivacySections,
        dark = dark,
        onBack = onBack,
        testTag = "screen_privacy_policy"
    )
}

@Composable
fun TermsMenuScreen(dark: Boolean, onBack: () -> Unit) {
    LegalMenuScreen(
        title = tr("Terms & Conditions"),
        icon = Icons.Outlined.Description,
        intro = tr("Read these terms before you use ROYAL CLUB PRO. Using the app means you accept them."),
        sections = TermsSections,
        dark = dark,
        onBack = onBack,
        testTag = "screen_terms"
    )
}

@Composable
private fun LegalMenuScreen(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    intro: String,
    sections: List<LegalSection>,
    dark: Boolean,
    onBack: () -> Unit,
    testTag: String
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .menuCanvasBg(dark)
            .testTag(testTag)
    ) {
        MenuTopBar(title = title, icon = icon, onBack = onBack, dark = dark)

        Column(
            modifier = Modifier
                .weight(1f)
                .pageReveal(delayMillis = 70)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MenuCard(dark = dark) {
                MenuEmptyNote(text = intro, dark = dark)
            }
            sections.forEach { section ->
                MenuCard(dark = dark) {
                    val number = section.title.substringBefore(".").trim()
                    val heading = section.title.substringAfter(".").trim()
                    if (number.isNotEmpty() && number.all { it.isDigit() } && heading.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            MenuGradientBadge(text = number, size = 28)
                            Text(
                                text = tr(heading),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = MontserratFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp
                                ),
                                color = menuInk(dark)
                            )
                        }
                    } else {
                        MenuCardTitle(title = tr(section.title), dark = dark)
                    }
                    MenuEmptyNote(text = tr(section.body), dark = dark)
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}
