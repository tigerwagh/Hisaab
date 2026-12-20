package com.girish.hisaab.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Every schema change, oldest first. Each has a test in MigrationTest (CODING-STANDARDS §12). */
internal object Migrations {
    /** 1 → 2: the category of a payment (SPEC FR-K1). Existing rows stay uncategorised; the triggers are untouched. */
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE txn ADD COLUMN category TEXT")
        }
    }

    val ALL: Array<Migration> = arrayOf(MIGRATION_1_2)
}
