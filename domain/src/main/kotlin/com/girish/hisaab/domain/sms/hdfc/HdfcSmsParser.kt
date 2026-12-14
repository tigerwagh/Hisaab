package com.girish.hisaab.domain.sms.hdfc

import com.girish.hisaab.domain.sms.BankSmsParser
import com.girish.hisaab.domain.sms.NoiseFilter
import com.girish.hisaab.domain.sms.ParseResult

/**
 * Reads HDFC Bank SMS. The first template that fits wins, so the most specific ones come first.
 *
 * NOT YET VERIFIED against real messages (OPEN-QUESTIONS P1): the templates look for key words rather than
 * exact sentences, and anything they can't read becomes a "Couldn't read" item instead of being lost.
 */
object HdfcSmsParser : BankSmsParser {
    override val senderCores = setOf("HDFCBK", "HDFCK")
    override val version = 1

    private val templates: List<HdfcTemplate> = listOf(
        CardPaymentReceivedTemplate,
        RefundTemplate,
        ReversalTemplate,
        FailedTemplate,
        CardBillTemplate,
        AutoPayTemplate,
        AtmTemplate,
        CardSpendTemplate,
        UpiDebitTemplate,
        UpiCreditTemplate,
        BankCreditTemplate,
    )

    override fun parse(body: String): ParseResult {
        val text = HdfcText(body)
        val parsed = templates.firstNotNullOfOrNull { it.read(text) }
        return when {
            parsed != null -> ParseResult.Parsed(parsed)
            NoiseFilter.looksFinancial(body) -> ParseResult.Unreadable
            else -> ParseResult.NotTransaction
        }
    }
}
