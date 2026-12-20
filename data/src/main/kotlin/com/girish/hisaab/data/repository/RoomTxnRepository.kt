package com.girish.hisaab.data.repository

import androidx.room.withTransaction
import com.girish.hisaab.data.db.AppDatabase
import com.girish.hisaab.data.db.dao.TxnDao
import com.girish.hisaab.data.db.entity.TxnEntity
import com.girish.hisaab.data.db.entity.TxnWithLinksRow
import com.girish.hisaab.data.mapper.toDomain
import com.girish.hisaab.data.mapper.toEntity
import com.girish.hisaab.domain.model.Direction
import com.girish.hisaab.domain.model.Money
import com.girish.hisaab.domain.model.Txn
import com.girish.hisaab.domain.model.TxnWithLinks
import com.girish.hisaab.domain.repository.DatedAmount
import com.girish.hisaab.domain.repository.SpendRepository
import com.girish.hisaab.domain.repository.TransactionRunner
import com.girish.hisaab.domain.repository.TxnRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import javax.inject.Inject

// Room runs suspend queries and Flows on its own background threads, so no dispatcher is needed here.

internal class RoomTxnRepository @Inject constructor(private val dao: TxnDao) : TxnRepository {
    override suspend fun insert(txn: Txn): Txn = txn.copy(id = dao.insert(txn.toEntity()))

    override suspend fun update(txn: Txn) = dao.update(txn.toEntity())

    override suspend fun delete(id: Long) = dao.delete(id)

    override suspend fun get(id: Long): Txn? = dao.byId(id)?.toDomain()

    override suspend fun findByRrn(direction: Direction, rrn: String): Txn? =
        dao.byRrn(direction.name, rrn)?.toDomain()

    override suspend fun debitsSince(since: Instant): List<Txn> = dao.debitsSince(since.toEpochMilli()).toTxns()

    override suspend fun needingNote(): List<Txn> = dao.needsNote().toTxns()

    override suspend fun all(): List<Txn> = dao.all().toTxns()

    override fun observe(id: Long): Flow<TxnWithLinks?> = dao.observeById(id).map { it?.toDomain() }

    override fun observeOffsetsOf(debitId: Long): Flow<List<Txn>> = dao.observeOffsetsOf(debitId).map { it.toTxns() }

    override fun observeNeedingNote(): Flow<List<Txn>> = dao.observeNeedsNote().map { it.toTxns() }

    override fun observeList(direction: Direction, query: String): Flow<List<TxnWithLinks>> =
        dao.observeList(direction.name, likePattern(query)).map { it.toItems() }

    override fun observeRecent(limit: Int): Flow<List<TxnWithLinks>> = dao.observeRecent(limit).map { it.toItems() }

    private fun List<TxnEntity>.toTxns() = map { it.toDomain() }

    private fun List<TxnWithLinksRow>.toItems() = map { it.toDomain() }

    /** "50%" → "%50\%%", so typed symbols are matched literally */
    private fun likePattern(query: String): String {
        if (query.isEmpty()) return "%"
        return "%${query.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")}%"
    }
}

internal class RoomSpendRepository @Inject constructor(private val dao: TxnDao) : SpendRepository {
    override suspend fun countableSpend(start: Instant, end: Instant): Money =
        Money(dao.countableSpend(start.toEpochMilli(), end.toEpochMilli()))

    override fun observeCountableSpend(start: Instant, end: Instant): Flow<Money> =
        dao.observeCountableSpend(start.toEpochMilli(), end.toEpochMilli()).map(::Money)

    override fun observeCountableDebits(start: Instant, end: Instant): Flow<List<DatedAmount>> =
        dao.observeCountableDebits(start.toEpochMilli(), end.toEpochMilli()).map { rows -> rows.map { it.toDomain() } }

    override fun observeExpenses(start: Instant, end: Instant): Flow<List<TxnWithLinks>> =
        dao.observeExpenses(start.toEpochMilli(), end.toEpochMilli()).map { rows -> rows.map { it.toDomain() } }
}

internal class RoomTransactionRunner @Inject constructor(private val database: AppDatabase) : TransactionRunner {
    override suspend fun <T> inTransaction(block: suspend () -> T): T = database.withTransaction { block() }
}
