package com.girish.hisaab.data.mapper

import com.girish.hisaab.data.db.entity.AlertLogEntity
import com.girish.hisaab.data.db.entity.LimitSettingEntity
import com.girish.hisaab.domain.model.AlertKind
import com.girish.hisaab.domain.model.AlertRecord
import com.girish.hisaab.domain.model.LimitMode
import com.girish.hisaab.domain.model.LimitSetting
import com.girish.hisaab.domain.model.LimitSettings
import com.girish.hisaab.domain.model.Money
import com.girish.hisaab.domain.model.PeriodType
import java.time.Instant
import java.time.LocalDate

internal fun LimitSetting.toEntity(updatedAt: Instant) =
    LimitSettingEntity(period.name, scope, mode.name, amount?.paise, updatedAt.toEpochMilli())

internal fun List<LimitSettingEntity>.toDomain(): LimitSettings = fold(LimitSettings()) { settings, row ->
    settings.with(
        LimitSetting(
            PeriodType.valueOf(row.period),
            LimitMode.valueOf(row.mode),
            row.amountPaise?.let(::Money),
            row.scope,
        ),
    )
}

internal fun AlertRecord.toEntity() = AlertLogEntity(
    id = 0,
    kind = kind.name,
    period = period.name,
    periodStart = periodStart.toEpochMilli(),
    thresholdPaise = threshold.paise,
    forecastDay = forecastDate?.toEpochDay() ?: 0,
    silent = silent,
    firedAt = firedAt.toEpochMilli(),
)

internal fun AlertLogEntity.toDomain() = AlertRecord(
    kind = AlertKind.valueOf(kind),
    period = PeriodType.valueOf(period),
    periodStart = Instant.ofEpochMilli(periodStart),
    threshold = Money(thresholdPaise),
    firedAt = Instant.ofEpochMilli(firedAt),
    forecastDate = forecastDay.takeIf { it != 0L }?.let(LocalDate::ofEpochDay),
    silent = silent,
)
