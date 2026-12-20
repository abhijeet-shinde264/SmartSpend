package com.abhi.smartspend.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.abhi.smartspend.SmartSpendApp
import com.abhi.smartspend.data.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = (app as SmartSpendApp).repo

    private fun <T> Flow<T>.hot(
        initial: T
    ): StateFlow<T> =
        stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            initial
        )

    // ---- Main data ----

    val txns: StateFlow<List<Txn>> =
        repo.txns.hot(emptyList())

    val categories: StateFlow<List<Category>> =
        repo.categories.hot(emptyList())

    val budget: StateFlow<Budget?> =
        repo.budget(
            Repo.monthKey(LocalDate.now())
        ).hot(null)

    val goal: StateFlow<SavingsGoal?> =
        repo.goal.hot(null)

    val salary: StateFlow<Long> =
        repo.settings.salaryMinor.hot(8_500_000L)

    val emis: StateFlow<List<Emi>> =
        repo.emis.hot(emptyList())

    val paidMonths: StateFlow<Map<Long, Set<String>>> =
        combine(
            repo.emiPayments,
            repo.txns
        ) { payments, transactions ->

            EmiLogic.paidMonths(
                payments,
                transactions.map { it.id }.toSet()
            )

        }.hot(emptyMap())

    // ---- Transactions ----

    fun save(t: Txn) {
        viewModelScope.launch {
            repo.save(t)
        }
    }

    fun delete(t: Txn) {
        viewModelScope.launch {
            repo.delete(t)
        }
    }

    // ---- Filters ----

    var filter by mutableStateOf(TxnFilter())
        private set

    @JvmName("applyFilter")
    fun setFilter(f: TxnFilter) {
        filter = f
    }

    // ---- Budget ----

    fun setBudget(limitMinor: Long) {
        viewModelScope.launch {
            repo.saveBudget(
                Budget(
                    month = Repo.monthKey(LocalDate.now()),
                    limitMinor = limitMinor
                )
            )
        }
    }

    // ---- Savings goals ----

    fun saveGoal(g: SavingsGoal) {
        viewModelScope.launch {
            repo.saveGoal(g)
        }
    }

    fun addToGoal(amountMinor: Long) {
        val currentGoal = goal.value ?: return

        saveGoal(
            currentGoal.copy(
                savedMinor =
                    currentGoal.savedMinor + amountMinor
            )
        )
    }

    // ---- Categories ----

    fun addCategory(
        name: String,
        emoji: String,
        color: Long
    ) {
        viewModelScope.launch {

            repo.saveCategory(
                Category(
                    name = name.trim(),
                    iconKey = emoji,
                    colorHex = color,
                    isCustom = true
                )
            )
        }
    }

    fun deleteCategory(c: Category) {

        val other = categories.value.firstOrNull {
            it.name == "Other" && !it.isCustom
        }?.id

        viewModelScope.launch {
            repo.deleteCategory(c, other)
        }

        if (c.id in filter.categoryIds) {
            setFilter(
                filter.copy(
                    categoryIds = filter.categoryIds - c.id
                )
            )
        }
    }

    // ---- Salary ----

    fun setSalary(minor: Long) {
        viewModelScope.launch {
            repo.settings.setSalary(minor)
        }
    }

    fun logSalary() {
        save(
            Txn(
                type = TxType.INCOME,
                amountMinor = salary.value,
                incomeSource = IncomeSource.SALARY,
                note = "Salary",
                date = LocalDate.now().toEpochDay()
            )
        )
    }

    // ---- EMIs ----

    fun saveEmi(e: Emi) {
        viewModelScope.launch {
            repo.saveEmi(e)
        }
    }

    fun deleteEmi(e: Emi) {
        viewModelScope.launch {
            repo.deleteEmi(e)
        }
    }

    fun markEmiPaid(d: EmiDue) {
        viewModelScope.launch {

            repo.markEmiPaid(
                d.emi,
                YearMonth.from(d.due),
                LocalDate.now()
            )
        }
    }

    fun undoEmiPaid(
        emiId: Long,
        month: String
    ) {
        viewModelScope.launch {
            repo.undoEmiPaid(emiId, month)
        }
    }

    // ---- Theme ----

    val themeMode: StateFlow<ThemeMode> =
        repo.settings.themeMode.hot(ThemeMode.SYSTEM)

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repo.settings.setThemeMode(mode)
        }
    }

    // ---- Onboarding ----

    val onboardingComplete: StateFlow<Boolean?> =
        repo.settings.onboardingComplete.stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            null
        )

    fun finishOnboarding() {
        viewModelScope.launch {
            repo.settings.completeOnboarding()
        }
    }

    // ---- Dashboard name ----

    val dashboardName: StateFlow<String> =
        repo.settings.dashboardName.hot("SmartSpend")

    fun setDashboardName(name: String) {
        viewModelScope.launch {
            repo.settings.setDashboardName(name)
        }
    }
}