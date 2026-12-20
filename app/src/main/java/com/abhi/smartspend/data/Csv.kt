package com.abhi.smartspend.data

import java.time.LocalDate
import java.util.Locale

object Csv {
    /** Quotes a field when needed and neutralises spreadsheet formulas ("=...", "+...", "@..."). */
    fun field(raw: String): String {
        val s = if (raw.isNotEmpty() && raw[0] in "=+-@\t\r") "'$raw" else raw
        return if (s.any { it == ',' || it == '"' || it == '\n' || it == '\r' })
            "\"" + s.replace("\"", "\"\"") + "\"" else s
    }

    private fun amount(minor: Long) = String.format(Locale.ROOT, "%d.%02d", minor / 100, minor % 100)

    /** UTF-8 with BOM so Excel shows ₹ and emoji correctly. Oldest transaction first. */
    fun build(txns: List<Txn>, catById: Map<Long, Category>): String {
        val sb = StringBuilder("\uFEFF")
        sb.append("Date,Type,Category,Source,Amount (INR),Note\r\n")
        txns.sortedWith(compareBy<Txn>({ it.date }, { it.id })).forEach { t ->
            val cat = t.categoryId?.let { catById[it]?.name }.orEmpty()
            val source = when (t.incomeSource) {
                IncomeSource.SALARY -> "Salary"
                IncomeSource.SIDE -> "Side income"
                null -> ""
            }
            sb.append(LocalDate.ofEpochDay(t.date).toString()).append(',')
                .append(if (t.type == TxType.INCOME) "Income" else "Expense").append(',')
                .append(field(cat)).append(',')
                .append(field(source)).append(',')
                .append(amount(t.amountMinor)).append(',')
                .append(field(t.note)).append("\r\n")
        }
        return sb.toString()
    }
}