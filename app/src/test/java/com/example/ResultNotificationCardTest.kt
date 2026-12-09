package com.example

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.example.data.fcm.RoyalResultNotification
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Checks the result notification card that the app builds for a result push:
 * market name, result, time, background colour and one icon only.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ResultNotificationCardTest {

  private fun applyCard(views: android.widget.RemoteViews): LinearLayout {
    val context = ApplicationProvider.getApplicationContext<Context>()
    context.setTheme(R.style.Theme_RoyalClubPro)
    val parent = LinearLayout(context)
    val view = views.apply(context, parent) as LinearLayout
    view.measure(
      View.MeasureSpec.makeMeasureSpec(320, View.MeasureSpec.EXACTLY),
      View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
    )
    view.layout(0, 0, view.measuredWidth, view.measuredHeight)
    return view
  }

  private fun countImages(view: ViewGroup): Int {
    var count = 0
    for (index in 0 until view.childCount) {
      val child = view.getChildAt(index)
      if (child is ImageView) count++
      if (child is ViewGroup) count += countImages(child)
    }
    return count
  }

  @Test
  fun `closed row shows market result and time with a background and one icon`() {
    val view = applyCard(
      RoyalResultNotification.buildCompactViews(
        context = ApplicationProvider.getApplicationContext(),
        marketName = "anmol morning",
        resultText = "469-9*-***",
        timeText = "01:09 AM",
        contentIntent = null
      )
    )

    assertEquals(
      "ROYAL CLUB PRO",
      view.findViewById<TextView>(R.id.notification_app).text.toString()
    )
    assertEquals(
      "ANMOL MORNING",
      view.findViewById<TextView>(R.id.notification_market).text.toString()
    )
    assertEquals(
      "469 - 9* - ***",
      view.findViewById<TextView>(R.id.notification_result).text.toString()
    )
    assertEquals(
      "01:09 AM",
      view.findViewById<TextView>(R.id.notification_time).text.toString()
    )

    // The Glacier surface and the result pill must be there.
    assertNotNull("card has no background", view.background)
    assertNotNull(
      "result pill has no background",
      view.findViewById<View>(R.id.notification_result_pill).background
    )

    // The app icon comes from the system header only, so the card has no image.
    assertEquals("card shows a second logo", 0, countImages(view))

    listOf(
      view.findViewById<TextView>(R.id.notification_market),
      view.findViewById<TextView>(R.id.notification_result),
      view.findViewById<TextView>(R.id.notification_time)
    ).forEach { textView ->
      assertTrue("card text is empty", textView.text.isNotEmpty())
      assertEquals("card text is cut", 0, textView.layout.getEllipsisCount(0))
    }
  }

  @Test
  fun `expanded card shows market result time and session`() {
    val view = applyCard(
      RoyalResultNotification.buildExpandedViews(
        context = ApplicationProvider.getApplicationContext(),
        marketName = "anmol morning",
        resultText = "469-9*-***",
        subtitle = "OPEN SESSION • RESULT DECLARED",
        timeText = "01:09 AM",
        contentIntent = null
      )
    )

    assertEquals(
      "ROYAL CLUB PRO",
      view.findViewById<TextView>(R.id.notification_app).text.toString()
    )
    assertEquals(
      "ANMOL MORNING",
      view.findViewById<TextView>(R.id.notification_market).text.toString()
    )
    assertEquals(
      "469 - 9* - ***",
      view.findViewById<TextView>(R.id.notification_result).text.toString()
    )
    assertEquals(
      "01:09 AM",
      view.findViewById<TextView>(R.id.notification_time).text.toString()
    )

    val subtitle = view.findViewById<TextView>(R.id.notification_subtitle)
    assertEquals(View.VISIBLE, subtitle.visibility)
    assertEquals("OPEN SESSION • RESULT DECLARED", subtitle.text.toString())

    assertNotNull("card has no background", view.background)
    assertNotNull(
      "result pill has no background",
      view.findViewById<View>(R.id.notification_result_pill).background
    )
    assertEquals("card shows a second logo", 0, countImages(view))
    assertEquals(0, view.findViewById<TextView>(R.id.notification_result).layout.getEllipsisCount(0))
  }
}
