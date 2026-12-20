package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BusinessProfileDao {
    @Query("SELECT * FROM business_profile WHERE id = 1")
    fun observeProfile(): Flow<BusinessProfileEntity?>

    @Query("SELECT * FROM business_profile WHERE id = 1")
    suspend fun getProfileOnce(): BusinessProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: BusinessProfileEntity)
}

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers ORDER BY serialNumber ASC, id ASC")
    fun observeAllCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers ORDER BY serialNumber ASC, id ASC")
    suspend fun getAllCustomersOnce(): List<CustomerEntity>

    @Query("SELECT MAX(serialNumber) FROM customers")
    suspend fun getMaxSerialNumber(): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: CustomerEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomers(customers: List<CustomerEntity>)

    @Update
    suspend fun updateCustomer(customer: CustomerEntity)

    @Delete
    suspend fun deleteCustomer(customer: CustomerEntity)

    @Query("DELETE FROM customers")
    suspend fun deleteAllCustomers()

    @Transaction
    suspend fun deleteAndResequence(customer: CustomerEntity) {
        deleteCustomer(customer)
        val remaining = getAllCustomersOnce()
        remaining.forEachIndexed { index, item ->
            val expectedSerial = index + 1
            if (item.serialNumber != expectedSerial) {
                updateCustomer(item.copy(serialNumber = expectedSerial))
            }
        }
    }
}

@Dao
interface AttendanceDao {
    @Query("SELECT * FROM daily_attendance")
    fun observeAllAttendance(): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM daily_attendance")
    suspend fun getAllAttendanceOnce(): List<AttendanceEntity>

    @Query("SELECT * FROM daily_attendance WHERE dateKey = :dateKey")
    fun observeAttendanceForDate(dateKey: String): Flow<List<AttendanceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttendance(entry: AttendanceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<AttendanceEntity>)

    @Query("DELETE FROM daily_attendance WHERE dateKey = :dateKey AND customerId = :customerId")
    suspend fun deleteEntry(dateKey: String, customerId: Long)

    @Query("DELETE FROM daily_attendance")
    suspend fun deleteAllAttendance()
}

@Dao
interface MonthlyPaymentDao {
    @Query("SELECT * FROM monthly_payments")
    fun observeAllPayments(): Flow<List<MonthlyPaymentEntity>>

    @Query("SELECT * FROM monthly_payments")
    suspend fun getAllPaymentsOnce(): List<MonthlyPaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPayment(payment: MonthlyPaymentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(payments: List<MonthlyPaymentEntity>)

    @Query("DELETE FROM monthly_payments")
    suspend fun deleteAllPayments()
}

@Dao
interface ClosedBillSnapshotDao {
    @Query("SELECT * FROM closed_bill_snapshots ORDER BY monthKey DESC, serialNumberSnapshot ASC")
    fun observeAllSnapshots(): Flow<List<ClosedBillSnapshotEntity>>

    @Query("SELECT * FROM closed_bill_snapshots")
    suspend fun getAllSnapshotsOnce(): List<ClosedBillSnapshotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSnapshot(snapshot: ClosedBillSnapshotEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(snapshots: List<ClosedBillSnapshotEntity>)

    @Query("DELETE FROM closed_bill_snapshots WHERE monthKey = :monthKey AND customerId = :customerId")
    suspend fun deleteSnapshot(monthKey: String, customerId: Long)

    @Query("DELETE FROM closed_bill_snapshots")
    suspend fun deleteAllSnapshots()
}

@Dao
interface DailyCollectionDao {
    @Query("SELECT * FROM daily_collections")
    fun observeAllCollections(): Flow<List<DailyCollectionEntity>>

    @Query("SELECT * FROM daily_collections")
    suspend fun getAllCollectionsOnce(): List<DailyCollectionEntity>

    @Query("SELECT * FROM daily_collections WHERE date = :dateKey")
    fun observeCollectionsForDate(dateKey: String): Flow<List<DailyCollectionEntity>>

    @Query("SELECT * FROM daily_collections WHERE customerId = :customerId AND date = :dateKey LIMIT 1")
    suspend fun getCollectionForCustomerDate(customerId: Long, dateKey: String): DailyCollectionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCollection(entry: DailyCollectionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<DailyCollectionEntity>)

    @Query("DELETE FROM daily_collections WHERE customerId = :customerId AND date = :dateKey")
    suspend fun deleteEntry(customerId: Long, dateKey: String)

    @Query("DELETE FROM daily_collections")
    suspend fun deleteAllCollections()
}

@Dao
interface ExpenseEntryDao {
    @Query("SELECT * FROM expense_entries ORDER BY date DESC, createdAt DESC, id DESC")
    fun observeAllExpenses(): Flow<List<ExpenseEntryEntity>>

    @Query("SELECT * FROM expense_entries ORDER BY date DESC, createdAt DESC, id DESC")
    suspend fun getAllExpensesOnce(): List<ExpenseEntryEntity>

    @Query("SELECT * FROM expense_entries WHERE month = :monthKey ORDER BY date DESC, createdAt DESC, id DESC")
    suspend fun getExpensesForMonthOnce(monthKey: String): List<ExpenseEntryEntity>

    @Query("SELECT COUNT(*) FROM expense_entries WHERE date = :dateKey")
    suspend fun countEntriesForDate(dateKey: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpense(entry: ExpenseEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<ExpenseEntryEntity>)

    @Delete
    suspend fun deleteExpense(entry: ExpenseEntryEntity)

    @Query("DELETE FROM expense_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM expense_entries")
    suspend fun deleteAllExpenses()
}

@Dao
interface DailyExpenseCheckDao {
    @Query("SELECT * FROM daily_expense_checks")
    fun observeAllChecks(): Flow<List<DailyExpenseCheckEntity>>

    @Query("SELECT * FROM daily_expense_checks")
    suspend fun getAllChecksOnce(): List<DailyExpenseCheckEntity>

    @Query("SELECT * FROM daily_expense_checks WHERE date = :dateKey LIMIT 1")
    suspend fun getCheckForDate(dateKey: String): DailyExpenseCheckEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCheck(check: DailyExpenseCheckEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(checks: List<DailyExpenseCheckEntity>)

    @Query("DELETE FROM daily_expense_checks WHERE date = :dateKey")
    suspend fun deleteByDate(dateKey: String)

    @Query("DELETE FROM daily_expense_checks")
    suspend fun deleteAllChecks()
}
