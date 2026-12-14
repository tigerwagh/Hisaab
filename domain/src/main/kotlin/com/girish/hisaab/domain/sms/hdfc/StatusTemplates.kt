package com.girish.hisaab.domain.sms.hdfc

import com.girish.hisaab.domain.model.Channel
import com.girish.hisaab.domain.model.CreditType
import com.girish.hisaab.domain.model.MessageType
import com.girish.hisaab.domain.model.TxnStatus

private val REVERSED = rx("""(?<!will be )(?<!to be )\b(?:reversed|returned|credited back)\b""")
private val REVERSAL_PAYEE =
    rx(
        """\b(?:to|for|at) (?!hdfc|your|a/c|failed|upi)(.+?)""" +
            """(?=\s*(?:\bon \d|\bref\b|\(|\bhas\b|\bis\b|\bwas\b|\. |\.$|$))""",
    )

/** M10: the bank gives back a debit that didn't go through. */
internal val ReversalTemplate = HdfcTemplate { text ->
    if (!text.has(REVERSED)) return@HdfcTemplate null
    credit(MessageType.REVERSAL, text, text.channel, text.payee(REVERSAL_PAYEE), CreditType.REVERSAL)
}

private val FAILED = rx("""\b(?:failed|declined|unsuccessful|not processed)\b""")
private val FAILED_PAYEE =
    rx(
        """\b(?:to|at) (?!hdfc|your|a/c)(.+?)""" +
            """(?=\s*(?:\bon (?:\d|hdfc|your)|\bref\b|\(|\bhas\b|\bis\b|\bwas\b|\bfailed\b|\bdeclined\b|\. |\.$|$))""",
    )

/** M9 */
internal val FailedTemplate = HdfcTemplate { text ->
    if (!text.has(FAILED)) return@HdfcTemplate null
    debit(MessageType.PAYMENT_FAILED, text, text.channel, text.payee(FAILED_PAYEE), status = TxnStatus.FAILED)
}

private val CARD_PAYMENT = rx("""\bpayment\b.*\b(?:received|credited)\b.*\bcard\b""")
private val REFUND_WORD = rx("""\brefund""")
private val NO_PAYEE = HdfcText.Payee(null, null)

/** M8: the card side of a bill payment. Information only. */
internal val CardPaymentReceivedTemplate = HdfcTemplate { text ->
    if (!text.has(CARD_PAYMENT) || text.has(REFUND_WORD)) return@HdfcTemplate null
    credit(MessageType.CARD_PAYMENT_RECEIVED, text, Channel.CREDIT_CARD, NO_PAYEE)
}
