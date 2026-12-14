package com.girish.hisaab.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.girish.hisaab.data.db.entity.RawSmsEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RawSmsDao {
    /** Returns -1 when the identity hash already exists. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(sms: RawSmsEntity): Long

    @Update
    suspend fun update(sms: RawSmsEntity)

    @Query(
        "SELECT EXISTS(SELECT 1 FROM raw_sms WHERE sender_core = :senderCore AND body = :body " +
            "AND (ABS(smsc_at - :smscAt) <= :window OR ABS(received_at - :receivedAt) <= :window))",
    )
    suspend fun hasTwin(senderCore: String, body: String, smscAt: Long, receivedAt: Long, window: Long): Boolean

    @Query("SELECT * FROM raw_sms WHERE id = :id")
    suspend fun byId(id: Long): RawSmsEntity?

    @Query("SELECT * FROM raw_sms WHERE body IS NOT NULL ORDER BY received_at, id")
    suspend fun allWithBody(): List<RawSmsEntity>

    @Query("SELECT * FROM raw_sms WHERE parser_version = 0 AND body IS NOT NULL ORDER BY received_at, id")
    suspend fun unprocessed(): List<RawSmsEntity>

    @Query("SELECT * FROM raw_sms WHERE parse_status = 'UNREADABLE' AND body IS NOT NULL ORDER BY received_at, id")
    fun observeUnreadable(): Flow<List<RawSmsEntity>>

    @Query("SELECT * FROM raw_sms WHERE txn_id = :txnId ORDER BY received_at, id")
    fun observeForTxn(txnId: Long): Flow<List<RawSmsEntity>>

    @Query("SELECT * FROM raw_sms ORDER BY received_at DESC LIMIT 1")
    fun observeLatest(): Flow<RawSmsEntity?>

    @Query("SELECT COUNT(*) FROM raw_sms WHERE origin = 'RECONCILE' AND received_at >= :since")
    suspend fun countRecoveredSince(since: Long): Int

    @Query("UPDATE raw_sms SET body = NULL WHERE body IS NOT NULL AND received_at < :before")
    suspend fun clearBodiesBefore(before: Long)
}
