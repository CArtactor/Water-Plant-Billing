package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        BusinessProfileEntity::class,
        CustomerEntity::class,
        AttendanceEntity::class,
        MonthlyPaymentEntity::class,
        ClosedBillSnapshotEntity::class,
        DailyCollectionEntity::class,
        ExpenseEntryEntity::class,
        DailyExpenseCheckEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AmanCoolingDatabase : RoomDatabase() {
    abstract fun businessProfileDao(): BusinessProfileDao
    abstract fun customerDao(): CustomerDao
    abstract fun attendanceDao(): AttendanceDao
    abstract fun monthlyPaymentDao(): MonthlyPaymentDao
    abstract fun closedBillSnapshotDao(): ClosedBillSnapshotDao
    abstract fun dailyCollectionDao(): DailyCollectionDao
    abstract fun expenseEntryDao(): ExpenseEntryDao
    abstract fun dailyExpenseCheckDao(): DailyExpenseCheckDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE business_profile ADD COLUMN upiId1 TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE business_profile ADD COLUMN upiId2 TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE business_profile ADD COLUMN upiQrBytes BLOB")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE customers ADD COLUMN vendorName TEXT NOT NULL DEFAULT 'Unassigned'")
                db.execSQL("ALTER TABLE closed_bill_snapshots ADD COLUMN vendorName TEXT NOT NULL DEFAULT 'Unassigned'")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `daily_collections` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `customerId` INTEGER NOT NULL,
                        `vendorName` TEXT NOT NULL DEFAULT 'Unassigned',
                        `date` TEXT NOT NULL,
                        `amount` INTEGER NOT NULL DEFAULT 0,
                        `paymentMode` TEXT NOT NULL DEFAULT 'CASH',
                        `updatedAt` INTEGER NOT NULL,
                        FOREIGN KEY(`customerId`) REFERENCES `customers`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_daily_collections_customerId_date` ON `daily_collections` (`customerId`, `date`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_daily_collections_date` ON `daily_collections` (`date`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_daily_collections_customerId` ON `daily_collections` (`customerId`)")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `business_profile` ADD COLUMN `expenseReminderEnabled` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `business_profile` ADD COLUMN `expenseReminderHour` INTEGER NOT NULL DEFAULT 19")
                db.execSQL("ALTER TABLE `business_profile` ADD COLUMN `expenseReminderMinute` INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `expense_entries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `month` TEXT NOT NULL,
                        `date` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `amount` REAL NOT NULL DEFAULT 0.0,
                        `paymentMode` TEXT NOT NULL DEFAULT 'CASH',
                        `note` TEXT NOT NULL DEFAULT '',
                        `staffVendorName` TEXT,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_expense_entries_month` ON `expense_entries` (`month`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_expense_entries_date` ON `expense_entries` (`date`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_expense_entries_category` ON `expense_entries` (`category`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `daily_expense_checks` (
                        `date` TEXT NOT NULL,
                        `noExpenseConfirmed` INTEGER NOT NULL DEFAULT 1,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`date`)
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var INSTANCE: AmanCoolingDatabase? = null

        fun getInstance(context: Context): AmanCoolingDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AmanCoolingDatabase::class.java,
                    "aman_cooling_offline.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
