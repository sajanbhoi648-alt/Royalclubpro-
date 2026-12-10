package com.example.data.fcm

import android.app.PendingIntent
import android.content.Context
import android.util.TypedValue
import android.widget.RemoteViews
import com.example.R

/**
 * Builds the result card: two lines only, the market name and the result.
 * No clock, no timer, no second layer.
 */
object RoyalResultNotification {

    fun buildViews(
        context: Context,
        marketName: String,
        resultText: String,
        contentIntent: PendingIntent
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.notification_result_card)

        views.setTextViewText(R.id.notif_market, marketName.uppercase())
        views.setTextViewText(R.id.notif_result, resultText)

        // Long results get a smaller size, so they stay on one line.
        val sizeSp = if (resultText.length <= 14) 26f else 19f
        views.setTextViewTextSize(R.id.notif_result, TypedValue.COMPLEX_UNIT_SP, sizeSp)

        views.setOnClickPendingIntent(R.id.notif_card_root, contentIntent)
        return views
    }
}
