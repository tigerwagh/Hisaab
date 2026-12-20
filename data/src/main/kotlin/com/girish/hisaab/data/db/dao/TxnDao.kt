package com.girish.hisaab.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.girish.hisaab.data.db.entity.DatedAmountRow
import com.girish.hisaab.data.db.entity.TxnEntity
import com.girish.hisaab.data.db.entity.TxnWithLinksRow
import kotlinx.coroutines.flow.Flow

@Dao
interface TxnDao {
    @Insert
    suspend fun insert(txn: TxnEntity): Long

    @Update
    suspend fun update(txn: TxnEntity)

    @Query("SELECT * FROM txn WHERE id = :id")
    suspend fun byId(id: Long): TxnEntity?

    @Query("SELECT * FROM txn WHERE direction = :direction AND rrn = :rrn")
    suspend fun byRrn(direction: String, rrn: String): TxnEntity?

    @Query("SELECT * FROM txn WHERE direction = 'DEBIT' AND occurred_at >= :since ORDER BY occurred_at, id")
    suspend fun debitsSince(since: Long): List<TxnEntity>

    @Query("SELECT * FROM txn ORDER BY occurred_at, id")
    suspend fun all(): List<TxnEntity>

    @Query("SELECT * FROM txn WHERE note_status = 'NEEDS_NOTE' ORDER BY occurred_at, id")
    suspend fun needsNote(): List<TxnEntity>

    @Query("SELECT * FROM txn WHERE note_status = 'NEEDS_NOTE' ORDER BY occurred_at, id")
    fun observeNeedsNote(): Flow<List<TxnEntity>>

    @Query("SELECT * FROM txn WHERE offsets_txn_id = :debitId ORDER BY occurred_at, id")
    fun observeOffsetsOf(debitId: Long): Flow<List<TxnEntity>>

    @Query("$SELECT_WITH_LINKS WHERE t.id = :id")
    fun observeById(id: Long): Flow<TxnWithLinksRow?>

    /** [pattern] is a LIKE pattern: '%' for everything. Substrings match, so "wig" finds SWIGGY. */
    @Query(
        "$SELECT_WITH_LINKS WHERE t.direction = :direction AND (:pattern = '%' OR t.note LIKE :pattern ESCAPE '\\' " +
            "OR t.payee_name LIKE :pattern ESCAPE '\\' OR t.payee_vpa LIKE :pattern ESCAPE '\\') " +
            "ORDER BY t.occurred_at DESC, t.id DESC",
    )
    fun observeList(direction: String, pattern: String): Flow<List<TxnWithLinksRow>>

    @Query("$SELECT_WITH_LINKS ORDER BY t.occurred_at DESC, t.id DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<TxnWithLinksRow>>

    @Query("SELECT COALESCE(SUM(countable_paise), 0) FROM ($COUNTABLE_DEBITS)")
    suspend fun countableSpend(start: Long, end: Long): Long

    @Query("SELECT COALESCE(SUM(countable_paise), 0) FROM ($COUNTABLE_DEBITS)")
    fun observeCountableSpend(start: Long, end: Long): Flow<Long>

    @Query(COUNTABLE_DEBITS)
    fun observeCountableDebits(start: Long, end: Long): Flow<List<DatedAmountRow>>

    /** The rows behind [observeCountableSpend], with their links: Insights splits them by category. */
    @Query(
        "$SELECT_WITH_LINKS WHERE t.direction = 'DEBIT' AND t.debit_type = 'EXPENSE' " +
            "AND t.status IN ('SUCCESS', 'PENDING') AND t.occurred_at >= :start AND t.occurred_at < :end " +
            "ORDER BY t.occurred_at DESC, t.id DESC",
    )
    fun observeExpenses(start: Long, end: Long): Flow<List<TxnWithLinksRow>>

    @Query("DELETE FROM txn WHERE id = :id")
    suspend fun deleteRow(id: Long)

    @Query(
        "UPDATE raw_sms SET parse_status = 'UNREADABLE', txn_id = NULL " +
            "WHERE txn_id = :txnId AND message_type IS NULL",
    )
    suspend fun reopenSmsOf(txnId: Long)

    /** An SMS I had entered by hand goes back to "Couldn't read" when that entry is deleted. */
    @Transaction
    suspend fun delete(id: Long) {
        reopenSmsOf(id)
        deleteRow(id)
    }

    private companion object {
        const val OFFSETS =
            "SELECT offsets_txn_id, SUM(amount_paise) AS back FROM txn " +
                "WHERE direction = 'CREDIT' AND status = 'SUCCESS' AND offsets_txn_id IS NOT NULL GROUP BY offsets_txn_id"

        /** ARCHITECTURE §10.3: countable spend is always calculated, never stored. */
        const val COUNTABLE_DEBITS =
            "SELECT d.occurred_at, MAX(0, d.amount_paise - COALESCE(o.back, 0)) AS countable_paise FROM txn d " +
                "LEFT JOIN ($OFFSETS) o ON o.offsets_txn_id = d.id " +
                "WHERE d.direction = 'DEBIT' AND d.debit_type = 'EXPENSE' AND d.status IN ('SUCCESS', 'PENDING') " +
                "AND d.occurred_at >= :start AND d.occurred_at < :end"

        const val SELECT_WITH_LINKS =
            "SELECT t.*, COALESCE(o.back, 0) AS returned_paise, l.amount_paise AS linked_amount_paise, " +
                "COALESCE(l.payee_name, l.payee_vpa) AS linked_payee, l.occurred_at AS linked_occurred_at " +
                "FROM txn t LEFT JOIN ($OFFSETS) o ON o.offsets_txn_id = t.id " +
                "LEFT JOIN txn l ON l.id = t.offsets_txn_id"
    }
}
