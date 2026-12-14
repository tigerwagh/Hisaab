package com.girish.hisaab.data.repository

import com.girish.hisaab.data.db.dao.RawSmsDao
import com.girish.hisaab.data.mapper.toDomain
import com.girish.hisaab.data.mapper.toEntity
import com.girish.hisaab.domain.model.RawSms
import com.girish.hisaab.domain.repository.RawSmsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

internal class RoomRawSmsRepository @Inject constructor(private val dao: RawSmsDao) : RawSmsRepository {
    override suspend fun insertIfAbsent(sms: RawSms): RawSms? =
        dao.insertIfAbsent(sms.toEntity()).takeIf { it > 0 }?.let { sms.copy(id = it) }

    override suspend fun hasTwin(sms: RawSms, window: Duration): Boolean = dao.hasTwin(
        sms.senderCore,
        sms.body.orEmpty(),
        sms.smscAt.toEpochMilli(),
        sms.receivedAt.toEpochMilli(),
        window.toMillis(),
    )

    override suspend fun update(sms: RawSms) = dao.update(sms.toEntity())

    override suspend fun get(id: Long): RawSms? = dao.byId(id)?.toDomain()

    override suspend fun allWithBody(): List<RawSms> = dao.allWithBody().map { it.toDomain() }

    override suspend fun unprocessed(): List<RawSms> = dao.unprocessed().map { it.toDomain() }

    override fun observeUnreadable(): Flow<List<RawSms>> =
        dao.observeUnreadable().map { rows -> rows.map { it.toDomain() } }

    override fun observeForTxn(txnId: Long): Flow<List<RawSms>> =
        dao.observeForTxn(txnId).map { rows -> rows.map { it.toDomain() } }

    override fun observeLatest(): Flow<RawSms?> = dao.observeLatest().map { it?.toDomain() }

    override suspend fun countRecoveredSince(since: Instant): Int = dao.countRecoveredSince(since.toEpochMilli())

    override suspend fun clearBodiesBefore(before: Instant) = dao.clearBodiesBefore(before.toEpochMilli())
}
