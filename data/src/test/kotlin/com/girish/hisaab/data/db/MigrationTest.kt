package com.girish.hisaab.data.db

import android.database.SQLException
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.girish.hisaab.data.repository.RoomTxnRepository
import com.girish.hisaab.domain.model.NoteStatus
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Every migration keeps every row and ends in exactly the schema Room expects (CODING-STANDARDS §12). */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), AppDatabase::class.java)

    @Test
    fun migrate1To2_keepsEveryRow_withNoCategory() = runTest {
        helper.createDatabase(NAME, 1).use { db ->
            TxnRulesCallback.onCreate(db) // a real version 1 database has the triggers too
            db.execSQL(insert(id = 1, amountPaise = 25_000, note = "'biryani'", noteStatus = "NOTED"))
            db.execSQL(insert(id = 2, amountPaise = 9_900, note = "NULL", noteStatus = "NEEDS_NOTE"))
        }

        val migrated = helper.runMigrationsAndValidate(NAME, 2, true, Migrations.MIGRATION_1_2)

        migrated.query("SELECT COUNT(*) FROM txn WHERE category IS NULL").use {
            it.moveToFirst()
            assertThat(it.getInt(0)).isEqualTo(2)
        }
        // The money rules still hold after the migration.
        assertThrows(SQLException::class.java) { migrated.execSQL(insert(id = 3, amountPaise = 0)) }
        migrated.close()

        val database = Room.databaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java, NAME)
            .addMigrations(*Migrations.ALL)
            .allowMainThreadQueries()
            .build()
        val txns = RoomTxnRepository(database.txnDao())
        val kept = txns.get(1)
        assertThat(kept?.note).isEqualTo("biryani")
        assertThat(kept?.category).isNull()
        assertThat(kept?.noteStatus).isEqualTo(NoteStatus.NOTED) // old notes aren't asked again (SPEC FR-K4)
        assertThat(txns.get(2)?.needsNote).isTrue()
        database.close()
    }

    private fun insert(id: Long, amountPaise: Long, note: String = "NULL", noteStatus: String = "NEEDS_NOTE") =
        "INSERT INTO txn (id, direction, status, channel, debit_type, credit_type, amount_paise, occurred_at, " +
            "payee_name, payee_vpa, instrument_last4, rrn, note, note_status, offsets_txn_id, source, edited, " +
            "created_at, updated_at) VALUES ($id, 'DEBIT', 'SUCCESS', 'UPI', 'EXPENSE', NULL, $amountPaise, " +
            "$AT, 'SWIGGY', NULL, NULL, NULL, $note, '$noteStatus', NULL, 'SMS', 0, $AT, $AT)"

    private companion object {
        const val NAME = "migration-test.db"
        const val AT = 1_765_530_000_000L
    }
}
