package com.abhi.smartspend.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    @Query("SELECT * FROM transactions ORDER BY date DESC, id DESC")
    fun transactions(): Flow<List<Txn>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(t: Txn): Long
    @Insert suspend fun insertTxns(list: List<Txn>)
    @Delete suspend fun delete(t: Txn)

    @Query("SELECT * FROM categories ORDER BY isCustom, id")
    fun categories(): Flow<List<Category>>
    @Query("SELECT COUNT(*) FROM categories") suspend fun categoryCount(): Int
    @Insert suspend fun insertCategories(list: List<Category>): List<Long>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertCategory(c: Category): Long
    @Delete suspend fun deleteCategory(c: Category)

    @Query("SELECT * FROM budgets WHERE month = :month")
    fun budget(month: String): Flow<Budget?>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertBudget(b: Budget)

    @Query("SELECT * FROM goals WHERE id = 1")
    fun goal(): Flow<SavingsGoal?>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertGoal(g: SavingsGoal)

    @Query("UPDATE transactions SET categoryId = :newId WHERE categoryId = :oldId")
    suspend fun reassignCategory(oldId: Long, newId: Long?)

    @Query("SELECT * FROM emis ORDER BY dueDay, id")
    fun emis(): Flow<List<Emi>>
    @Query("SELECT * FROM emis WHERE active = 1")
    suspend fun activeEmis(): List<Emi>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertEmi(e: Emi): Long
    @Insert suspend fun insertEmis(list: List<Emi>): List<Long>
    @Query("SELECT * FROM emi_payments WHERE emiId = :emiId AND month = :month")
    suspend fun emiPayment(emiId: Long, month: String): EmiPayment?
    @Delete suspend fun deleteEmi(e: Emi)

    @Query("SELECT * FROM emi_payments")
    fun emiPayments(): Flow<List<EmiPayment>>
    @Query("SELECT * FROM emi_payments")
    suspend fun allEmiPayments(): List<EmiPayment>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertEmiPayment(p: EmiPayment)
    @Delete suspend fun deleteEmiPayment(p: EmiPayment)
    @Query("DELETE FROM emi_payments WHERE emiId = :emiId") suspend fun deletePaymentsFor(emiId: Long)

    // Used by the background reminder in Step 2 (needs one-shot reads, not Flows).
    @Query("SELECT * FROM transactions") suspend fun txnsSnapshot(): List<Txn>
    @Query("DELETE FROM transactions WHERE id = :id") suspend fun deleteTxnById(id: Long)

    @Query("SELECT * FROM categories") suspend fun categoriesSnapshot(): List<Category>
    @Query("UPDATE emis SET categoryId = :id WHERE categoryId IS NOT :id") suspend fun setAllEmiCategory(id: Long)

}