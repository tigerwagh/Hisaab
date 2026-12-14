package com.girish.hisaab.data.repository

import com.girish.hisaab.data.db.dao.AlertLogDao
import com.girish.hisaab.data.db.dao.LimitDao
import com.girish.hisaab.data.mapper.toDomain
import com.girish.hisaab.data.mapper.toEntity
import com.girish.hisaab.domain.model.AlertRecord
import com.girish.hisaab.domain.model.LimitSetting
import com.girish.hisaab.domain.model.LimitSettings
import com.girish.hisaab.domain.repository.AlertLogRepository
import com.girish.hisaab.domain.repository.LimitRepository
import com.girish.hisaab.domain.time.AppClock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

internal class RoomLimitRepository @Inject constructor(private val dao: LimitDao, private val clock: AppClock) :
    LimitRepository {
    override fun observe(): Flow<LimitSettings> = dao.observe(LimitSetting.SCOPE_ALL).map { it.toDomain() }

    override suspend fun get(): LimitSettings = dao.all(LimitSetting.SCOPE_ALL).toDomain()

    override suspend fun save(settings: LimitSettings) {
        val now = clock.now()
        dao.saveAll(settings.all.map { it.toEntity(now) })
    }
}

internal class RoomAlertLogRepository @Inject constructor(private val dao: AlertLogDao) : AlertLogRepository {
    override suspend fun insertIfAbsent(record: AlertRecord): Boolean = dao.insertIfAbsent(record.toEntity()) > 0

    override suspend fun lastPaceAlert(): AlertRecord? = dao.lastPaceAlert()?.toDomain()
}
