package com.abhi.smartspend.data


import java.time.LocalDate

enum class Period(val label: String) {
    ALL("All time"), WEEK("Last 7 days"), THIRTY("Last 30 days"), MONTH("This month")
}

/** 250.5 rupees -> "250.50", 1200 rupees -> "1200" (no grouping, used for search and editing). */
fun plainAmount(minor: Long): String =
    if (minor % 100 == 0L) (minor / 100).toString() else "%d.%02d".format(minor / 100, minor % 100)

data class TxnFilter(
    val query: String = "",
    val type: TxType? = null,
    val period: Period = Period.ALL,
    val categoryIds: Set<Long> = emptySet(),
    val minMinor: Long? = null,
    val maxMinor: Long? = null
) {
    /** Number of filters set in the panel (the search text is counted separately). */
    val activeCount: Int
        get() = listOf(
            type != null, period != Period.ALL, categoryIds.isNotEmpty(),
            minMinor != null || maxMinor != null
        ).count { it }

    val isActive: Boolean get() = activeCount > 0 || query.isNotBlank()

    fun apply(txns: List<Txn>, catById: Map<Long, Category>, today: LocalDate): List<Txn> {
        val q = query.trim().lowercase()
        val qDigits = q.replace(",", "")
        val todayEpoch = today.toEpochDay()
        val monthStart = today.withDayOfMonth(1).toEpochDay()
        return txns.filter { t ->
            (type == null || t.type == type) &&
                    when (period) {
                        Period.ALL -> true
                        Period.WEEK -> t.date >= todayEpoch - 6
                        Period.THIRTY -> t.date >= todayEpoch - 29
                        Period.MONTH -> t.date >= monthStart
                    } &&
                    (categoryIds.isEmpty() || t.categoryId?.let { it in categoryIds } == true) &&
                    (minMinor == null || t.amountMinor >= minMinor) &&
                    (maxMinor == null || t.amountMinor <= maxMinor) &&
                    (q.isEmpty() || matches(t, q, qDigits, catById))
        }
    }

    private fun matches(t: Txn, q: String, qDigits: String, catById: Map<Long, Category>): Boolean {
        val catName = t.categoryId?.let { catById[it]?.name }.orEmpty().lowercase()
        val source = when (t.incomeSource) {
            IncomeSource.SALARY -> "salary"
            IncomeSource.SIDE -> "side income"
            null -> ""
        }
        return t.note.lowercase().contains(q) || catName.contains(q) ||
                source.contains(q) || plainAmount(t.amountMinor).contains(qDigits)
    }
}