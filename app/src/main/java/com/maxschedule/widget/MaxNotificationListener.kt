package com.maxschedule.widget

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class MaxNotificationListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        val targetPkg = ScheduleStore.getTargetPackage(this)
        if (targetPkg.isNotEmpty() && sbn.packageName != targetPkg) {
            return
        }

        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val candidateTexts = extractTexts(extras)
        if (candidateTexts.isEmpty()) return

        val senderFilter = ScheduleStore.getSenderFilter(this)
        if (senderFilter.isNotEmpty()) {
            val matchesSender = title.contains(senderFilter, ignoreCase = true) ||
                candidateTexts.any { it.contains(senderFilter, ignoreCase = true) }
            if (!matchesSender) return
        }

        for (text in candidateTexts) {
            if (ScheduleParser.looksLikeSchedule(text)) {
                ScheduleStore.saveSchedule(this, text)
                ScheduleStore.saveLastDebug(this, "Поймано от [${sbn.packageName}] ($title)")
                ScheduleWidgetProvider.updateAllWidgets(this)
                return
            }
        }
    }

    private fun extractTexts(extras: android.os.Bundle): List<String> {
        val result = mutableListOf<String>()

        extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.let {
            if (it.isNotBlank()) result.add(it)
        }
        extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.let {
            if (it.isNotBlank()) result.add(it)
        }

        extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.let { lines ->
            val joined = lines.joinToString("\n") { it.toString() }
            if (joined.isNotBlank()) result.add(joined)
        }

        @Suppress("DEPRECATION")
        val msgBundles = extras.getParcelableArray(Notification.EXTRA_MESSAGES)
        if (msgBundles != null) {
            val messages = Notification.MessagingStyle.Message.getMessagesFromBundleArray(msgBundles)
            for (msg in messages.reversed()) {
                msg.text?.toString()?.let {
                    if (it.isNotBlank()) result.add(it)
                }
            }
        }

        return result.distinct()
    }
}
