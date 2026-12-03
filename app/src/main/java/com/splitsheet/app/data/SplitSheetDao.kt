package com.splitsheet.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SplitSheetDao {

    @Query("SELECT * FROM ledgers ORDER BY createdAt ASC")
    fun observeLedgers(): Flow<List<LedgerEntity>>

    @Query("SELECT * FROM ledgers ORDER BY createdAt ASC")
    suspend fun getAllLedgersOnce(): List<LedgerEntity>

    @Query("SELECT COUNT(*) FROM ledgers")
    suspend fun countLedgers(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLedger(ledger: LedgerEntity): Long

    @Update
    suspend fun updateLedger(ledger: LedgerEntity)

    @Query("DELETE FROM ledgers WHERE id = :ledgerId")
    suspend fun deleteLedger(ledgerId: Long)

    @Query("DELETE FROM ledgers WHERE isSample = 1")
    suspend fun deleteSampleLedgers()

    @Query("SELECT * FROM members WHERE ledgerId = :ledgerId ORDER BY isSelf DESC, id ASC")
    fun observeMembers(ledgerId: Long): Flow<List<MemberEntity>>

    @Query("SELECT * FROM members WHERE ledgerId = :ledgerId ORDER BY isSelf DESC, id ASC")
    suspend fun getMembersOnce(ledgerId: Long): List<MemberEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMember(member: MemberEntity): Long

    @Update
    suspend fun updateMember(member: MemberEntity)

    @Query("DELETE FROM members WHERE id = :memberId")
    suspend fun deleteMember(memberId: Long)

    @Transaction
    @Query("SELECT * FROM expenses WHERE ledgerId = :ledgerId ORDER BY isPinned DESC, dateEpochDay DESC, id DESC")
    fun observeExpenses(ledgerId: Long): Flow<List<ExpenseFull>>

    @Transaction
    @Query("SELECT * FROM expenses WHERE ledgerId = :ledgerId ORDER BY isPinned DESC, dateEpochDay DESC, id DESC")
    suspend fun getExpensesOnce(ledgerId: Long): List<ExpenseFull>

    @Transaction
    @Query("SELECT * FROM expenses WHERE id = :expenseId")
    suspend fun getExpenseFull(expenseId: Long): ExpenseFull?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity): Long

    @Update
    suspend fun updateExpense(expense: ExpenseEntity)

    @Query("UPDATE expenses SET status = :status, updatedAt = :now WHERE id IN (:ids)")
    suspend fun updateExpenseStatusBulk(ids: List<Long>, status: String, now: Long = System.currentTimeMillis())

    @Query("UPDATE expenses SET category = :category, updatedAt = :now WHERE id IN (:ids)")
    suspend fun updateExpenseCategoryBulk(ids: List<Long>, category: String, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM expenses WHERE id IN (:ids)")
    suspend fun deleteExpensesBulk(ids: List<Long>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubItem(item: SubItemEntity): Long

    @Update
    suspend fun updateSubItem(item: SubItemEntity)

    @Query("DELETE FROM sub_items WHERE id = :id")
    suspend fun deleteSubItem(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPartialPayment(payment: PartialPaymentEntity): Long

    @Query("DELETE FROM partial_payments WHERE id = :id")
    suspend fun deletePartialPayment(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEditLog(log: EditLogEntity): Long

    @Query("SELECT * FROM settlements WHERE ledgerId = :ledgerId ORDER BY dateEpochDay DESC, id DESC")
    fun observeSettlements(ledgerId: Long): Flow<List<SettlementEntity>>

    @Query("SELECT * FROM settlements WHERE ledgerId = :ledgerId ORDER BY dateEpochDay DESC, id DESC")
    suspend fun getSettlementsOnce(ledgerId: Long): List<SettlementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSettlement(settlement: SettlementEntity): Long

    @Query("DELETE FROM settlements WHERE id = :id")
    suspend fun deleteSettlement(id: Long)

    @Query("SELECT * FROM presets WHERE ledgerId = :ledgerId ORDER BY id ASC")
    fun observePresets(ledgerId: Long): Flow<List<ExpensePresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPreset(preset: ExpensePresetEntity): Long

    @Query("DELETE FROM presets WHERE id = :id")
    suspend fun deletePreset(id: Long)

    @Transaction
    suspend fun restoreExpenseSnapshot(snapshot: ExpenseFull) {
        insertExpense(snapshot.expense)
        snapshot.subItems.forEach { insertSubItem(it) }
        snapshot.partialPayments.forEach { insertPartialPayment(it) }
        snapshot.editLogs.forEach { insertEditLog(it) }
    }
}
