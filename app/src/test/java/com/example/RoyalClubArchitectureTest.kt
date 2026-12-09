package com.example

import com.example.data.remote.NetworkClientFactory
import com.example.domain.model.AdminSection
import com.example.domain.model.MarketDataSanitizer
import com.example.domain.model.MarketScheduleItem
import com.example.domain.model.NotificationCategory
import com.example.domain.model.NotificationItem
import com.example.domain.model.SupportTicket
import com.example.domain.model.SupportCategory
import com.example.domain.model.TicketPriority
import com.example.ui.screens.play.buildWeeklyChartRows
import com.example.ui.viewmodel.NotificationFilter
import com.example.ui.viewmodel.RoyalClubUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RoyalClubArchitectureTest {

    @Test
    fun marketChartEntriesParseOpenJodiCloseCorrectly() {
        val market = MarketScheduleItem(
            id = "kalyan_test",
            marketName = "KALYAN TEST",
            openTime = "04:10 PM",
            closeTime = "06:10 PM",
            resultDisplay = "248 - 46 - 150",
            isOpen = true,
            chartRows = listOf(
                "Today" to "248 - 46 - 150",
                "Yesterday" to "139 - 35 - 780",
                "Fallback" to "999"
            )
        )

        val entries = market.parsedChartEntries()
        assertEquals(3, entries.size)

        assertEquals("Today", entries[0].dateLabel)
        assertEquals("248", entries[0].openPanna)
        assertEquals("46", entries[0].jodi)
        assertEquals("150", entries[0].closePanna)
        assertEquals("248 - 46 - 150", entries[0].fullDisplay)

        assertEquals("139", entries[1].openPanna)
        assertEquals("35", entries[1].jodi)
        assertEquals("780", entries[1].closePanna)

        assertEquals("999", entries[2].openPanna)
        assertEquals("**", entries[2].jodi)
        assertEquals("***", entries[2].closePanna)
    }

    @Test
    fun adminConsoleIncludesProfileAndAllOperationalSections() {
        assertEquals(9, AdminSection.entries.size)
        assertTrue(AdminSection.entries.contains(AdminSection.OVERVIEW))
        assertTrue(AdminSection.entries.contains(AdminSection.USERS))
        assertTrue(AdminSection.entries.contains(AdminSection.MARKET_RESULTS))
        assertTrue(AdminSection.entries.contains(AdminSection.ANNOUNCEMENTS))
        assertTrue(AdminSection.entries.contains(AdminSection.NOTIFICATIONS))
        assertTrue(AdminSection.entries.contains(AdminSection.SUPPORT))
        assertTrue(AdminSection.entries.contains(AdminSection.SETTINGS))
        assertTrue(AdminSection.entries.contains(AdminSection.AUDIT))
        assertTrue(AdminSection.entries.contains(AdminSection.PROFILE))
    }

    @Test
    fun networkTokenLifecycleClearsCleanly() {
        NetworkClientFactory.clearAuthToken()
        assertFalse(NetworkClientFactory.hasActiveToken())

        NetworkClientFactory.setAuthToken("sample-jwt-token")
        assertTrue(NetworkClientFactory.hasActiveToken())

        NetworkClientFactory.clearAuthToken()
        assertFalse(NetworkClientFactory.hasActiveToken())
    }

    @Test
    fun uiStateDefaultsEnforceUnauthenticatedAdminAndFiltersNotifications() {
        val notifications = listOf(
            NotificationItem("1", "Welcome", "Body 1", NotificationCategory.ANNOUNCEMENT, "Today", "10:00", isRead = false),
            NotificationItem("2", "Security", "Body 2", NotificationCategory.SECURITY, "Today", "09:00", isRead = true)
        )
        val state = RoyalClubUiState(
            notifications = notifications,
            notificationFilter = NotificationFilter.UNREAD
        )

        assertFalse(state.isAuthenticated)
        assertFalse(state.isAdminAuthenticated)
        assertEquals(0.0, state.walletBalance, 0.001)
        assertEquals(1, state.unreadNotificationCount)
        assertEquals(listOf("1"), state.filteredNotifications.map { it.id })
        assertTrue(state.markets.isEmpty())
    }

    @Test
    fun adminColorsAndTicketReplyMatchSpecification() {
        assertEquals(androidx.compose.ui.graphics.Color(0xFFF4F6F9), com.example.ui.screens.admin.AdminColors.BgPage)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF3B5BDB), com.example.ui.screens.admin.AdminColors.Primary)
        assertEquals(6, com.example.ui.screens.admin.AdminColors.PastelTints.size)
        assertEquals(15, com.example.ui.screens.admin.ROYAL_CLUB_ADMIN_NAV_ITEMS.size)
        val ticket = SupportTicket(
            id = "t-1",
            subject = "Status Inquiry",
            category = SupportCategory.ACCOUNT_ACCESS,
            priority = TicketPriority.NORMAL,
            message = "Need account help",
            status = com.example.domain.model.TicketStatus.OPEN,
            createdAt = "Just now"
        )
        assertEquals("", ticket.adminReply)
        assertEquals("Resolved by desk", ticket.copy(adminReply = "Resolved by desk").adminReply)
    }

    @Test
    fun liveResultSummaryDistinguishesDeclaredOpenDeclaredAndPending() {
        val declared = MarketScheduleItem(
            id = "m1",
            marketName = "ANMOL MORNING",
            openTime = "10:20 AM",
            closeTime = "12:00 PM",
            resultDisplay = "128 - 49 - 359",
            isOpen = false,
            declaredAt = "Dec 05 • 12:05 PM"
        ).liveResultSummary()
        assertEquals(com.example.domain.model.ResultDeclarationStatus.DECLARED, declared.status)
        assertEquals("128 - 49 - 359", declared.formattedDisplay)
        assertEquals("Dec 05 • 12:05 PM", declared.declaredTimestamp)

        val openDeclared = MarketScheduleItem(
            id = "m2",
            marketName = "TIME BAZAAR",
            openTime = "01:00 PM",
            closeTime = "03:00 PM",
            resultDisplay = "480 - 2* - ***",
            isOpen = true
        ).liveResultSummary()
        assertEquals(com.example.domain.model.ResultDeclarationStatus.OPEN_DECLARED, openDeclared.status)
        assertEquals("480 - 2* - ---", openDeclared.formattedDisplay)

        val pending = MarketScheduleItem(
            id = "m3",
            marketName = "MAIN BAZAR",
            openTime = "09:45 PM",
            closeTime = "12:05 AM",
            resultDisplay = "*** - ** - ***",
            isOpen = false
        ).liveResultSummary()
        assertEquals(com.example.domain.model.ResultDeclarationStatus.PENDING, pending.status)
        assertEquals("--- - -- - ---", pending.formattedDisplay)
        assertEquals("Awaiting declaration", pending.declaredTimestamp)

        val boardMarkets = listOf(
            MarketScheduleItem(
                id = "m1", marketName = "ANMOL MORNING", openTime = "10:20 AM", closeTime = "12:00 PM",
                resultDisplay = "128 - 49 - 359", isOpen = false
            ),
            MarketScheduleItem(
                id = "m2", marketName = "TIME BAZAAR", openTime = "01:00 PM", closeTime = "03:00 PM",
                resultDisplay = "480 - 2* - ***", isOpen = true
            ),
            MarketScheduleItem(
                id = "m3", marketName = "MAIN BAZAR", openTime = "09:45 PM", closeTime = "12:05 AM",
                resultDisplay = "*** - ** - ***", isOpen = false
            )
        )
        val declaredTodayCount = boardMarkets.count {
            it.matchesBoardFilter(com.example.domain.model.MarketBoardFilter.DECLARED_TODAY)
        }
        assertEquals(2, declaredTodayCount)
    }

    @Test
    fun buildWeeklyChartRowsHandlesAllMarketsAndExtremeHashesSafely() {
        val edgeMarkets = listOf(
            MarketScheduleItem(
                id = "",
                marketName = "BLANK ID MARKET",
                openTime = "10:00 AM",
                closeTime = "11:00 AM",
                resultDisplay = "--- - -- - ---",
                isOpen = true
            ),
            MarketScheduleItem(
                id = "polygenelubricants", // Known String with Int.MIN_VALUE hashCode
                marketName = "MIN INT HASH MARKET",
                openTime = "12:00 PM",
                closeTime = "01:00 PM",
                resultDisplay = "123 - 68 - 459",
                isOpen = false,
                chartRows = listOf("" to "", "Bad" to "xyz-??", "Dec 01" to "123 - 68 - 459")
            )
        )

        edgeMarkets.forEach { market ->
            val rows = buildWeeklyChartRows(market)
            // A market without admin chart rows must show no chart, never fabricated history.
            if (market.chartRows.isEmpty()) {
                assertTrue(rows.isEmpty())
            } else {
                assertTrue(rows.isNotEmpty())
            }
            assertTrue(rows.size <= 18)
            rows.forEach { week ->
                assertEquals(7, week.days.size)
                assertTrue(week.startDate.isNotBlank())
                assertTrue(week.endDate.isNotBlank())
                week.days.forEach { cell ->
                    assertTrue(cell.openPanna.isNotBlank())
                    assertTrue(cell.jodi.isNotBlank())
                    assertTrue(cell.closePanna.isNotBlank())
                }
            }
        }
    }

    @Test
    fun marketDataSanitizerDeduplicatesIdsAndRepairsBlankFields() {
        val raw = listOf(
            MarketScheduleItem(
                id = "  ",
                marketName = "  ",
                openTime = "",
                closeTime = "",
                resultDisplay = "",
                isOpen = true,
                chartRows = listOf("  " to "  ", "Today" to "128 - 14 - 356")
            ),
            MarketScheduleItem(
                id = "mkt-dup",
                marketName = "First Copy",
                openTime = "10:00 AM",
                closeTime = "11:00 AM",
                resultDisplay = "128 - 14 - 356",
                isOpen = true
            ),
            MarketScheduleItem(
                id = "mkt-dup",
                marketName = "Duplicate Copy",
                openTime = "10:00 AM",
                closeTime = "11:00 AM",
                resultDisplay = "999 - 88 - 777",
                isOpen = false
            )
        )

        val cleaned = MarketDataSanitizer.sanitizeList(raw)
        assertEquals(2, cleaned.size)
        assertEquals("mkt-fallback-0", cleaned[0].id)
        assertEquals("MARKET 1", cleaned[0].marketName)
        assertEquals("--:--", cleaned[0].openTime)
        assertEquals("--- - -- - ---", cleaned[0].resultDisplay)
        assertEquals(1, cleaned[0].chartRows.size)
        assertEquals("mkt-dup", cleaned[1].id)
        assertEquals("First Copy", cleaned[1].marketName)
    }

    @Test
    fun marketScheduleItemHandlesMalformedInputsWithoutThrowing() {
        val weird = MarketScheduleItem(
            id = "weird",
            marketName = "WEIRD",
            openTime = "",
            closeTime = "",
            resultDisplay = "---only---dashes---",
            isOpen = true,
            chartRows = listOf("Mon" to "---", "Tue" to "")
        )
        val summary = weird.liveResultSummary()
        val parsed = weird.parsedChartEntries()
        assertTrue(summary.formattedDisplay.isNotBlank())
        assertEquals(2, parsed.size)
    }
}
