package com.maxschedule.widget

import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService

class ScheduleWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        val isCompact = intent.getBooleanExtra(EXTRA_COMPACT, false)
        return ScheduleRemoteViewsFactory(applicationContext, isCompact)
    }

    companion object {
        const val EXTRA_COMPACT = "extra_compact"
    }
}

private class ScheduleRemoteViewsFactory(
    private val context: Context,
    private val isCompact: Boolean
) : RemoteViewsService.RemoteViewsFactory {

    private var items: List<LessonItem> = emptyList()

    override fun onCreate() {
        loadData()
    }

    override fun onDataSetChanged() {
        loadData()
    }

    private fun loadData() {
        items = ScheduleStore.getParsedSchedule(context)?.lessons ?: emptyList()
    }

    override fun onDestroy() {
        items = emptyList()
    }

    override fun getCount(): Int = items.size

    override fun getViewAt(position: Int): RemoteViews {
        val layoutId = if (isCompact) {
            R.layout.widget_schedule_item_compact
        } else {
            R.layout.widget_schedule_item
        }
        val views = RemoteViews(context.packageName, layoutId)
        if (position !in items.indices) return views

        val item = items[position]
        if (isCompact) {
            views.setTextViewText(R.id.tv_compact_number, "${item.number}.")
            views.setTextViewText(R.id.tv_compact_subject, item.subject)
            views.setViewVisibility(
                R.id.tv_compact_online,
                if (item.isOnline) View.VISIBLE else View.GONE
            )
        } else {
            views.setTextViewText(R.id.tv_lesson_number, "${item.number}.")
            views.setTextViewText(R.id.tv_lesson_subject, item.subject)
            views.setViewVisibility(
                R.id.tv_online_badge,
                if (item.isOnline) View.VISIBLE else View.GONE
            )
        }
        return views
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long = position.toLong()

    override fun hasStableIds(): Boolean = true
}
