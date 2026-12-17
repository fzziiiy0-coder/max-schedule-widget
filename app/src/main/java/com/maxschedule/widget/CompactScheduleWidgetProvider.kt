package com.maxschedule.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.RemoteViews

class CompactScheduleWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (widgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, widgetId)
        }
    }

    companion object {
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, CompactScheduleWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return

            manager.notifyAppWidgetViewDataChanged(ids, R.id.lv_compact_lessons)
            for (id in ids) {
                updateWidget(context, manager, id)
            }
        }

        private fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_schedule_compact)
            val schedule = ScheduleStore.getParsedSchedule(context)

            if (schedule == null) {
                views.setTextViewText(R.id.tv_compact_header, "MAX 2×2")
                views.setViewVisibility(R.id.tv_compact_empty, View.VISIBLE)
                views.setViewVisibility(R.id.lv_compact_lessons, View.GONE)
            } else {
                val shortHeader = schedule.header
                    .replace("Расписание ", "", ignoreCase = true)
                    .trim()
                    .ifEmpty { schedule.header }
                views.setTextViewText(R.id.tv_compact_header, shortHeader)
                views.setViewVisibility(R.id.tv_compact_empty, View.GONE)
                views.setViewVisibility(R.id.lv_compact_lessons, View.VISIBLE)

                val serviceIntent = Intent(context, ScheduleWidgetService::class.java).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                    putExtra(ScheduleWidgetService.EXTRA_COMPACT, true)
                    data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
                }
                @Suppress("DEPRECATION")
                views.setRemoteAdapter(R.id.lv_compact_lessons, serviceIntent)
                views.setEmptyView(R.id.lv_compact_lessons, R.id.tv_compact_empty)
            }

            val openAppIntent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId + 10000,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_compact_root, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
