package com.example.data.fcm

import android.app.PendingIntent
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.example.R
import java.util.Locale

/**
 * Builds the frosted Glacier card used for a declared market result push.
 *
 * The app targets API 30, so these views fill the whole notification:
 * app name and time, the market name, the result digits in a pill, and the
 * session line in the expanded state. Light and dark palettes come from
 * [applyPalette], so the card fits both notification shade modes.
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
        val result = safeResult(resultText)
        views.setTextViewText(R.id.notification_result, result)
        views.setTextViewText(R.id.notification_time, timeText.trim())
        views.setTextViewTextSize(
            R.id.notification_result,
            TypedValue.COMPLEX_UNIT_SP,
            resultSizeSp(result, expanded = false)
        )
        applyPalette(context, views)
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
        val result = safeResult(resultText)
        views.setTextViewText(R.id.notification_result, result)
        views.setTextViewText(R.id.notification_time, timeText.trim())
        views.setTextViewTextSize(
            R.id.notification_result,
            TypedValue.COMPLEX_UNIT_SP,
            resultSizeSp(result, expanded = true)
        )

        val safeSubtitle = subtitle.trim().uppercase(Locale.US)
        if (safeSubtitle.isBlank()) {
            views.setViewVisibility(R.id.notification_subtitle, View.GONE)
        } else {
            views.setViewVisibility(R.id.notification_subtitle, View.VISIBLE)
            views.setTextViewText(R.id.notification_subtitle, safeSubtitle)
        }

        applyPalette(context, views)
        if (contentIntent != null) {
            views.setOnClickPendingIntent(R.id.notification_result_root, contentIntent)
        }
        return views
    }

    /** True when the phone (not the app) is in dark mode. */
    private fun isNightMode(): Boolean {
        val mode = Resources.getSystem().configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return mode == Configuration.UI_MODE_NIGHT_YES
    }

    private fun applyPalette(context: Context, views: RemoteViews) {
        val night = isNightMode()
        views.setInt(
            R.id.notification_result_root,
            "setBackgroundResource",
            if (night) R.drawable.bg_glacier_dark else R.drawable.bg_glacier_light
        )
        views.setInt(
            R.id.notification_result_pill,
            "setBackgroundResource",
            if (night) R.drawable.bg_result_pill_dark else R.drawable.bg_result_pill_light
        )
        views.setTextColor(
            R.id.notification_app,
            ContextCompat.getColor(
                context,
                if (night) R.color.glacier_dark_app else R.color.glacier_light_app
            )
        )
        views.setTextColor(
            R.id.notification_market,
            ContextCompat.getColor(
                context,
                if (night) R.color.glacier_dark_market else R.color.glacier_light_market
            )
        )
        views.setTextColor(
            R.id.notification_result,
            ContextCompat.getColor(
                context,
                if (night) R.color.glacier_dark_result else R.color.glacier_light_result
            )
        )
        views.setTextColor(
            R.id.notification_time,
            ContextCompat.getColor(
                context,
                if (night) R.color.glacier_dark_time else R.color.glacier_light_time
            )
        )
        views.setTextColor(
            R.id.notification_subtitle,
            ContextCompat.getColor(
                context,
                if (night) R.color.glacier_dark_subtitle else R.color.glacier_light_subtitle
            )
        )
    }

    /** Long results get a smaller size, so the digits never get cut. */
    private fun resultSizeSp(result: String, expanded: Boolean): Float {
        val short = result.length <= 14
        return when {
            expanded && short -> 27f
            expanded -> 23f
            short -> 22f
            else -> 19f
        }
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
