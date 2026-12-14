package com.girish.hisaab.domain.sms.hdfc

import com.girish.hisaab.domain.model.Channel
import com.girish.hisaab.domain.model.Money
import com.girish.hisaab.domain.model.TxnStatus
import com.girish.hisaab.domain.sms.SmsDate
import com.girish.hisaab.domain.util.AMOUNT_PATTERN
import com.girish.hisaab.domain.util.cleanPayee
import com.girish.hisaab.domain.util.collapseSpaces
import com.girish.hisaab.domain.util.normaliseVpa
import com.girish.hisaab.domain.util.parseAmount

internal fun rx(pattern: String) = Regex(pattern, RegexOption.IGNORE_CASE)

/** One HDFC SMS on a single line, plus readers for the fields that look the same in every message type. */
internal class HdfcText(body: String) {
    val full: String = collapseSpaces(body)

    /** The message without its "Not you? Call…" footer, which contains misleading words and numbers. */
    val main: String = FOOTER.split(full, limit = 2).first()

    /** The first amount that isn't a balance or a card limit. */
    val amount: Money? by lazy { parseAmount(BALANCE.replace(main, " ")) }
    val last4: String? by lazy { LAST4.find(main)?.groupValues?.get(1) }
    val rrn: String? by lazy { RRN.find(main)?.groupValues?.get(1) }
    val date: SmsDate? by lazy { HdfcDates.find(main) }
    val status: TxnStatus get() = if (has(PENDING)) TxnStatus.PENDING else TxnStatus.SUCCESS
    val isCreditCard: Boolean get() = has(CREDIT_CARD)

    /** The first word that says money left or arrived decides the direction. */
    val isMoneyOut: Boolean
        get() {
            val out = MONEY_OUT.find(main)?.range?.first ?: return false
            val incoming = MONEY_IN.find(main)?.range?.first ?: return true
            return out < incoming
        }
    val isMoneyIn: Boolean get() = !isMoneyOut && MONEY_IN.containsMatchIn(main)

    val channel: Channel
        get() = when {
            isCreditCard -> Channel.CREDIT_CARD
            has(CARD) -> Channel.DEBIT_CARD
            has(UPI) || rrn != null -> Channel.UPI
            has(NETBANKING) -> Channel.NETBANKING
            else -> Channel.OTHER
        }

    fun has(regex: Regex): Boolean = regex.containsMatchIn(full)

    /** Reads group 1 of [regex] as a payee: "VPA x@y" gives a UPI ID, anything else a name. */
    fun payee(regex: Regex): Payee {
        val raw = regex.find(main)?.groupValues?.get(1).orEmpty()
        val vpa = VPA.find(raw)?.value ?: VPA.find(main)?.value
        val name = cleanPayee(VPA_LABEL.replace(VPA.replace(raw, " "), " "))
        return Payee(name, vpa?.let(::normaliseVpa))
    }

    data class Payee(val name: String?, val vpa: String?)

    companion object {
        private val FOOTER = rx("""\s*[.(]?\s*\bnot (?:you|u)\b|\s*\bif not (?:done )?by you\b|\s*\bcall 1800""")
        private val BALANCE =
            rx("""\b(?:avl|avbl|avail|available|bal|balance|limit|lmt)\b[^0-9₹]{0,25}$AMOUNT_PATTERN""")
        private val LAST4 =
            rx("""(?:a/c|acct|account|card)(?: no\.?| number| ending(?: with| in)?)*[ :.]*[x*]*(\d{4})\b""")
        private val RRN = rx("""\b(?:ref(?:erence)?(?: ?no\.?| ?number| ?id)?|upi|rrn|utr|imps)[ .:#/-]*(\d{12})\b""")
        private val VPA = rx("""[a-z0-9][a-z0-9._-]*@[a-z][a-z0-9]+""")
        private val VPA_LABEL = rx("""\bvpa\b""")
        private val PENDING = rx("""\b(?:pending|under process|being processed|in process)\b""")
        private val CREDIT_CARD = rx("""\bcredit ?card\b|\bcc\b""")
        private val CARD = rx("""\bcard\b""")
        private val UPI = rx("""\b(?:upi|vpa)\b|@""")
        private val NETBANKING = rx("""\b(?:neft|imps|rtgs|net ?banking|billpay|a/c|account)\b""")
        private val MONEY_OUT = rx("""\b(?:debited|sent|paid|spent|withdrawn|deducted|transferred|charged)\b""")
        private val MONEY_IN = rx("""\b(?:credited|received|deposited|refunded|reversed|returned)\b""")
    }
}
