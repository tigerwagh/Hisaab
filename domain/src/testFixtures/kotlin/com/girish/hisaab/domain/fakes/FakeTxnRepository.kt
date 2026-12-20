package com.girish.hisaab.domain.fakes

import com.girish.hisaab.domain.model.Direction
import com.girish.hisaab.domain.model.LinkedDebit
import com.girish.hisaab.domain.model.Money
import com.girish.hisaab.domain.model.Txn
import com.girish.hisaab.domain.model.TxnStatus
import com.girish.hisaab.domain.model.TxnWithLinks
import com.girish.hisaab.domain.model.total
import com.girish.hisaab.domain.repository.DatedAmount
import com.girish.hisaab.domain.repository.SpendRepository
import com.girish.hisaab.domain.repository.TxnRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.Instant

/** Keeps transactions in memory and follows the same rules as the real database queries. */
class FakeTxnRepository :
    TxnRepository,
    SpendRepository {
    val rows = MutableStateFlow<List<Txn>>(emptyList())
    private var nextId = 1L

    override suspend fun insert(txn: Txn): Txn {
        check(txn.rrn == null || findByRrn(txn.direction, txn.rrn) == null) { "Duplicate RRN" }
        return txn.copy(id = nextId++).also { new -> rows.update { it + new } }
    }

    override suspend fun update(txn: Txn) = rows.update { all -> all.map { if (it.id == txn.id) txn else it } }

    override suspend fun delete(id: Long) = rows.update { all ->
        all.filter { it.id != id }.map { if (it.offsetsTxnId == id) it.copy(offsetsTxnId = null) else it }
    }

    override suspend fun get(id: Long): Txn? = rows.value.find { it.id == id }

    override suspend fun findByRrn(direction: Direction, rrn: String): Txn? =
        rows.value.find { it.direction == direction && it.rrn == rrn }

    override suspend fun debitsSince(since: Instant): List<Txn> =
        rows.value.filter { it.isDebit && it.occurredAt >= since }.sortedBy { it.occurredAt }

    override suspend fun needingNote(): List<Txn> = rows.value.filter { it.needsNote }.sortedBy { it.occurredAt }

    override fun observe(id: Long): Flow<TxnWithLinks?> =
        rows.map { all -> all.find { it.id == id }?.withLinks(all) }

    override fun observeOffsetsOf(debitId: Long): Flow<List<Txn>> =
        rows.map { all -> all.filter { it.offsetsTxnId == debitId } }

    override fun observeNeedingNote(): Flow<List<Txn>> = rows.map { needingNote() }

    override fun observeList(direction: Direction, query: String): Flow<List<TxnWithLinks>> = rows.map { all ->
        all.filter { it.direction == direction && it.matches(query) }
            .sortedByDescending { it.occurredAt }
            .map { it.withLinks(all) }
    }

    override fun observeRecent(limit: Int): Flow<List<TxnWithLinks>> =
        rows.map { all -> all.sortedByDescending { it.occurredAt }.take(limit).map { it.withLinks(all) } }

    override suspend fun all(): List<Txn> = rows.value

    override suspend fun countableSpend(start: Instant, end: Instant): Money =
        observeCountableSpend(start, end).first()

    override fun observeCountableSpend(start: Instant, end: Instant): Flow<Money> =
        observeCountableDebits(start, end).map { debits -> debits.map { it.amount }.total() }

    override fun observeCountableDebits(start: Instant, end: Instant): Flow<List<DatedAmount>> = rows.map { all ->
        all.filter { it.isCountable && it.occurredAt >= start && it.occurredAt < end }
            .map { DatedAmount(it.occurredAt, it.withLinks(all).countable) }
    }

    override fun observeExpenses(start: Instant, end: Instant): Flow<List<TxnWithLinks>> = rows.map { all ->
        all.filter { it.isCountable && it.occurredAt >= start && it.occurredAt < end }
            .sortedByDescending { it.occurredAt }
            .map { it.withLinks(all) }
    }

    private fun Txn.matches(query: String) =
        listOfNotNull(note, payeeName, payeeVpa).any { it.contains(query, ignoreCase = true) } || query.isEmpty()

    private fun Txn.withLinks(all: List<Txn>) = TxnWithLinks(
        txn = this,
        returned = all.filter { it.offsetsTxnId == id && it.status == TxnStatus.SUCCESS }.map { it.amount }.total(),
        linkedDebit = all.find { it.id == offsetsTxnId }?.let {
            LinkedDebit(it.id, it.amount, it.payeeLabel, it.occurredAt)
        },
    )
}
