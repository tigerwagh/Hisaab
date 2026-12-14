package com.girish.hisaab.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.girish.hisaab.data.db.entity.AlertLogEntity
import com.girish.hisaab.data.db.entity.LimitSettingEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LimitDao {
    @Query("SELECT * FROM limit_setting WHERE scope = :scope")
    fun observe(scope: String): Flow<List<LimitSettingEntity>>

    @Query("SELECT * FROM limit_setting WHERE scope = :scope")
    suspend fun all(scope: String): List<LimitSettingEntity>

    @Upsert
    suspend fun saveAll(limits: List<LimitSettingEntity>)
}

@Dao
interface AlertLogDao {
    /** Returns -1 when this alert already fired. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(alert: AlertLogEntity): Long

    @Query("SELECT * FROM alert_log WHERE kind = 'PACE' ORDER BY fired_at DESC LIMIT 1")
    suspend fun lastPaceAlert(): AlertLogEntity?
}
