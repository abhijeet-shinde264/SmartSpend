package com.abhi.smartspend.data

import java.time.LocalDate
import kotlin.math.ceil

object Plan {
    enum class Status { DONE, ACTIVE, OVERDUE }

    data class GoalPace(val remaining: Long, val monthsLeft: Int?, val perMonth: Long?, val status: Status)

    fun progress(g: SavingsGoal): Float =
        if (g.targetMinor <= 0) 0f else (g.savedMinor.toFloat() / g.targetMinor).coerceIn(0f, 1f)

    /** How much to set aside each month to hit the goal by its deadline (rounded up to whole rupees). */
    fun goalPace(g: SavingsGoal, today: LocalDate): GoalPace {
        val remaining = (g.targetMinor - g.savedMinor).coerceAtLeast(0L)
        if (remaining == 0L) return GoalPace(0L, null, null, Status.DONE)
        val days = g.deadline - today.toEpochDay()
        if (days <= 0) return GoalPace(remaining, null, null, Status.OVERDUE)
        val months = ceil(days / 30.4375).toInt().coerceAtLeast(1)
        val perMonthPaise = (remaining + months - 1) / months
        val perMonth = (perMonthPaise + 99) / 100 * 100
        return GoalPace(remaining, months, perMonth, Status.ACTIVE)
    }

    fun categoryNameError(name: String, existing: List<Category>): String? {
        val n = name.trim()
        return when {
            n.isEmpty() -> "Enter a name."
            n.length > 24 -> "Keep it under 25 characters."
            existing.any { it.name.equals(n, ignoreCase = true) } -> "That category already exists."
            else -> null
        }
    }

    /** Blank or 0 counts as 0 paise. Invalid input returns null. */
    fun parseAmountOrZero(s: String): Long? =
        if (s.isBlank() || s.replace(",", "").toBigDecimalOrNull()?.signum() == 0) 0L else Money.parse(s)
}