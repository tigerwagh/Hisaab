package com.girish.hisaab.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.girish.hisaab.data.db.dao.AlertLogDao
import com.girish.hisaab.data.db.dao.LimitDao
import com.girish.hisaab.data.db.dao.RawSmsDao
import com.girish.hisaab.data.db.dao.TxnDao
import com.girish.hisaab.data.db.entity.AlertLogEntity
import com.girish.hisaab.data.db.entity.LimitSettingEntity
import com.girish.hisaab.data.db.entity.RawSmsEntity
import com.girish.hisaab.data.db.entity.TxnEntity

/** Every schema change needs a new version, a migration and a migration test (CODING-STANDARDS §12). */
@Database(
    entities = [TxnEntity::class, RawSmsEntity::class, LimitSettingEntity::class, AlertLogEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun txnDao(): TxnDao

    abstract fun rawSmsDao(): RawSmsDao

    abstract fun limitDao(): LimitDao

    abstract fun alertLogDao(): AlertLogDao

    companion object {
        const val NAME = "hisaab.db"
    }
}
