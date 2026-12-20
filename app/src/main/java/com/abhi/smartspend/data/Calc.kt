package com.abhi.smartspend.data

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

object Calc {
    data class Summary(val income: Long, val expenses: Long) {
        val balance: Long get() = income - expenses
    }

    fun inMonth(t: Txn, m: YearMonth): Boolean =
        YearMonth.from(LocalDate.ofEpochDay(t.date)) == m

    fun summary(txns: List<Txn>, m: YearMonth): Summary {
        var income = 0L
        var expenses = 0L
        for (t in txns) if (inMonth(t, m)) {
            if (t.type == TxType.INCOME) income += t.amountMinor else expenses += t.amountMinor
        }
        return Summary(income, expenses)
    }

    private fun whole(minor: Long) = minor / 100 * 100 // drop paise for friendlier sentences

    /** One plain-language sentence about how the month is going against the budget. */
    fun headline(spent: Long, limit: Long, today: LocalDate): String {
        if (limit <= 0) return "Set a monthly budget to see how you're pacing."
        if (spent > limit) return "You're ${Money.format(whole(spent - limit))} over this month's budget."
        val daysInMonth = today.lengthOfMonth()
        val day = today.dayOfMonth
        val projected = spent * daysInMonth / day
        if (projected > limit)
            return "At this pace you'll finish ${Money.format(whole(projected - limit))} over budget."
        val perDay = (limit - spent) / (daysInMonth - day + 1)
        return "On track. You can spend about ${Money.format(whole(perDay))} a day for the rest of the month."
    }

    fun dateLabel(epochDay: Long, today: LocalDate): String = when (today.toEpochDay() - epochDay) {
        0L -> "Today"
        1L -> "Yesterday"
        else -> LocalDate.ofEpochDay(epochDay).format(DateTimeFormatter.ofPattern("d MMM"))
    }

    fun monthTitle(today: LocalDate): String = today.format(DateTimeFormatter.ofPattern("MMMM yyyy"))
}