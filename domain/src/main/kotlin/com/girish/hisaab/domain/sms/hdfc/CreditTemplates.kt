package com.girish.hisaab.domain.sms.hdfc

import com.girish.hisaab.domain.model.Channel
import com.girish.hisaab.domain.model.CreditType
import com.girish.hisaab.domain.model.MessageType

private val UPI_CREDIT = rx("""\bvpa\b|\bupi\b|@""")

/** M2 */
internal val UpiCreditTemplate = HdfcTemplate { text ->
    if (text.isMoneyIn && text.has(UPI_CREDIT)) {
        credit(MessageType.UPI_CREDIT, text, Channel.UPI, text.payee(FROM_PAYEE))
    } else {
        null
    }
}

private val NEFT_NAME = rx("""\b(?:neft|imps|rtgs|ach) ?(?:cr|c)?-[a-z0-9 ]+-([^-.]+)""")
private val CREDIT_REASON =
    rx("""\b(?:for|by|from|towards) (?!hdfc|your|a/c)(.+?)(?=\s*(?:\bon \d|\bavl\b|\bref\b|\. |\.$|$))""")

/** M12 */
internal val BankCreditTemplate = HdfcTemplate { text ->
    if (!text.isMoneyIn) return@HdfcTemplate null
    val payee = text.payee(if (NEFT_NAME.containsMatchIn(text.main)) NEFT_NAME else CREDIT_REASON)
    credit(MessageType.BANK_CREDIT, text, Channel.NETBANKING, payee)
}

private val REFUND = rx("""\brefund(?:ed)?\b""")
private val CARD_CREDITED =
    rx("""\b(?:credited|reversed)\b.*\bcredit ?card\b|\bcredit ?card\b.*\b(?:credited|reversed)\b""")
private val REFUND_PAYEE =
    rx("""\b(?:from|by|at) (?!hdfc|your|a/c)(.+?)(?=\s*(?:\bon \d|\bto\b|\bhas\b|\bis\b|\bref\b|\(|\. |\.$|$))""")

/** M6: merchant refunds, including reversals credited to the card. */
internal val RefundTemplate = HdfcTemplate { text ->
    val isRefund = text.isMoneyIn && (text.has(REFUND) || text.has(CARD_CREDITED))
    if (!isRefund) return@HdfcTemplate null
    credit(MessageType.CARD_REFUND, text, text.channel, text.payee(REFUND_PAYEE), CreditType.REFUND)
}
