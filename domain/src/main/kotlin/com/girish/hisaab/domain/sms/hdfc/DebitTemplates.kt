package com.girish.hisaab.domain.sms.hdfc

import com.girish.hisaab.domain.model.Channel
import com.girish.hisaab.domain.model.DebitType
import com.girish.hisaab.domain.model.MessageType

/** M1, and any other plain transfer out of the account. */
internal val UpiDebitTemplate = HdfcTemplate { text ->
    if (text.isMoneyOut) debit(MessageType.UPI_DEBIT, text, text.channel, text.payee(TO_PAYEE)) else null
}

private val CARD_SPEND = rx(
    """\b(?:spent|purchase|using|charged|debited|txn of)\b.*\bcard\b|""" +
        """\bcard\b.*\b(?:spent|purchase|used|charged|debited)\b""",
)

/** M3 (debit card) and M5 (credit card). HDFC names the kind either in the text or in "SMS BLOCK CC". */
internal val CardSpendTemplate = HdfcTemplate { text ->
    when {
        !text.has(CARD_SPEND) || text.isMoneyIn -> null

        text.isCreditCard ->
            debit(MessageType.CREDIT_CARD_SPEND, text, Channel.CREDIT_CARD, text.payee(AT_PAYEE))

        else -> debit(MessageType.DEBIT_CARD_SPEND, text, Channel.DEBIT_CARD, text.payee(AT_PAYEE))
    }
}

private val CASH = rx("""\bwithdrawn\b|\batm\b.*\bdebited\b|\bdebited\b.*\batm\b|\bcash withdrawal\b""")

/** M4 */
internal val AtmTemplate = HdfcTemplate { text ->
    if (text.has(CASH)) debit(MessageType.ATM_WITHDRAWAL, text, Channel.ATM, text.payee(AT_PAYEE)) else null
}

private val CARD_BILL = rx(
    """\b(?:to|towards|for) (?:your )?(?:hdfc ?(?:bank)? )?(?:credit ?card|cc)\b|\bcredit ?card (?:bill|payment)\b|""" +
        """\bcc (?:bill|payment)\b""",
)

/** M7: the card spends were already counted, so this never counts (SPEC FR-T3). */
internal val CardBillTemplate = HdfcTemplate { text ->
    if (!text.isMoneyOut || !text.has(CARD_BILL)) return@HdfcTemplate null
    val channel = if (text.rrn != null) Channel.UPI else Channel.NETBANKING
    debit(MessageType.CARD_BILL_PAID, text, channel, text.payee(TO_PAYEE), DebitType.CARD_BILL)
}

private val MANDATE = rx("""\b(?:e-?mandate|mandate|auto-?pay|umrn|umn|nach|ach d|standing instruction)\b""")
private val MANDATE_PAYEE =
    rx(
        """\b(?:towards|to|for) (?!hdfc bank a/c|your a/c|a/c|mandate|upi mandate)(.+?)""" +
            """(?=\s*(?:\bmandate\b|\bumrn\b|\bumn\b|\bon \d|\bref\b|\d{1,2}/\d|\. |\.$|$))""",
    )

/** M11 */
internal val AutoPayTemplate = HdfcTemplate { text ->
    if (text.isMoneyOut && text.has(MANDATE)) {
        debit(MessageType.AUTOPAY, text, Channel.AUTOPAY, text.payee(MANDATE_PAYEE))
    } else {
        null
    }
}
