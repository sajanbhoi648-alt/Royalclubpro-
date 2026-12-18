package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performSemanticsAction
import com.example.domain.model.MarketScheduleItem
import com.example.domain.model.MemberProfile
import com.example.domain.model.MembershipTier
import com.example.domain.model.NotificationCategory
import com.example.domain.model.NotificationItem
import com.example.ui.components.RoyalVipDrawerContent
import com.example.ui.navigation.AppRoute
import com.example.ui.theme.LocalDarkMode
import com.example.ui.theme.RoyalThemeMode
import com.example.ui.screens.menu.ChangeMpinMenuScreen
import com.example.ui.screens.menu.GamesRatesMenuScreen
import com.example.ui.screens.menu.HowToPlayMenuScreen
import com.example.ui.screens.menu.MenuSettingScreen
import com.example.ui.screens.menu.MyProfileMenuScreen
import com.example.ui.screens.menu.NotificationsMenuScreen
import com.example.ui.screens.menu.PrivacyPolicyMenuScreen
import com.example.ui.screens.menu.TermsMenuScreen
import com.example.ui.screens.menu.UserIdeaMenuScreen
import com.example.ui.screens.play.MarketResultsScreen
import com.example.ui.viewmodel.RoyalClubUiState
import java.io.File
import java.io.FileOutputStream
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Saves preview images of the side menu and every page it opens, so the
 * screens can be reviewed before any design change. Images go to
 * <repo>/menu-preview/.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xhdpi")
class MenuPagesPreviewTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val outDir: File by lazy {
        val root = generateSequence(File(System.getProperty("user.dir") ?: ".")) { it.parentFile }
            .firstOrNull { File(it, "settings.gradle.kts").exists() } ?: File("..")
        File(root, "menu-preview").apply { mkdirs() }
    }

    private val rates = mapOf(
        "single" to 10,
        "jodi" to 95,
        "sp" to 140,
        "dp" to 280,
        "tp" to 400,
        "halfSangam" to 1000,
        "fullSangam" to 5000
    )

    private val markets = listOf(
        MarketScheduleItem(
            id = "m1",
            marketName = "MADHUR MORNING",
            openTime = "11:20 AM",
            closeTime = "12:20 PM",
            resultDisplay = "136-01-128",
            isOpen = true,
            rateCard = rates
        ),
        MarketScheduleItem(
            id = "m2",
            marketName = "TIME BAZAR",
            openTime = "12:55 PM",
            closeTime = "01:55 PM",
            resultDisplay = "248-40-579",
            isOpen = true,
            rateCard = rates
        ),
        MarketScheduleItem(
            id = "m3",
            marketName = "ANMOL MORNING",
            openTime = "10:20 AM",
            closeTime = "12:00 PM",
            resultDisplay = "***-**-***",
            isOpen = false,
            rateCard = rates
        ),
        MarketScheduleItem(
            id = "m4",
            marketName = "MILAN MORNING",
            openTime = "09:15 AM",
            closeTime = "10:15 AM",
            resultDisplay = "***-**-***",
            isOpen = false,
            rateCard = rates
        )
    )

    private val member = MemberProfile(
        memberId = "RCP-10428",
        fullName = "Rahul Sharma",
        email = "rahul.sharma@example.com",
        phone = "+91 98765 43210",
        tier = MembershipTier.ROYAL_GOLD,
        memberSince = "Jan 2026",
        statusLabel = "Active",
        securityScore = 90,
        isEmailVerified = true,
        isPhoneVerified = true
    )

    private val notifications = listOf(
        NotificationItem(
            id = "n1",
            title = "Welcome to ROYAL CLUB PRO",
            description = "Your account is ready. Add funds and start playing on live markets.",
            category = NotificationCategory.ANNOUNCEMENT,
            dateLabel = "18 Dec 2026",
            timeLabel = "09:30 AM",
            isRead = false
        ),
        NotificationItem(
            id = "n2",
            title = "Withdrawal completed",
            description = "Your withdrawal of Rs 1,200 was sent to your bank account.",
            category = NotificationCategory.ACCOUNT,
            dateLabel = "17 Dec 2026",
            timeLabel = "06:10 PM",
            isRead = true
        )
    )

    @Composable
    private fun DrawerPreview(dark: Boolean = false) {
        val drawerState = rememberDrawerState(DrawerValue.Open)
        CompositionLocalProvider(LocalDarkMode provides dark) {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    RoyalVipDrawerContent(
                        walletDisplay = "\u20B9542",
                        unreadCount = 2,
                        activeRoute = AppRoute.DashboardRoute,
                        memberName = "Rahul Sharma",
                        memberPhone = "+91 98765 43210",
                        darkModeEnabled = dark,
                        versionName = "3.44",
                        isOpen = true,
                        onCloseDrawer = {},
                        onNavigate = {},
                        onSignOut = {}
                    )
                }
            ) {
                Box(Modifier.fillMaxSize().background(if (dark) Color(0xFF070B18) else Color(0xFFFDF3EC)))
            }
        }
    }

    private fun capture(name: String) {
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(1500)
        composeRule.waitForIdle()
        composeRule.runOnUiThread {
            val view = composeRule.activity.window.decorView
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            FileOutputStream(File(outDir, "$name.png")).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            println("MENU_PREVIEW $name ${view.width}x${view.height}")
        }
    }

    private fun scrollToBottom() {
        runCatching {
            composeRule.onAllNodes(hasScrollAction()).onFirst()
                .performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 100000f) }
        }
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(500)
    }

    @Test
    @Config(sdk = [34], qualifiers = "w320dp-h568dp-xhdpi")
    fun renderSmallScreenMenu() {
        composeRule.setContent {
            MaterialTheme { DrawerPreview(dark = false) }
        }
        capture("menu_small")
    }

    @Test
    fun renderLargeFontMenu() {
        composeRule.setContent {
            val d = androidx.compose.ui.platform.LocalDensity.current
            CompositionLocalProvider(
                androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(d.density, fontScale = 1.5f)
            ) {
                MaterialTheme { DrawerPreview(dark = false) }
            }
        }
        capture("menu_large_font")
    }

    @Test
    fun renderMenuPages() {
        var page by mutableStateOf("menu")

        composeRule.setContent {
            MaterialTheme {
                Box(Modifier.fillMaxSize()) {
                    when (page) {
                        "menu" -> DrawerPreview(dark = false)
                        "menu_dark" -> DrawerPreview(dark = true)
                        "profile" -> MyProfileMenuScreen(
                            member = member,
                            language = "English",
                            dark = false,
                            onBack = {}
                        )
                        "change_mpin" -> ChangeMpinMenuScreen(
                            dark = false,
                            onBack = {},
                            onSave = { _, _ -> }
                        )
                        "change_mpin_forgot" -> ChangeMpinMenuScreen(
                            dark = false,
                            onBack = {},
                            onSave = { _, _ -> },
                            phone = "9876543210",
                            initialForgotMode = true
                        )
                        "change_mpin_reset" -> ChangeMpinMenuScreen(
                            dark = false,
                            onBack = {},
                            onSave = { _, _ -> },
                            phone = "9876543210",
                            otpSentContact = "9876543210",
                            otpCooldownSeconds = 24,
                            initialForgotMode = true
                        )
                        "charts" -> MarketResultsScreen(
                            uiState = RoyalClubUiState(
                                isAuthenticated = true,
                                markets = markets,
                                walletBalance = 542.0
                            ),
                            onRefresh = {},
                            onDismissError = {},
                            onOpenMarketCharts = {},
                            onOpenMarketPlay = {},
                            onOpenAddFunds = {},
                            onOpenNotifications = {},
                            onBack = {}
                        )
                        "notifications" -> NotificationsMenuScreen(
                            notifications = notifications,
                            isLoading = false,
                            dark = false,
                            onBack = {}
                        )
                        "how_to_play" -> HowToPlayMenuScreen(
                            dark = false,
                            onBack = {},
                            initialLanguage = "English"
                        )
                        "user_idea" -> UserIdeaMenuScreen(
                            dark = false,
                            onBack = {}
                        )
                        "user_idea_success" -> UserIdeaMenuScreen(
                            dark = false,
                            onBack = {},
                            submitSuccess = true
                        )
                        "user_idea_error" -> UserIdeaMenuScreen(
                            dark = false,
                            onBack = {},
                            submitError = "You appear to be offline. Check your internet and try again."
                        )
                        "games_rates" -> GamesRatesMenuScreen(
                            markets = markets,
                            dark = false,
                            onBack = {}
                        )
                        "privacy" -> PrivacyPolicyMenuScreen(
                            dark = false,
                            onBack = {}
                        )
                        "terms" -> TermsMenuScreen(
                            dark = false,
                            onBack = {}
                        )
                        "settings" -> MenuSettingScreen(
                            dark = false,
                            onBack = {},
                            mainNotification = true,
                            marketNotification = true,
                            biometricEnabled = false,
                            language = "English",
                            onToggleMainNotification = {},
                            onToggleMarketNotification = {},
                            onToggleBiometric = {},
                            onSelectLanguage = {}
                        )
                    }
                }
            }
        }

        val pages = listOf(
            "menu",
            "menu_dark",
            "profile",
            "change_mpin",
            "change_mpin_forgot",
            "change_mpin_reset",
            "charts",
            "notifications",
            "how_to_play",
            "user_idea",
            "user_idea_success",
            "user_idea_error",
            "games_rates",
            "privacy",
            "terms",
            "settings"
        )
        val scrollablePages = setOf(
            "profile",
            "charts",
            "notifications",
            "how_to_play",
            "user_idea",
            "user_idea_success",
            "user_idea_error",
            "games_rates",
            "privacy",
            "terms",
            "settings"
        )

        composeRule.waitForIdle()
        for (name in pages) {
            composeRule.runOnUiThread {
                RoyalThemeMode.dark = name.endsWith("_dark")
                page = name
            }
            composeRule.waitForIdle()
            capture("menu_$name")
            if (name in scrollablePages) {
                scrollToBottom()
                capture("menu_${name}_bottom")
            }
        }
    }
}
