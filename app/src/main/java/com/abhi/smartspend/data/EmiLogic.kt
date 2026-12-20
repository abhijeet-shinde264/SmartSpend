package com.abhi.smartspend.data

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

data class EmiDue(val emi: Emi, val due: LocalDate, val installmentNo: Int, val paid: Boolean)
data class Notice(val title: String, val body: String)

object EmiLogic {
    /** Due date in a month; day 29-31 falls back to the month's last day. */
    fun dueDateIn(m: YearMonth, dueDay: Int): LocalDate = m.atDay(dueDay.coerceIn(1, m.lengthOfMonth()))

    /** Which installment falls in month [m]; null if before the start, after the last one, or inactive. */
    fun installmentNo(e: Emi, m: YearMonth): Int? {
        if (!e.active) return null
        val n = ChronoUnit.MONTHS.between(YearMonth.parse(e.startMonth), m).toInt() + 1
        if (n < 1) return null
        val total = e.totalInstallments
        if (total != null && n > total) return null
        return n
    }

    /** Installments left including the one in month [m]; null for open-ended or not active in [m]. */
    fun installmentsLeft(e: Emi, m: YearMonth): Int? {
        val n = installmentNo(e, m) ?: return null
        return e.totalInstallments?.let { it - n + 1 }
    }

    fun dueIn(e: Emi, m: YearMonth, paid: Set<String>): EmiDue? =
        installmentNo(e, m)?.let { EmiDue(e, dueDateIn(m, e.dueDay), it, m.toString() in paid) }

    /** Next unpaid installment due today or later. */
    fun upcoming(e: Emi, today: LocalDate, paid: Set<String>, horizonMonths: Int = 14): EmiDue? {
        val start = YearMonth.from(today)
        for (i in 0..horizonMonths) {
            val d = dueIn(e, start.plusMonths(i.toLong()), paid) ?: continue
            if (!d.paid && !d.due.isBefore(today)) return d
        }
        return null
    }

    /** This month's installment if its date has passed and it isn't marked paid. */
    fun overdue(e: Emi, today: LocalDate, paid: Set<String>): EmiDue? =
        dueIn(e, YearMonth.from(today), paid)?.takeIf { !it.paid && it.due.isBefore(today) }

    /** Unpaid EMIs debited exactly on [date]. Reminders use date = today + 1, which also handles the 1st of a month. */
    fun dueOn(emis: List<Emi>, date: LocalDate, paid: Map<Long, Set<String>>): List<EmiDue> =
        emis.mapNotNull { e -> dueIn(e, YearMonth.from(date), paid[e.id].orEmpty()) }
            .filter { !it.paid && it.due == date }
            .sortedBy { it.emi.name.lowercase() }

    /** Total of this month's EMIs that are not marked paid (including overdue ones). */
    fun stillToPay(emis: List<Emi>, today: LocalDate, paid: Map<Long, Set<String>>): Long =
        emis.mapNotNull { dueIn(it, YearMonth.from(today), paid[it.id].orEmpty()) }
            .filter { !it.paid }.sumOf { it.emi.amountMinor }

    /** Text for the notification and the Home banner. [balance] is the app's tracked balance for the month. */
    fun reminder(due: List<EmiDue>, balance: Long?, stillToPay: Long, day: String = "tomorrow"): Notice? {
        if (due.isEmpty()) return null
        val total = due.sumOf { it.emi.amountMinor }
        val title = if (due.size == 1) "${due[0].emi.name} ${Money.format(due[0].emi.amountMinor)} is debited $day"
        else "${due.size} EMIs are debited $day"
        val short = if (balance != null && balance < stillToPay) stillToPay - balance else 0L
        val tail = if (short > 0)
            "Your tracked balance this month is ${Money.format(balance!!)}, ${Money.format(short)} short of the EMIs still due."
        else "Keep enough balance in your account."
        val body = if (due.size == 1) tail else {
            val list = due.joinToString(", ") { "${it.emi.name} ${Money.format(it.emi.amountMinor)}" }
            "$list. Total ${Money.format(total)}. $tail"
        }
        return Notice(title, body)
    }

    fun paidMonths(payments: List<EmiPayment>, liveTxnIds: Set<Long>): Map<Long, Set<String>> =
        payments.filter { it.txnId == null || it.txnId in liveTxnIds }
            .groupBy({ it.emiId }, { it.month })
            .mapValues { it.value.toSet() }

    /** What the daily check should notify about, or null. [balance] is the tracked balance for the month. */
    fun notificationFor(today: LocalDate, emis: List<Emi>, paid: Map<Long, Set<String>>, balance: Long): Notice? =
        reminder(dueOn(emis, today.plusDays(1), paid), balance, stillToPay(emis, today, paid))
}