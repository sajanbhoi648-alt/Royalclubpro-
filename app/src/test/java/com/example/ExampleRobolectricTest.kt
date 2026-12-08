package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.SessionPreferencesStore
import com.example.domain.model.MarketScheduleItem
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("ROYAL CLUB PRO", appName)
  }

  @Test
  fun `dashboard cache deduplicates and sanitizes market rows across reopen`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val store = SessionPreferencesStore(context)
    val dirtyMarkets = listOf(
      MarketScheduleItem(
        id = "mkt-1",
        marketName = "SRIDEVI",
        openTime = "11:35 AM",
        closeTime = "12:35 PM",
        resultDisplay = "128 - 14 - 356",
        isOpen = true
      ),
      MarketScheduleItem(
        id = "mkt-1",
        marketName = "DUPLICATE SRIDEVI",
        openTime = "11:35 AM",
        closeTime = "12:35 PM",
        resultDisplay = "128 - 14 - 356",
        isOpen = true
      ),
      MarketScheduleItem(
        id = "",
        marketName = "",
        openTime = "",
        closeTime = "",
        resultDisplay = "",
        isOpen = false
      )
    )

    store.saveDashboardCache(
      userId = "test-user-1",
      markets = dirtyMarkets,
      announcements = emptyList(),
      notifications = emptyList(),
      walletBalance = 250.0
    )

    val restored = store.readDashboardCache("test-user-1")
    assertEquals(2, restored.markets.size)
    assertEquals(listOf("mkt-1", "mkt-fallback-2"), restored.markets.map { it.id })
    assertEquals("MARKET 3", restored.markets[1].marketName)
  }
}
