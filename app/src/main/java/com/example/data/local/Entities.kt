package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "business_profile")
data class BusinessProfileEntity(
    @PrimaryKey val id: Int = 1,
    val firmName: String = "Aman Cooling",
    val address: String = "",
    val phone: String = "",
    val defaultRate: Int = 25,
    @ColumnInfo(typeAffinity = ColumnInfo.BLOB)
    val logoBytes: ByteArray? = null,
    @ColumnInfo(typeAffinity = ColumnInfo.BLOB)
    val stampBytes: ByteArray? = null,
    val upiId1: String = "",
    val upiId2: String = "",
    @ColumnInfo(typeAffinity = ColumnInfo.BLOB)
    val upiQrBytes: ByteArray? = null,
    val expenseReminderEnabled: Boolean = true,
    val expenseReminderHour: Int = 19,
    val expenseReminderMinute: Int = 0
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as BusinessProfileEntity
        if (id != other.id) return false
        if (firmName != other.firmName) return false
        if (address != other.address) return false
        if (phone != other.phone) return false
        if (defaultRate != other.defaultRate) return false
        if (!logoBytes.contentEquals(other.logoBytes)) return false
        if (!stampBytes.contentEquals(other.stampBytes)) return false
        if (upiId1 != other.upiId1) return false
        if (upiId2 != other.upiId2) return false
        if (!upiQrBytes.contentEquals(other.upiQrBytes)) return false
        if (expenseReminderEnabled != other.expenseReminderEnabled) return false
        if (expenseReminderHour != other.expenseReminderHour) return false
        if (expenseReminderMinute != other.expenseReminderMinute) return false
        return true
    }

    override fun hashCode(): Int {
        var result = id
        result = 31 * result + firmName.hashCode()
        result = 31 * result + address.hashCode()
        result = 31 * result + phone.hashCode()
        result = 31 * result + defaultRate
        result = 31 * result + (logoBytes?.contentHashCode() ?: 0)
        result = 31 * result + (stampBytes?.contentHashCode() ?: 0)
        result = 31 * result + upiId1.hashCode()
        result = 31 * result + upiId2.hashCode()
        result = 31 * result + (upiQrBytes?.contentHashCode() ?: 0)
        result = 31 * result + expenseReminderEnabled.hashCode()
        result = 31 * result + expenseReminderHour
        result = 31 * result + expenseReminderMinute
        return result
    }
}

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val serialNumber: Int,
    val name: String,
    val address: String,
    val mobile: String,
    val ratePerJar: Int,
    val openingDue: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val vendorName: String = "Unassigned"
)

@Entity(
    tableName = "daily_attendance",
    primaryKeys = ["dateKey", "customerId"],
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("customerId"), Index("dateKey")]
)
data class AttendanceEntity(
    val dateKey: String, // YYYY-MM-DD
    val customerId: Long,
    val jars: Int, // 0 = Absent, >0 = Present jar count
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "monthly_payments",
    primaryKeys = ["monthKey", "customerId"],
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("customerId"), Index("monthKey")]
)
data class MonthlyPaymentEntity(
    val monthKey: String, // YYYY-MM
    val customerId: Long,
    val amountPaid: Int,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "closed_bill_snapshots",
    primaryKeys = ["monthKey", "customerId"],
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("customerId"), Index("monthKey")]
)
data class ClosedBillSnapshotEntity(
    val monthKey: String, // YYYY-MM
    val customerId: Long,
    val billNumber: String, // #AC-MMM-NN
    val serialNumberSnapshot: Int,
    val customerName: String,
    val customerAddress: String,
    val customerMobile: String,
    val ratePerJar: Int,
    val presentDays: Int,
    val absentDays: Int,
    val totalJars: Int,
    val currentMonthBill: Int,
    val previousDue: Int,
    val totalPayable: Int,
    val amountPaid: Int,
    val balanceDue: Int,
    val closedAtMillis: Long,
    val closedDateFormatted: String,
    val vendorName: String = "Unassigned"
)

@Entity(
    tableName = "daily_collections",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["customerId", "date"], unique = true),
        Index(value = ["date"]),
        Index(value = ["customerId"])
    ]
)
data class DailyCollectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val customerId: Long,
    val vendorName: String = "Unassigned",
    val date: String, // YYYY-MM-DD
    val amount: Int = 0,
    val paymentMode: String = "CASH", // "CASH" or "UPI"
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "expense_entries",
    indices = [
        Index(value = ["month"]),
        Index(value = ["date"]),
        Index(value = ["category"])
    ]
)
data class ExpenseEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val month: String, // YYYY-MM
    val date: String, // YYYY-MM-DD
    val category: String, // "RENT", "ELECTRICITY", "STAFF", "FUEL", "EXTRA"
    val amount: Double = 0.0, // >= 0.0; 0.0 allowed for "No Expense"
    val paymentMode: String = "CASH", // "CASH" or "UPI"
    val note: String = "",
    val staffVendorName: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_expense_checks")
data class DailyExpenseCheckEntity(
    @PrimaryKey val date: String, // YYYY-MM-DD
    val noExpenseConfirmed: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)
