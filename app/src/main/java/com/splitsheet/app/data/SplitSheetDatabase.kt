package com.splitsheet.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        LedgerEntity::class,
        MemberEntity::class,
        ExpenseEntity::class,
        SubItemEntity::class,
        PartialPaymentEntity::class,
        EditLogEntity::class,
        SettlementEntity::class,
        ExpensePresetEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class SplitSheetDatabase : RoomDatabase() {
    abstract fun dao(): SplitSheetDao

    companion object {
        internal val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE members ADD COLUMN avatarPath TEXT")
            }
        }

        @Volatile
        private var instance: SplitSheetDatabase? = null

        fun get(context: Context): SplitSheetDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SplitSheetDatabase::class.java,
                    "splitsheet.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    // No destructive fallback: a missing migration should fail loudly
                    // in testing, not silently wipe users' ledgers.
                    .build()
                    .also { instance = it }
            }
    }
}
