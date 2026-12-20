package com.girish.hisaab.domain.model

import java.time.Instant
import java.time.LocalDate

/** The days Insights looks at (SPEC FR-I2). */
sealed interface InsightsRange {
    /** The day, week (Mon–Sun) or month around [day]. */
    data class Calendar(val type: PeriodType, val day: LocalDate) : InsightsRange

    /** From [from] up to and including [to]. */
    data class Custom(val from: LocalDate, val to: LocalDate) : InsightsRange
}

/** A range resolved to days and to the moments a query needs: [start] included, [end] not. */
data class DateSpan(val firstDay: LocalDate, val lastDay: LocalDate, val start: Instant, val end: Instant)

/** One category's share of the spend. [category] is null for payments noted before categories existed. */
data class CategorySpend(val category: Category?, val amount: Money, val count: Int, val percent: Int)

/** Everything the Insights screen shows (SPEC FR-I). */
data class Insights(
    val range: InsightsRange,
    val span: DateSpan,
    /** Countable spend in the range: the same number Home and Limits use (SPEC §6). */
    val total: Money,
    /** The same length of time just before, for "↑ 12% vs last week". */
    val previousTotal: Money,
    /** Biggest first. Categories with nothing spent are left out. */
    val categories: List<CategorySpend>,
    /** The counted payments, newest first. */
    val items: List<TxnWithLinks>,
)
