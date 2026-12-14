package com.girish.hisaab.domain.model

import java.time.Instant
import java.time.LocalDate

enum class PeriodType { DAY, WEEK, MONTH }

/** See SPEC FR-L1–L5 and ARCHITECTURE ADR-004. */
enum class LimitMode { MANUAL, AUTO, OFF, OPEN }

data class LimitSetting(
    val period: PeriodType,
    val mode: LimitMode = LimitMode.OPEN,
    val amount: Money? = null,
    val scope: String = SCOPE_ALL,
) {
    /** The ceiling in force, or null when there is none. */
    val effective: Money? get() = amount.takeIf { mode == LimitMode.MANUAL || mode == LimitMode.AUTO }

    companion object {
        /** The only scope in Phase 1. Release 2 adds per-group scopes (SPEC FR-L13). */
        const val SCOPE_ALL = "ALL"
    }
}

data class LimitSettings(
    val day: LimitSetting = LimitSetting(PeriodType.DAY),
    val week: LimitSetting = LimitSetting(PeriodType.WEEK),
    val month: LimitSetting = LimitSetting(PeriodType.MONTH),
) {
    val all: List<LimitSetting> get() = listOf(day, week, month)

    operator fun get(period: PeriodType): LimitSetting = when (period) {
        PeriodType.DAY -> day
        PeriodType.WEEK -> week
        PeriodType.MONTH -> month
    }

    fun with(setting: LimitSetting): LimitSettings = when (setting.period) {
        PeriodType.DAY -> copy(day = setting)
        PeriodType.WEEK -> copy(week = setting)
        PeriodType.MONTH -> copy(month = setting)
    }
}

/** A concrete day, week or month: from [start] up to but not including [end]. */
data class Period(val type: PeriodType, val firstDay: LocalDate, val start: Instant, val end: Instant) {
    operator fun contains(instant: Instant): Boolean = instant >= start && instant < end
}

enum class AlertLevel(val percent: Int, val kind: AlertKind) {
    WARN(80, AlertKind.LIMIT_WARN),
    BREACH(100, AlertKind.LIMIT_BREACH),
}

enum class AlertKind { LIMIT_WARN, LIMIT_BREACH, PACE }

/** One row of the alert log: what makes "at most once" true (SPEC FR-L8). */
data class AlertRecord(
    val kind: AlertKind,
    val period: PeriodType,
    val periodStart: Instant,
    val threshold: Money,
    val firedAt: Instant,
    val forecastDate: LocalDate? = null,
    val silent: Boolean = false,
)

/** How much of one limit is used in one period. */
data class LimitUsage(val setting: LimitSetting, val spent: Money) {
    val limit: Money? get() = setting.effective
    val percent: Int? get() = limit?.let(spent::asPercentOf)

    /** How far past the limit spending is, or null when it isn't. */
    val overshoot: Money? get() = limit?.let { spent - it }?.takeIf { it >= Money.ZERO }
}
