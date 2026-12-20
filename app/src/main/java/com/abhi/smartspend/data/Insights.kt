package com.abhi.smartspend.data

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

data class Bar(val label: String, val detail: String, val valueMinor: Long)
data class CatTotal(val category: Category?, val totalMinor: Long)

data class MonthInsights(
    val spent: Long,
    val income: Long,
    val dailyAvg: Long,
    val projected: Long?,          // null when nothing spent or the month is over
    val savingsRatePct: Int?,      // null when there is no income this month
    val changePct: Int?,           // spending to date vs same days last month; null if no basis
    val lastMonthToDate: Long,
    val top: CatTotal?,
    val topSharePct: Int?
)

object Insights {
    private val dow = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)
    private val dowFull = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)
    private val mon = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH)
    private val monFull = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

    private fun expenses(txns: List<Txn>) = txns.filter { it.type == TxType.EXPENSE }

    /** Spending per day for the last 7 days, oldest first, today last. */
    fun weekBars(txns: List<Txn>, today: LocalDate): List<Bar> {
        val byDay = expenses(txns).groupBy { it.date }.mapValues { e -> e.value.sumOf { it.amountMinor } }
        return (6 downTo 0).map { off ->
            val d = today.minusDays(off.toLong())
            Bar(d.format(dow), d.format(dowFull), byDay[d.toEpochDay()] ?: 0L)
        }
    }

    /** Spending per calendar month for the last 6 months, current (partial) month last. */
    fun monthBars(txns: List<Txn>, today: LocalDate): List<Bar> {
        val byMonth = expenses(txns)
            .groupBy { YearMonth.from(LocalDate.ofEpochDay(it.date)) }
            .mapValues { e -> e.value.sumOf { it.amountMinor } }
        val cur = YearMonth.from(today)
        return (5 downTo 0).map { off ->
            val m = cur.minusMonths(off.toLong())
            Bar(m.format(mon), m.format(monFull), byMonth[m] ?: 0L)
        }
    }

    /** Expense totals per category for one month, biggest first. */
    fun categoryTotals(txns: List<Txn>, catById: Map<Long, Category>, m: YearMonth): List<CatTotal> =
        expenses(txns).filter { Calc.inMonth(it, m) }
            .groupBy { it.categoryId }
            .map { e -> CatTotal(e.key?.let { catById[it] }, e.value.sumOf { it.amountMinor }) }
            .sortedByDescending { it.totalMinor }

    fun monthInsights(txns: List<Txn>, catById: Map<Long, Category>, today: LocalDate): MonthInsights {
        val m = YearMonth.from(today)
        val s = Calc.summary(txns, m)
        val day = today.dayOfMonth
        val dim = today.lengthOfMonth()

        val prev = m.minusMonths(1)
        val prevToDate = expenses(txns).filter {
            val d = LocalDate.ofEpochDay(it.date)
            YearMonth.from(d) == prev && d.dayOfMonth <= day
        }.sumOf { it.amountMinor }

        val cats = categoryTotals(txns, catById, m)
        val top = cats.firstOrNull()

        return MonthInsights(
            spent = s.expenses,
            income = s.income,
            dailyAvg = s.expenses / day / 100 * 100,
//            dailyAvg = s.expenses / day,
//            projected = if (s.expenses > 0 && day < dim) s.expenses * dim / day else null,
            projected = if (s.expenses > 0 && day < dim) s.expenses * dim / day / 100 * 100 else null,
            savingsRatePct = if (s.income > 0) ((s.income - s.expenses) * 100.0 / s.income).roundToInt() else null,
            changePct = if (prevToDate > 0) ((s.expenses - prevToDate) * 100.0 / prevToDate).roundToInt() else null,
            lastMonthToDate = prevToDate,
            top = top,
            topSharePct = if (top != null && s.expenses > 0) (top.totalMinor * 100.0 / s.expenses).roundToInt() else null
        )
    }

    fun headline(mi: MonthInsights): String {
        val top = mi.top
        if (mi.spent == 0L || top == null) return "No spending logged this month yet."
        val name = top.category?.name ?: "Uncategorised"
        return "$name is your biggest spend this month, ${mi.topSharePct}% of everything."
    }
}