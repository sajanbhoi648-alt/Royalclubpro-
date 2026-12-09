package com.example.data.fcm

import android.app.PendingIntent
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import com.example.R
import java.util.Locale

/**
 * Builds the styled card used for a declared market result push notification.
 * The card shows the market name, the result number, the session and the time.
 */
object RoyalResultNotification {

    fun buildViews(
        context: Context,
        marketName: String,
        resultText: String,
        subtitle: String,
        timeText: String,
        contentIntent: PendingIntent?
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.notification_result_card)

        val safeMarket = marketName.trim().uppercase(Locale.US)
            .ifBlank { context.getString(R.string.app_name).uppercase(Locale.US) }
        views.setTextViewText(R.id.notification_market, safeMarket)
        views.setTextViewText(
            R.id.notification_result,
            resultText.trim().replace("-", "  •  ").replace(Regex("\\s+"), " ").ifBlank { "--" }
        )
        views.setTextViewText(R.id.notification_time, timeText.trim())

        val safeSubtitle = subtitle.trim().uppercase(Locale.US)
        if (safeSubtitle.isBlank()) {
            views.setViewVisibility(R.id.notification_subtitle, View.GONE)
        } else {
            views.setViewVisibility(R.id.notification_subtitle, View.VISIBLE)
            views.setTextViewText(R.id.notification_subtitle, safeSubtitle)
        }

        if (contentIntent != null) {
            views.setOnClickPendingIntent(R.id.notification_result_root, contentIntent)
        }

        return views
    }
}
