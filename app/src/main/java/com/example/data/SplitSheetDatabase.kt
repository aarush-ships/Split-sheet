package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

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
    version = 1,
    exportSchema = false
)
abstract class SplitSheetDatabase : RoomDatabase() {
    abstract fun dao(): SplitSheetDao

    companion object {
        @Volatile
        private var instance: SplitSheetDatabase? = null

        fun get(context: Context): SplitSheetDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SplitSheetDatabase::class.java,
                    "splitsheet.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { instance = it }
            }
    }
}
