package com.abhi.smartspend.data

import java.time.LocalDate
import java.time.YearMonth
import kotlin.random.Random


object SeedData {

    val categories = DefaultCategories.all

    private data class Pool(
        val cat: String,
        val rupees: IntRange,
        val chance: Double,
        val note: String
    )

    private val pool = listOf(
        Pool("Food & Dining", 150..700, 0.60, "Lunch"),
        Pool("Groceries", 300..1800, 0.20, "Groceries"),
        Pool("Transport", 40..450, 0.50, "Auto / Metro"),
        Pool("Shopping", 500..3500, 0.08, "Shopping"),
        Pool("Entertainment", 200..900, 0.10, "Movie / OTT"),
        Pool("Health", 150..1200, 0.05, "Pharmacy"),
        Pool("Rent & Bills", 300..1500, 0.05, "Recharge / Bill"),
        Pool("Travel", 1500..6000, 0.01, "Trip"),
        Pool("Education", 500..2500, 0.02, "Course"),
        Pool("Other", 100..800, 0.04, "Misc")
    )

    private fun rs(value: Int): Long = value * 100L


    fun transactions(
        catIds: Map<String, Long>,
        today: LocalDate
    ): List<Txn> {

        val random = Random(42)
        val result = mutableListOf<Txn>()

        for (monthOffset in 0..3) {

            val first = today
                .minusMonths(monthOffset.toLong())
                .withDayOfMonth(1)

            if (!first.isAfter(today)) {
                result += Txn(
                    type = TxType.INCOME,
                    amountMinor = rs(85000),
                    incomeSource = IncomeSource.SALARY,
                    note = "Salary",
                    date = first.toEpochDay()
                )
            }

            val side = first.plusDays(11)

            if (!side.isAfter(today)) {
                result += Txn(
                    type = TxType.INCOME,
                    amountMinor = rs(8000 + random.nextInt(7000)),
                    incomeSource = IncomeSource.SIDE,
                    note = "Freelance project",
                    date = side.toEpochDay()
                )
            }

            val rent = first.plusDays(2)

            if (!rent.isAfter(today)) {
                result += Txn(
                    type = TxType.EXPENSE,
                    amountMinor = rs(18000),
                    categoryId = catIds["Rent & Bills"],
                    note = "Rent",
                    date = rent.toEpochDay()
                )
            }
        }

        for (dayOffset in 0 until 90) {

            val date = today.minusDays(dayOffset.toLong())

            for (item in pool) {

                if (random.nextDouble() < item.chance) {

                    val amount = random.nextInt(
                        item.rupees.first,
                        item.rupees.last + 1
                    )

                    result += Txn(
                        type = TxType.EXPENSE,
                        amountMinor = rs(amount),
                        categoryId = catIds[item.cat],
                        note = item.note,
                        date = date.toEpochDay()
                    )
                }
            }
        }

        return result
    }


    fun emis(
        categoryId: Long?,
        today: LocalDate
    ): List<Emi> {

        val thisMonth = YearMonth.from(today)

        return listOf(
            Emi(
                name = "Phone EMI",
                amountMinor = 300_000L,
                dueDay = today.plusDays(1).dayOfMonth,
                startMonth = thisMonth.minusMonths(5).toString(),
                totalInstallments = 12,
                categoryId = categoryId
            ),
            Emi(
                name = "Laptop EMI",
                amountMinor = 450_000L,
                dueDay = 25,
                startMonth = thisMonth.minusMonths(8).toString(),
                totalInstallments = 24,
                categoryId = categoryId
            )
        )
    }

    /**
     * Development-only sample EMI payments.
     */
    fun emiPayments(
        ids: List<Long>,
        emis: List<Emi>,
        today: LocalDate
    ): List<EmiPayment> {

        val thisMonth = YearMonth.from(today)

        return emis.zip(ids)
            .filter { (emi, _) ->
                EmiLogic.dueDateIn(
                    thisMonth,
                    emi.dueDay
                ).isBefore(today)
            }
            .map { (_, id) ->
                EmiPayment(
                    emiId = id,
                    month = thisMonth.toString(),
                    txnId = null
                )
            }
    }
}