package com.maxschedule.widget

data class LessonItem(
    val number: String,
    val subject: String,
    val isOnline: Boolean
)

data class ParsedSchedule(
    val header: String,
    val lessons: List<LessonItem>,
    val rawText: String
)

object ScheduleParser {
    private val LESSON_REGEX = Regex("""^\s*(\d{1,2})\s*[.)]\s*(.+)$""")
    private val ONLINE_REGEX = Regex("""(?i)(?:\uD83D\uDDA5\uFE0F?|\uD83D\uDCBB)?\s*\bонлайн\b""")
    private val HEADER_EMOJI_PREFIX = Regex("""^[\p{So}\p{Cn}\s\uFE0F\u200D📅📆🗓️]+""")

    fun looksLikeSchedule(text: String): Boolean {
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.size < 2) return false
        val hasScheduleWord = lines.first().contains("расписание", ignoreCase = true) ||
            lines.any { it.contains("расписание", ignoreCase = true) }
        val lessonCount = lines.count { LESSON_REGEX.matches(it) }
        return (hasScheduleWord && lessonCount >= 1) || lessonCount >= 3
    }

    fun parse(rawText: String): ParsedSchedule {
        val lines = rawText.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        if (lines.isEmpty()) {
            return ParsedSchedule(
                header = "Нет расписания",
                lessons = emptyList(),
                rawText = rawText
            )
        }

        val firstLessonIdx = lines.indexOfFirst { LESSON_REGEX.matches(it) }
        val rawHeader = when {
            firstLessonIdx > 0 -> lines.subList(0, firstLessonIdx).joinToString(" ")
            firstLessonIdx == -1 -> lines.first()
            else -> "Расписание"
        }

        val cleanHeader = rawHeader
            .replace(HEADER_EMOJI_PREFIX, "")
            .trim()
            .trimEnd(':')
            .ifEmpty { "Расписание" }

        val lessons = mutableListOf<LessonItem>()
        for (line in lines) {
            val match = LESSON_REGEX.matchEntire(line) ?: continue
            val num = match.groupValues[1]
            var subject = match.groupValues[2].trim()
            val isOnline = ONLINE_REGEX.containsMatchIn(subject) || subject.contains("🖥")
            if (isOnline) {
                subject = subject
                    .replace(ONLINE_REGEX, "")
                    .replace("🖥️", "")
                    .replace("🖥", "")
                    .replace(Regex("""\s{2,}"""), " ")
                    .trim()
                    .trimEnd('-', '—', ',', ' ')
            }
            lessons.add(
                LessonItem(
                    number = num,
                    subject = subject.ifEmpty { "Урок $num" },
                    isOnline = isOnline
                )
            )
        }

        if (lessons.isEmpty()) {
            val fallbackLines = if (lines.size > 1) lines.drop(1) else lines
            fallbackLines.forEachIndexed { idx, line ->
                lessons.add(LessonItem(number = "${idx + 1}", subject = line, isOnline = false))
            }
        }

        return ParsedSchedule(
            header = cleanHeader,
            lessons = lessons,
            rawText = rawText.trim()
        )
    }
}
