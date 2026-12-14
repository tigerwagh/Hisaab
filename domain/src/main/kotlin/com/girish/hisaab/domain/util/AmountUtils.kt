package com.girish.hisaab.domain.util

import com.girish.hisaab.domain.model.Money

/** Matches "Rs.1,234.50", "Rs 250", "INR 1,00,000.00" and "₹99". Group 1 is the number. */
const val AMOUNT_PATTERN = """(?:rs\.?|inr\.?|₹)\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)"""

private val AMOUNT_REGEX = Regex("""(?<![a-z])$AMOUNT_PATTERN""", RegexOption.IGNORE_CASE)
private const val MAX_RUPEE_DIGITS = 12
private const val PAISE_DIGITS = 2

/** "Paid Rs.1,234.50 to X" → Money(123450); null when there's no amount. */
fun parseAmount(text: String): Money? = AMOUNT_REGEX.find(text)?.let { parsePlainAmount(it.groupValues[1]) }

/** "1,234.5" → Money(123450). Null for anything that isn't a positive number. */
fun parsePlainAmount(number: String): Money? {
    val parts = number.replace(",", "").trim().split('.')
    val rupees = parts[0].ifEmpty { "0" }
    val paise = parts.getOrElse(1) { "" }
    val isValid = parts.size <= 2 && rupees.length <= MAX_RUPEE_DIGITS && paise.length <= PAISE_DIGITS &&
        (rupees + paise).all { it in '0'..'9' }
    if (!isValid) return null
    val total = rupees.toLong() * Money.PAISE_PER_RUPEE + paise.padEnd(PAISE_DIGITS, '0').toLong()
    return Money(total).takeIf { it.isPositive }
}

/** "Spent Rs 40" → true, "Hello" → false */
fun containsAmount(text: String): Boolean = AMOUNT_REGEX.containsMatchIn(text)
