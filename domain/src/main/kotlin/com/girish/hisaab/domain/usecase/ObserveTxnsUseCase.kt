package com.girish.hisaab.domain.usecase

import com.girish.hisaab.domain.constants.OffsetConstants
import com.girish.hisaab.domain.model.Direction
import com.girish.hisaab.domain.model.RawSms
import com.girish.hisaab.domain.model.Txn
import com.girish.hisaab.domain.model.TxnStatus
import com.girish.hisaab.domain.model.TxnWithLinks
import com.girish.hisaab.domain.policy.OffsetMatcher
import com.girish.hisaab.domain.repository.RawSmsRepository
import com.girish.hisaab.domain.repository.TxnRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.Duration
import javax.inject.Inject

class ObserveTxnListUseCase @Inject constructor(private val txns: TxnRepository) {
    operator fun invoke(direction: Direction, query: String = ""): Flow<List<TxnWithLinks>> =
        txns.observeList(direction, query.trim())
}

class ObserveRecentTxnsUseCase @Inject constructor(private val txns: TxnRepository) {
    operator fun invoke(limit: Int): Flow<List<TxnWithLinks>> = txns.observeRecent(limit)
}

data class TxnDetail(val item: TxnWithLinks, val offsets: List<Txn>, val sms: List<RawSms>)

class ObserveTxnDetailUseCase @Inject constructor(
    private val txns: TxnRepository,
    private val rawSms: RawSmsRepository,
) {
    operator fun invoke(txnId: Long): Flow<TxnDetail?> =
        combine(txns.observe(txnId), txns.observeOffsetsOf(txnId), rawSms.observeForTxn(txnId)) { item, offsets, sms ->
            item?.let { TxnDetail(it, offsets, sms) }
        }
}

/** Everything waiting for me: transactions without a note and SMS the app couldn't read (SPEC FR-U2). */
data class NeedsNote(val txns: List<Txn> = emptyList(), val unreadable: List<RawSms> = emptyList()) {
    val count: Int get() = txns.size + unreadable.size
}

class ObserveNeedsNoteUseCase @Inject constructor(
    private val txns: TxnRepository,
    private val rawSms: RawSmsRepository,
) {
    operator fun invoke(): Flow<NeedsNote> =
        combine(txns.observeNeedingNote(), rawSms.observeUnreadable(), ::NeedsNote)
}

class GetRawSmsUseCase @Inject constructor(private val rawSms: RawSmsRepository) {
    suspend operator fun invoke(id: Long): RawSms? = rawSms.get(id)
}

/** The debits a credit could be paying back, most likely first (SPEC FR-O4). */
class FindOffsetCandidatesUseCase @Inject constructor(private val txns: TxnRepository) {
    suspend operator fun invoke(credit: Txn): List<Txn> {
        val since = credit.occurredAt.minus(Duration.ofDays(OffsetConstants.LOOKBACK_DAYS))
        val debits = txns.debitsSince(since).filter { it.status != TxnStatus.FAILED }
        return OffsetMatcher.rank(credit, debits)
    }
}
