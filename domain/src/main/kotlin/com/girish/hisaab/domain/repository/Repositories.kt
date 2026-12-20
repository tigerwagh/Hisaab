package com.girish.hisaab.domain.repository

import com.girish.hisaab.domain.model.AlertRecord
import com.girish.hisaab.domain.model.AppSettings
import com.girish.hisaab.domain.model.Direction
import com.girish.hisaab.domain.model.LimitSettings
import com.girish.hisaab.domain.model.Money
import com.girish.hisaab.domain.model.RawSms
import com.girish.hisaab.domain.model.Txn
import com.girish.hisaab.domain.model.TxnWithLinks
import kotlinx.coroutines.flow.Flow
import java.time.Duration
import java.time.Instant

interface TxnRepository {
    suspend fun insert(txn: Txn): Txn

    suspend fun update(txn: Txn)

    suspend fun delete(id: Long)

    suspend fun get(id: Long): Txn?

    suspend fun findByRrn(direction: Direction, rrn: String): Txn?

    suspend fun debitsSince(since: Instant): List<Txn>

    suspend fun needingNote(): List<Txn>

    fun observe(id: Long): Flow<TxnWithLinks?>

    /** Credits linked to a debit. */
    fun observeOffsetsOf(debitId: Long): Flow<List<Txn>>

    fun observeNeedingNote(): Flow<List<Txn>>

    /** Newest first. [query] matches any part of the note, payee name or UPI ID. */
    fun observeList(direction: Direction, query: String = ""): Flow<List<TxnWithLinks>>

    fun observeRecent(limit: Int): Flow<List<TxnWithLinks>>

    suspend fun all(): List<Txn>
}

interface SpendRepository {
    /** Countable spend in [start, end): SPEC §6, ARCHITECTURE §10.3. */
    suspend fun countableSpend(start: Instant, end: Instant): Money

    fun observeCountableSpend(start: Instant, end: Instant): Flow<Money>

    /** Every countable debit in the range with what it adds to spend, for per-day totals. */
    fun observeCountableDebits(start: Instant, end: Instant): Flow<List<DatedAmount>>

    /** Every counted debit in the range with its links, newest first: what Insights splits by category. */
    fun observeExpenses(start: Instant, end: Instant): Flow<List<TxnWithLinks>>
}

data class DatedAmount(val at: Instant, val amount: Money)

interface RawSmsRepository {
    /** Returns the stored SMS, or null if its identity hash already exists. */
    suspend fun insertIfAbsent(sms: RawSms): RawSms?

    /** True when the same text from the same sender is already stored within [window] of this SMS. */
    suspend fun hasTwin(sms: RawSms, window: Duration): Boolean

    suspend fun update(sms: RawSms)

    suspend fun get(id: Long): RawSms?

    /** Every SMS whose text is still kept, oldest first. */
    suspend fun allWithBody(): List<RawSms>

    /** Saved but never parsed, because the app was killed in between. */
    suspend fun unprocessed(): List<RawSms>

    fun observeUnreadable(): Flow<List<RawSms>>

    fun observeForTxn(txnId: Long): Flow<List<RawSms>>

    fun observeLatest(): Flow<RawSms?>

    suspend fun countRecoveredSince(since: Instant): Int

    suspend fun clearBodiesBefore(before: Instant)
}

interface LimitRepository {
    fun observe(): Flow<LimitSettings>

    suspend fun get(): LimitSettings

    suspend fun save(settings: LimitSettings)
}

interface AlertLogRepository {
    /** True when the row is new: the caller may notify. False when this alert already fired. */
    suspend fun insertIfAbsent(record: AlertRecord): Boolean

    suspend fun lastPaceAlert(): AlertRecord?
}

interface SettingsRepository {
    val settings: Flow<AppSettings>

    suspend fun update(transform: (AppSettings) -> AppSettings)
}

interface TransactionRunner {
    /** Runs [block] so that either all of its database writes happen or none do. */
    suspend fun <T> inTransaction(block: suspend () -> T): T
}
