package com.abhi.smartspend.data

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

data class EmiSummary(val emi: Emi, val thisMonth: EmiDue?, val next: EmiDue?, val overdue: EmiDue?) {
    val paidThisMonth: Boolean get() = thisMonth?.paid == true
    val canMarkPaid: Boolean get() = emi.active && thisMonth != null && !thisMonth.paid
}

object EmiPlan {
    private val d = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)

    fun summarize(e: Emi, today: LocalDate, paid: Set<String>) = EmiSummary(
        e, EmiLogic.dueIn(e, YearMonth.from(today), paid), EmiLogic.upcoming(e, today, paid), EmiLogic.overdue(e, today, paid)
    )

    /** The installment the row is about: overdue first, then this month's if paid, else the next one. */
    private fun current(s: EmiSummary): EmiDue? =
        s.overdue ?: (if (s.paidThisMonth) s.thisMonth else s.next ?: s.thisMonth)

    fun status(s: EmiSummary, today: LocalDate): String {
        if (!s.emi.active) return "Paused"
        s.overdue?.let { return "Overdue since ${it.due.format(d)}" }
        val next = s.next
        if (s.paidThisMonth) {
            val month = today.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
            return if (next != null) "Paid for $month. Next ${next.due.format(d)}" else "Paid. That was the last installment"
        }
        if (next == null) return "Finished"
        return when (ChronoUnit.DAYS.between(today, next.due)) {
            0L -> "Due today"
            1L -> "Due tomorrow"
            else -> "Due ${next.due.format(d)}"
        }
    }

    fun progress(s: EmiSummary): String {
        val c = current(s) ?: return ""
        val t = s.emi.totalInstallments
        return if (t != null) "Installment ${c.installmentNo} of $t" else "Installment ${c.installmentNo}"
    }

    /** Installments still to be paid, or null for open-ended EMIs. */
    fun remaining(s: EmiSummary): Int? {
        val t = s.emi.totalInstallments ?: return null
        val c = current(s) ?: return null
        return if (c.paid) t - c.installmentNo else t - c.installmentNo + 1
    }

    fun monthlyTotal(list: List<EmiSummary>): Long =
        list.filter { current(it) != null }.sumOf { it.emi.amountMinor }
}

enum class BannerKind { OVERDUE, TODAY, TOMORROW }
data class Banner(val kind: BannerKind, val notice: Notice)

object EmiBanner {
    private val d = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)

    /** The one banner Home should show: overdue first, then due today, then due tomorrow. */
    fun pick(emis: List<Emi>, today: LocalDate, paid: Map<Long, Set<String>>, balance: Long?): Banner? {
        val overdue = emis.mapNotNull { EmiLogic.overdue(it, today, paid[it.id].orEmpty()) }.sortedBy { it.due }
        if (overdue.isNotEmpty()) {
            val o = overdue.first()
            val title = if (overdue.size == 1) "${o.emi.name} ${Money.format(o.emi.amountMinor)} was due ${o.due.format(d)}"
            else "${overdue.size} EMIs are overdue"
            return Banner(BannerKind.OVERDUE, Notice(title, "Mark it as paid once it has been debited."))
        }
        val still = EmiLogic.stillToPay(emis, today, paid)
        EmiLogic.reminder(EmiLogic.dueOn(emis, today, paid), balance, still, "today")?.let { return Banner(BannerKind.TODAY, it) }
        EmiLogic.reminder(EmiLogic.dueOn(emis, today.plusDays(1), paid), balance, still)?.let { return Banner(BannerKind.TOMORROW, it) }
        return null
    }
}

enum class EmiField { NAME, AMOUNT, DUE_DAY, TOTAL, NEXT_NO }
data class EmiFormResult(val errors: Map<EmiField, String>, val emi: Emi?)

object EmiForm {
    /** Which installment the next debit will be. Stable whether or not this month is already paid. */
    fun nextInstallmentNo(e: Emi, today: LocalDate): Int {
        val m = YearMonth.from(today)
        val nextMonth = if (!EmiLogic.dueDateIn(m, e.dueDay).isBefore(today)) m else m.plusMonths(1)
        return EmiLogic.installmentNo(e, nextMonth) ?: (e.totalInstallments ?: 1)
    }

    fun validate(
        id: Long, name: String, amountText: String, dueDayText: String, totalText: String, nextNoText: String,
        categoryId: Long?, active: Boolean, today: LocalDate
    ): EmiFormResult {
        val errors = linkedMapOf<EmiField, String>()
        val n = name.trim()
        if (n.isEmpty()) errors[EmiField.NAME] = "Enter a name."
        else if (n.length > 30) errors[EmiField.NAME] = "Keep it under 31 characters."
        val amount = Money.parse(amountText)
        if (amount == null) errors[EmiField.AMOUNT] = "Enter an amount above ₹0, up to 2 decimals."
        val day = dueDayText.trim().toIntOrNull()
        if (day == null || day !in 1..31) errors[EmiField.DUE_DAY] = "Enter a day from 1 to 31."
        val total = if (totalText.isBlank()) null else totalText.trim().toIntOrNull()
        if (totalText.isNotBlank() && (total == null || total !in 1..600))
            errors[EmiField.TOTAL] = "Enter 1 to 600, or leave empty if it never ends."
        val validTotal = total?.takeIf { it in 1..600 }
        val no = if (nextNoText.isBlank()) 1 else nextNoText.trim().toIntOrNull()
        if (no == null || no < 1) errors[EmiField.NEXT_NO] = "Enter 1 or more."
        else if (validTotal != null && no > validTotal) errors[EmiField.NEXT_NO] = "Can't be more than the total ($validTotal)."
        if (errors.isNotEmpty() || amount == null || day == null || no == null) return EmiFormResult(errors, null)

        val m = YearMonth.from(today)
        val nextMonth = if (!EmiLogic.dueDateIn(m, day).isBefore(today)) m else m.plusMonths(1)
        return EmiFormResult(
            emptyMap(),
            Emi(id = id, name = n, amountMinor = amount, dueDay = day,
                startMonth = nextMonth.minusMonths((no - 1).toLong()).toString(),
                totalInstallments = total, categoryId = categoryId, active = active)
        )
    }
}