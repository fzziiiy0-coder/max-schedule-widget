package com.maxschedule.widget

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ScheduleStore {
    private const val PREFS_NAME = "max_schedule_prefs"
    private const val KEY_RAW_TEXT = "raw_text"
    private const val KEY_UPDATED_AT = "updated_at"
    private const val KEY_TARGET_PACKAGE = "target_package"
    private const val KEY_SENDER_FILTER = "sender_filter"
    private const val KEY_LAST_DEBUG = "last_debug"

    const val DEFAULT_MAX_PACKAGE = "ru.oneme.app"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveSchedule(context: Context, rawText: String) {
        val timeStr = SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()).format(Date())
        prefs(context).edit()
            .putString(KEY_RAW_TEXT, rawText.trim())
            .putString(KEY_UPDATED_AT, timeStr)
            .apply()
    }

    fun getRawText(context: Context): String? =
        prefs(context).getString(KEY_RAW_TEXT, null)

    fun getParsedSchedule(context: Context): ParsedSchedule? {
        val raw = getRawText(context) ?: return null
        return ScheduleParser.parse(raw)
    }

    fun getUpdatedAt(context: Context): String =
        prefs(context).getString(KEY_UPDATED_AT, null) ?: "ещё не обновлялось"

    fun setTargetPackage(context: Context, pkg: String) {
        prefs(context).edit().putString(KEY_TARGET_PACKAGE, pkg.trim()).apply()
    }

    fun getTargetPackage(context: Context): String =
        prefs(context).getString(KEY_TARGET_PACKAGE, DEFAULT_MAX_PACKAGE) ?: DEFAULT_MAX_PACKAGE

    fun setSenderFilter(context: Context, filter: String) {
        prefs(context).edit().putString(KEY_SENDER_FILTER, filter.trim()).apply()
    }

    fun getSenderFilter(context: Context): String =
        prefs(context).getString(KEY_SENDER_FILTER, "") ?: ""

    fun saveLastDebug(context: Context, info: String) {
        prefs(context).edit().putString(KEY_LAST_DEBUG, info).apply()
    }

    fun getLastDebug(context: Context): String =
        prefs(context).getString(KEY_LAST_DEBUG, "Пока ничего не поймано") ?: "Пока ничего не поймано"
}
