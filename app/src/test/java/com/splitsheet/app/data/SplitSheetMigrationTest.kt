package com.splitsheet.app.data

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Upgrading the app must keep existing ledgers. Builds a version 1 database from
 * app/schemas, runs the real migration, and checks Room accepts the result.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class SplitSheetMigrationTest {

    private val dbName = "migration-test.db"

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        SplitSheetDatabase::class.java
    )

    @Test
    fun upgradeFrom1To2KeepsLedgersAndMembers() {
        helper.createDatabase(dbName, 1).apply {
            execSQL("INSERT INTO ledgers (id, name, currencyCode, createdAt, isSample) VALUES (1, 'Goa trip', 'INR', 0, 0)")
            execSQL("INSERT INTO members (id, ledgerId, name, isSelf, colorIndex, upiId) VALUES (10, 1, 'Riya', 0, 1, 'riya@okhdfcbank')")
            close()
        }

        // Fails if the migrated schema does not match what version 2 expects.
        helper.runMigrationsAndValidate(dbName, 2, true, SplitSheetDatabase.MIGRATION_1_2).close()

        val db = Room.databaseBuilder(
            ApplicationProvider.getApplicationContext(),
            SplitSheetDatabase::class.java,
            dbName
        ).addMigrations(SplitSheetDatabase.MIGRATION_1_2).allowMainThreadQueries().build()
        try {
            val cursor = db.openHelper.readableDatabase.query("SELECT name, upiId, avatarPath FROM members WHERE id = 10")
            cursor.use {
                it.moveToFirst()
                assertEquals("Riya", it.getString(0))
                assertEquals("riya@okhdfcbank", it.getString(1))
                assertNull(it.getString(2))
            }
            assertEquals(1, runBlocking { db.dao().countLedgers() })
        } finally {
            db.close()
        }
    }
}
