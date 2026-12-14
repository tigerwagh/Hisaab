package com.girish.hisaab.domain.fakes

import com.girish.hisaab.domain.model.AlertKind
import com.girish.hisaab.domain.model.AlertRecord
import com.girish.hisaab.domain.model.AppSettings
import com.girish.hisaab.domain.model.IncomingSms
import com.girish.hisaab.domain.model.LimitSettings
import com.girish.hisaab.domain.model.ParseStatus
import com.girish.hisaab.domain.model.RawSms
import com.girish.hisaab.domain.model.SmsOrigin
import com.girish.hisaab.domain.repository.AlertLogRepository
import com.girish.hisaab.domain.repository.LimitRepository
import com.girish.hisaab.domain.repository.RawSmsRepository
import com.girish.hisaab.domain.repository.SettingsRepository
import com.girish.hisaab.domain.repository.SmsInbox
import com.girish.hisaab.domain.repository.TransactionRunner
import com.girish.hisaab.domain.util.isAllowlisted
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.Duration
import java.time.Instant

class FakeRawSmsRepository : RawSmsRepository {
    val rows = MutableStateFlow<List<RawSms>>(emptyList())

    override suspend fun insertIfAbsent(sms: RawSms): RawSms? {
        if (rows.value.any { it.identityHash == sms.identityHash }) return null
        return sms.copy(id = rows.value.size + 1L).also { new -> rows.update { it + new } }
    }

    override suspend fun hasTwin(sms: RawSms, window: Duration): Boolean = rows.value.any {
        it.senderCore == sms.senderCore && it.body == sms.body &&
            (isClose(it.smscAt, sms.smscAt, window) || isClose(it.receivedAt, sms.receivedAt, window))
    }

    private fun isClose(a: Instant, b: Instant, window: Duration) = Duration.between(a, b).abs() <= window

    override suspend fun update(sms: RawSms) = rows.update { all -> all.map { if (it.id == sms.id) sms else it } }

    override suspend fun get(id: Long): RawSms? = rows.value.find { it.id == id }

    override suspend fun allWithBody(): List<RawSms> = rows.value.filter { it.body != null }

    override suspend fun unprocessed(): List<RawSms> = rows.value.filter { it.parserVersion == 0 }

    override fun observeUnreadable(): Flow<List<RawSms>> =
        rows.map { all -> all.filter { it.parseStatus == ParseStatus.UNREADABLE } }

    override fun observeForTxn(txnId: Long): Flow<List<RawSms>> =
        rows.map { all -> all.filter { it.txnId == txnId } }

    override fun observeLatest(): Flow<RawSms?> = rows.map { all -> all.maxByOrNull { it.receivedAt } }

    override suspend fun countRecoveredSince(since: Instant): Int =
        rows.value.count { it.origin == SmsOrigin.RECONCILE && it.receivedAt >= since }

    override suspend fun clearBodiesBefore(before: Instant) =
        rows.update { all -> all.map { if (it.receivedAt < before) it.copy(body = null) else it } }
}

class FakeLimitRepository : LimitRepository {
    val state = MutableStateFlow(LimitSettings())

    override fun observe(): Flow<LimitSettings> = state

    override suspend fun get(): LimitSettings = state.value

    override suspend fun save(settings: LimitSettings) {
        state.value = settings
    }
}

class FakeAlertLogRepository : AlertLogRepository {
    val rows = mutableListOf<AlertRecord>()

    override suspend fun insertIfAbsent(record: AlertRecord): Boolean {
        val exists = rows.any {
            it.kind == record.kind && it.period == record.period && it.periodStart == record.periodStart &&
                it.threshold == record.threshold && it.forecastDate == record.forecastDate
        }
        if (!exists) rows += record
        return !exists
    }

    override suspend fun lastPaceAlert(): AlertRecord? =
        rows.filter { it.kind == AlertKind.PACE }.maxByOrNull { it.firedAt }
}

class FakeSettingsRepository(initial: AppSettings = AppSettings()) : SettingsRepository {
    val state = MutableStateFlow(initial)
    override val settings: Flow<AppSettings> = state

    override suspend fun update(transform: (AppSettings) -> AppSettings) = state.update(transform)
}

class FakeSmsInbox : SmsInbox {
    val messages = mutableListOf<IncomingSms>()
    var readable = true

    override fun canRead(): Boolean = readable

    override suspend fun read(since: Instant, allowlist: Set<String>, origin: SmsOrigin): List<IncomingSms> =
        messages.filter { it.receivedAt >= since && isAllowlisted(it.sender, allowlist) }
            .map { it.copy(origin = origin) }
            .sortedBy { it.receivedAt }
}

object FakeTransactionRunner : TransactionRunner {
    override suspend fun <T> inTransaction(block: suspend () -> T): T = block()
}
