package com.girish.hisaab.domain.sms

import com.girish.hisaab.domain.util.collapseSpaces

/**
 * Spots messages that must never be stored: OTPs, promotions, balances, money requests and mandate sign-ups.
 * Runs in memory, before anything is written. @see "SPEC FR-P3, message type M13"
 */
object NoiseFilter {
    private val OPTION = RegexOption.IGNORE_CASE
    private val MONEY_MOVED = Regex(
        """\b(debited|credited|spent|paid|sent|withdrawn|received|deposited|deducted|transferred|""" +
            """refunded|reversed|returned|charged)\b""",
        OPTION,
    )
    private val FAILED = Regex("""\b(failed|declined|unsuccessful|not processed)\b""", OPTION)
    private val OTP_WORD = Regex("""\b(otp|one[ -]time password|verification code|cvv)\b""", OPTION)
    private val OTP_CODE = Regex(
        """\b(otp|one[ -]time password|verification code)\b\D{0,25}\b\d{4,8}\b|""" +
            """\b\d{4,8}\b is (the |your )?[\w ]{0,30}\b(otp|one[ -]time password|verification code)\b""",
        OPTION,
    )
    private val REQUEST = Regex("""\b(has requested|requested (money|rs|inr|payment)|collect request)\b""", OPTION)
    private val FUTURE =
        Regex("""\b(will be|to be|shall be|would be) (\w+ )?(debited|deducted|charged|credited|paid)\b""", OPTION)
    private val MANDATE_SETUP = Regex(
        """\b(mandate|auto-?pay)\b.{0,80}""" +
            """\b(registered|created|set ?up|activated|approved|revoked|cancelled|modified)\b|""" +
            """\b(registered|created|set ?up|activated|revoked|cancelled)\b.{0,40}\b(mandate|auto-?pay)\b""",
        OPTION,
    )
    private val ANY_AMOUNT = Regex("""\b(rs\.?|inr|usd|eur|gbp|aed|sgd|thb|aud|cad|jpy)\s*\d|₹\s*\d""", OPTION)
    private val PROMOTION = Regex(
        """\b(offer|cashback|apply now|pre-?approved|eligible|discount|loan|voucher|reward|upgrade|t&c|kyc)\b""",
        OPTION,
    )

    fun isNoise(body: String): Boolean {
        val text = collapseSpaces(body)
        val moneyMoved = hasMoneyMoved(text)
        return when {
            !ANY_AMOUNT.containsMatchIn(text) -> true
            OTP_CODE.containsMatchIn(text) -> true
            FAILED.containsMatchIn(text) -> false
            REQUEST.containsMatchIn(text) || MANDATE_SETUP.containsMatchIn(text) -> true
            FUTURE.containsMatchIn(text) && !hasMoneyMoved(FUTURE.replace(text, "")) -> true
            else -> !moneyMoved && (OTP_WORD.containsMatchIn(text) || PROMOTION.containsMatchIn(text))
        }
    }

    /** True when the text says money has already moved, or tried to (SPEC FR-P4). */
    fun looksFinancial(body: String): Boolean {
        val text = collapseSpaces(body)
        return ANY_AMOUNT.containsMatchIn(text) && (hasMoneyMoved(text) || FAILED.containsMatchIn(text))
    }

    private fun hasMoneyMoved(text: String) = MONEY_MOVED.containsMatchIn(text)
}
