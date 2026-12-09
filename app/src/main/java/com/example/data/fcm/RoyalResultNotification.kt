package com.example.data.fcm

import android.app.PendingIntent
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import com.example.R
import java.util.Locale

/**
 * Builds the styled card used for a declared market result push notification.
 * The compact view is the closed row. The expanded view shows the session too.
 * The app icon comes from the system header, so the card holds no logo.
 */
object RoyalResultNotification {

    fun buildCompactViews(
        context: Context,
        marketName: String,
        resultText: String,
        timeText: String,
        contentIntent: PendingIntent?
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.notification_result_compact)
        views.setTextViewText(R.id.notification_app, appName(context))
        views.setTextViewText(R.id.notification_market, safeMarket(marketName))
        views.setTextViewText(R.id.notification_result, safeResult(resultText))
        views.setTextViewText(R.id.notification_time, timeText.trim())
        if (contentIntent != null) {
            views.setOnClickPendingIntent(R.id.notification_result_root, contentIntent)
        }
        return views
    }

    fun buildExpandedViews(
        context: Context,
        marketName: String,
        resultText: String,
        subtitle: String,
        timeText: String,
        contentIntent: PendingIntent?
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.notification_result_card)
        views.setTextViewText(R.id.notification_app, appName(context))
        views.setTextViewText(R.id.notification_market, safeMarket(marketName))
        views.setTextViewText(R.id.notification_result, safeResult(resultText))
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

    private fun appName(context: Context): String =
        context.getString(R.string.app_name).trim().uppercase(Locale.US)

    private fun safeMarket(marketName: String): String =
        marketName.trim().uppercase(Locale.US).ifBlank { "ROYAL CLUB PRO" }

    private fun safeResult(resultText: String): String =
        resultText.trim()
            .replace("-", " - ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .ifBlank { "--" }
}
