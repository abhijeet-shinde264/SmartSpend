package com.abhi.smartspend.data


import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

class Repo(
    private val db: AppDb,
    val settings: SettingsStore
) {
    private val dao = db.dao()

    val txns = dao.transactions()
    val categories = dao.categories()
    val goal = dao.goal()
    val emis = dao.emis()
    val emiPayments = dao.emiPayments()

    fun budget(month: String) = dao.budget(month)

    // ---- Transactions ----

    suspend fun save(t: Txn) = dao.upsert(t)

    suspend fun delete(t: Txn) = dao.delete(t)

    // ---- Categories ----

    suspend fun saveCategory(c: Category) =
        dao.upsertCategory(c)

    suspend fun deleteCategory(
        c: Category,
        reassignTo: Long?
    ) {
        dao.reassignCategory(c.id, reassignTo)
        dao.deleteCategory(c)
    }

    /**
     * Creates missing built-in categories.
     * Does not insert sample transactions, budgets,
     * goals, EMIs or payments.
     */
    suspend fun ensureDefaultCategories() {

        db.withTransaction {

            val existing = dao
                .categoriesSnapshot()
                .toMutableList()

            DefaultCategories.all.forEach { category ->

                val alreadyExists = existing.any {
                    it.name.trim().equals(
                        category.name,
                        ignoreCase = true
                    )
                }

                if (!alreadyExists) {

                    val id = dao.upsertCategory(category)

                    existing.add(
                        category.copy(id = id)
                    )
                }
            }
        }
    }

    // ---- Budgets ----

    suspend fun saveBudget(b: Budget) =
        dao.upsertBudget(b)

    // ---- Savings goals ----

    suspend fun saveGoal(g: SavingsGoal) =
        dao.upsertGoal(g)

    // ---- EMIs ----

    suspend fun saveEmi(e: Emi) =
        dao.upsertEmi(e)

    suspend fun deleteEmi(e: Emi) {

        dao.deletePaymentsFor(e.id)
        dao.deleteEmi(e)
    }

    /**
     * Logs an installment as an expense and
     * remembers that the month has been paid.
     */
    suspend fun markEmiPaid(
        e: Emi,
        month: YearMonth,
        date: LocalDate
    ) {

        db.withTransaction {

            val txnId = dao.upsert(
                Txn(
                    type = TxType.EXPENSE,
                    amountMinor = e.amountMinor,
                    categoryId = e.categoryId,
                    note = e.name,
                    date = date.toEpochDay()
                )
            )

            dao.upsertEmiPayment(
                EmiPayment(
                    emiId = e.id,
                    month = month.toString(),
                    txnId = txnId
                )
            )
        }
    }

    suspend fun undoEmiPaid(
        emiId: Long,
        month: String
    ) {

        db.withTransaction {

            val payment = dao.emiPayment(
                emiId,
                month
            ) ?: return@withTransaction

            payment.txnId?.let {
                dao.deleteTxnById(it)
            }

            dao.deleteEmiPayment(payment)
        }
    }

    // ---- Development-only sample data ----

    /**
     * Loads sample data for development.
     * Production startup never calls this function.
     */
    suspend fun seedIfEmpty() {

        db.withTransaction {

            if (dao.categoryCount() > 0) {
                return@withTransaction
            }

            val today = LocalDate.now()

            val cats = SeedData.categories

            val ids = dao.insertCategories(cats)

            val idByName = cats
                .map { it.name }
                .zip(ids)
                .toMap()

            dao.insertTxns(
                SeedData.transactions(
                    idByName,
                    today
                )
            )

            dao.upsertBudget(
                Budget(
                    month = monthKey(today),
                    limitMinor = 6_000_000L
                )
            )

            dao.upsertGoal(
                SavingsGoal(
                    name = "Goa trip fund",
                    targetMinor = 6_000_000L,
                    savedMinor = 2_250_000L,
                    deadline = today
                        .plusMonths(5)
                        .toEpochDay()
                )
            )

            val seedEmis = SeedData.emis(
                idByName["EMI"],
                today
            )

            val emiIds = dao.insertEmis(seedEmis)

            SeedData.emiPayments(
                emiIds,
                seedEmis,
                today
            ).forEach {
                dao.upsertEmiPayment(it)
            }
        }
    }

    /**
     * Development only.
     * WARNING: Deletes all database records.
     * No production UI should call this.
     */
    suspend fun resetToSample() {

        withContext(Dispatchers.IO) {
            db.clearAllTables()
        }

        seedIfEmpty()
    }

    /**
     * Development helper for assigning an EMI
     * category to existing EMI records.
     */
    suspend fun ensureEmiCategory() {

        val cats = dao.categoriesSnapshot()

        if (cats.isEmpty()) return

        val id = cats.firstOrNull {
            it.name.equals(
                "EMI",
                ignoreCase = true
            )
        }?.id ?: dao.upsertCategory(
            Category(
                name = "EMI",
                iconKey = "emi",
                colorHex = 0xFF30B0C7
            )
        )

        dao.setAllEmiCategory(id)
    }

    // ---- Reminders ----

    suspend fun reminderSnapshot(
        today: LocalDate
    ): ReminderSnapshot {

        val emis = dao.activeEmis()
        val txns = dao.txnsSnapshot()

        val paid = EmiLogic.paidMonths(
            dao.allEmiPayments(),
            txns.map { it.id }.toSet()
        )

        return ReminderSnapshot(
            emis = emis,
            paid = paid,
            balanceMinor = Calc.summary(
                txns,
                YearMonth.from(today)
            ).balance
        )
    }

    companion object {

        fun monthKey(d: LocalDate): String =
            d.format(
                DateTimeFormatter.ofPattern("yyyy-MM")
            )
    }
}

data class ReminderSnapshot(
    val emis: List<Emi>,
    val paid: Map<Long, Set<String>>,
    val balanceMinor: Long
)