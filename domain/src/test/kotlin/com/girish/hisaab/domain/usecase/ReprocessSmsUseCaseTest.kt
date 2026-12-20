package com.girish.hisaab.domain.usecase

import com.girish.hisaab.domain.builders.rupees
import com.girish.hisaab.domain.fakes.TestApp
import com.girish.hisaab.domain.model.Category
import com.girish.hisaab.domain.model.Channel
import com.girish.hisaab.domain.model.Direction
import com.girish.hisaab.domain.model.MessageType
import com.girish.hisaab.domain.model.Outcome
import com.girish.hisaab.domain.sms.BankSmsParser
import com.girish.hisaab.domain.sms.ParseResult
import com.girish.hisaab.domain.sms.ParsedSms
import com.girish.hisaab.domain.sms.ParserRegistry
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test

/** SPEC FR-P5: a better parser fixes old transactions without losing what I added. */
class ReprocessSmsUseCaseTest {
    private object ChangingParser : BankSmsParser {
        var result: ParseResult = ParseResult.Unreadable
        override val senderCores = setOf("HDFCBK")
        override val version = 1

        override fun parse(body: String) = result
    }

    private val app = TestApp(ParserRegistry(listOf(ChangingParser)))

    private fun parsed(amount: Int, direction: Direction = Direction.DEBIT, rrn: String? = null) = ParseResult.Parsed(
        ParsedSms(MessageType.UPI_DEBIT, direction, Channel.UPI, amount.rupees, payeeName = "SHOP", rrn = rrn),
    )

    @Test
    fun unreadableBecomesATxn_withoutPrompting() = runTest {
        ChangingParser.result = ParseResult.Unreadable
        app.receive("paid Rs.10")
        ChangingParser.result = parsed(10)

        assertThat(app.reprocess()).isEqualTo(Outcome.Ok(1))
        assertThat(app.lastTxn.amount).isEqualTo(10.rupees)
        assertThat(app.lastTxn.needsNote).isTrue()
        assertThat(app.prompts.prompted).isEmpty()
    }

    @Test
    fun betterParser_fixesFields_andKeepsTheNote() = runTest {
        ChangingParser.result = parsed(10)
        app.receive("paid Rs.10")
        app.saveDetails(1, "chai", Category.DRINKS)
        ChangingParser.result = parsed(100, rrn = "000000000001")

        app.reprocess()

        assertThat(app.lastTxn.amount).isEqualTo(100.rupees)
        assertThat(app.lastTxn.rrn).isEqualTo("000000000001")
        assertThat(app.lastTxn.note).isEqualTo("chai")
    }

    @Test
    fun wrongDirection_isCorrected() = runTest {
        ChangingParser.result = parsed(10)
        app.receive("paid Rs.10")
        ChangingParser.result = parsed(10, Direction.CREDIT)
        app.reprocess()
        assertThat(app.lastTxn.isCredit).isTrue()
    }

    @Test
    fun handCorrectedAmount_isNotOverwritten() = runTest {
        ChangingParser.result = parsed(10)
        app.receive("paid Rs.10")
        app.edit(1, ManualTxn(Direction.DEBIT, 77.rupees, app.clock.now(), "Me", "note", Category.OTHERS))
        ChangingParser.result = parsed(100)
        app.reprocess()
        assertThat(app.lastTxn.amount).isEqualTo(77.rupees)
        assertThat(app.lastTxn.payeeName).isEqualTo("Me")
    }
}
