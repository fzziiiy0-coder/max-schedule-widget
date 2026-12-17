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

class ScheduleWidgetProvider : AppWidgetProvider() {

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
        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, ScheduleWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                manager.notifyAppWidgetViewDataChanged(ids, R.id.lv_lessons)
                for (id in ids) {
                    updateWidget(context, manager, id)
                }
            }
            CompactScheduleWidgetProvider.updateAll(context)
        }

        private fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_schedule)
            val schedule = ScheduleStore.getParsedSchedule(context)

            if (schedule == null) {
                views.setTextViewText(R.id.tv_widget_header, "Расписание пока не поймано")
                views.setTextViewText(
                    R.id.tv_widget_updated,
                    "Открой приложение и дай доступ к уведомлениям"
                )
                views.setViewVisibility(R.id.tv_empty_state, View.VISIBLE)
                views.setViewVisibility(R.id.lv_lessons, View.GONE)
            } else {
                views.setTextViewText(R.id.tv_widget_header, schedule.header)
                views.setTextViewText(
                    R.id.tv_widget_updated,
                    "Обновлено: ${ScheduleStore.getUpdatedAt(context)}"
                )
                views.setViewVisibility(R.id.tv_empty_state, View.GONE)
                views.setViewVisibility(R.id.lv_lessons, View.VISIBLE)

                val serviceIntent = Intent(context, ScheduleWidgetService::class.java).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                    putExtra(ScheduleWidgetService.EXTRA_COMPACT, false)
                    data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
                }
                @Suppress("DEPRECATION")
                views.setRemoteAdapter(R.id.lv_lessons, serviceIntent)
                views.setEmptyView(R.id.lv_lessons, R.id.tv_empty_state)
            }

            val openAppIntent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
