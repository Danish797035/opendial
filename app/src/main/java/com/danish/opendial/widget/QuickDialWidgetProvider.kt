package com.danish.opendial.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import com.danish.opendial.MainActivity
import com.danish.opendial.R
import com.danish.opendial.data.PrefsStore

/**
 * Offline Quick-Dial Home-Screen Widget showing up to 4 pinned Favourites plus Keypad launch.
 * Uses safe ACTION_DIAL PendingIntents with FLAG_IMMUTABLE (never places silent calls).
 */
class QuickDialWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val validIds = manager.getAppWidgetIds(
            ComponentName(context, QuickDialWidgetProvider::class.java)
        ).toSet()
        val targetIds = appWidgetIds.filter { it in validIds }
        if (targetIds.isEmpty()) return

        val favs = try {
            PrefsStore(context).getFavourites().take(4)
        } catch (_: Exception) {
            emptyList()
        }
        val slotIds = listOf(
            R.id.widget_fav_1 to R.id.widget_fav_1_name,
            R.id.widget_fav_2 to R.id.widget_fav_2_name,
            R.id.widget_fav_3 to R.id.widget_fav_3_name,
            R.id.widget_fav_4 to R.id.widget_fav_4_name
        )

        targetIds.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_quick_dial)
            val openIntent = Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_DIAL
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPi = PendingIntent.getActivity(
                context, widgetId * 10, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_open_dialpad, openPi)

            slotIds.forEachIndexed { idx, (containerId, nameId) ->
                val fav = favs.getOrNull(idx)
                if (fav == null) {
                    views.setViewVisibility(containerId, View.GONE)
                } else {
                    views.setViewVisibility(containerId, View.VISIBLE)
                    views.setTextViewText(nameId, fav.name.substringBefore(' ').ifBlank { fav.name })
                    val dialIntent = Intent(context, MainActivity::class.java).apply {
                        action = Intent.ACTION_DIAL
                        data = Uri.fromParts("tel", fav.number, null)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                    val dialPi = PendingIntent.getActivity(
                        context, widgetId * 10 + idx + 1, dialIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(containerId, dialPi)
                }
            }
            views.setViewVisibility(R.id.widget_empty_hint, if (favs.isEmpty()) View.VISIBLE else View.GONE)
            manager.updateAppWidget(widgetId, views)
        }
    }

    companion object {
        /** Immediately pushes updated favourites to all placed Quick Dial widgets. */
        fun refreshAll(context: Context) {
            try {
                val app = context.applicationContext
                val manager = AppWidgetManager.getInstance(app)
                val ids = manager.getAppWidgetIds(
                    android.content.ComponentName(app, QuickDialWidgetProvider::class.java)
                )
                if (ids.isNotEmpty()) {
                    val update = Intent(app, QuickDialWidgetProvider::class.java).apply {
                        action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                    }
                    app.sendBroadcast(update)
                }
            } catch (_: Exception) {
            }
        }
    }
}
