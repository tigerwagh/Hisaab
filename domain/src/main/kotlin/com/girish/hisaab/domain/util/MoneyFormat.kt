package com.girish.hisaab.domain.util

import com.girish.hisaab.domain.model.Money
import kotlin.math.abs

private const val LAST_GROUP = 3
private const val OTHER_GROUPS = 2

/** Money(12345600) → "₹1,23,456"; Money(25050) → "₹250.50"; Money(-5000) → "-₹50" */
fun Money.format(): String {
    val sign = if (paise < 0) "-" else ""
    return "$sign₹${formatPlain(abs(paise), grouped = true)}"
}

/** Money(50000) → "+₹500" */
fun Money.formatSigned(): String = if (paise > 0) "+${format()}" else format()

/** Money(123450) → "1234.50", for text fields and export files */
fun Money.toPlainString(): String = (if (paise < 0) "-" else "") + formatPlain(abs(paise), grouped = false)

private fun formatPlain(paise: Long, grouped: Boolean): String {
    val rupees = (paise / Money.PAISE_PER_RUPEE).toString()
    val rest = paise % Money.PAISE_PER_RUPEE
    val whole = if (grouped) rupees.withIndianGrouping() else rupees
    return if (rest == 0L) whole else "$whole.${rest.toString().padStart(2, '0')}"
}

private fun String.withIndianGrouping(): String {
    if (length <= LAST_GROUP) return this
    val head = dropLast(LAST_GROUP).reversed().chunked(OTHER_GROUPS).joinToString(",").reversed()
    return "$head,${takeLast(LAST_GROUP)}"
}
