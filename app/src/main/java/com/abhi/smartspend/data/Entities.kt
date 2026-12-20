package com.abhi.smartspend.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class TxType { INCOME, EXPENSE }
enum class IncomeSource { SALARY, SIDE }

@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val iconKey: String,
    val colorHex: Long,
    val isCustom: Boolean = false
)

/** amountMinor is in paise (₹1 = 100). date is LocalDate.toEpochDay(). */
@Entity(tableName = "transactions", indices = [Index("categoryId"), Index("date")])
data class Txn(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: TxType,
    val amountMinor: Long,
    val categoryId: Long? = null,
    val incomeSource: IncomeSource? = null,
    val note: String = "",
    val date: Long
)

/** One budget per month, keyed "yyyy-MM". */
@Entity(tableName = "budgets")
data class Budget(@PrimaryKey val month: String, val limitMinor: Long)

@Entity(tableName = "goals")
data class SavingsGoal(
    @PrimaryKey val id: Long = 1,
    val name: String,
    val targetMinor: Long,
    val savedMinor: Long,
    val deadline: Long // epoch day
)

@Entity(tableName = "emis")
data class Emi(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val amountMinor: Long,
    val dueDay: Int,                 // 1..31; short months use their last day
    val startMonth: String,
    val totalInstallments: Int? = null,
    val categoryId: Long? = null,
    val active: Boolean = true
)

/** One row per EMI per month that has been paid. */
@Entity(tableName = "emi_payments", primaryKeys = ["emiId", "month"])
data class EmiPayment(val emiId: Long, val month: String, val txnId: Long? = null)