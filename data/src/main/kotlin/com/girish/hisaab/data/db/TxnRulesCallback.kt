package com.girish.hisaab.data.db

import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

/** Enforces the txn field rules of ARCHITECTURE §9 in the database. Room can't declare CHECK, so triggers do it. */
internal object TxnRulesCallback : RoomDatabase.Callback() {
    private const val RULES =
        "NEW.amount_paise <= 0 " +
            "OR (NEW.direction = 'DEBIT') != (NEW.debit_type IS NOT NULL) " +
            "OR (NEW.direction = 'CREDIT') != (NEW.credit_type IS NOT NULL) " +
            "OR (NEW.offsets_txn_id IS NOT NULL AND NEW.direction != 'CREDIT')"

    override fun onCreate(db: SupportSQLiteDatabase) {
        listOf("INSERT", "UPDATE").forEach { event ->
            db.execSQL(
                "CREATE TRIGGER IF NOT EXISTS txn_rules_${event.lowercase()} BEFORE $event ON txn WHEN $RULES " +
                    "BEGIN SELECT RAISE(ABORT, 'txn rules violated'); END",
            )
        }
    }
}
