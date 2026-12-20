package com.abhi.smartspend.data

import java.time.Duration
import java.time.LocalDateTime
import java.util.Locale

object ReminderTime {
    /** Time from [now] until the next occurrence of hour:minute (24h if it is exactly now). */
    fun delayUntilNext(now: LocalDateTime, hour: Int, minute: Int): Duration {
        var next = now.toLocalDate().atTime(hour, minute)
        if (!next.isAfter(now)) next = next.plusDays(1)
        return Duration.between(now, next)
    }

    fun format(hour: Int, minute: Int): String {
        val h12 = if (hour % 12 == 0) 12 else hour % 12
        return String.format(Locale.ROOT, "%d:%02d %s", h12, minute, if (hour < 12) "AM" else "PM")
    }
}