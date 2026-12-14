package com.girish.hisaab.ui.util

import android.content.res.Configuration
import androidx.compose.ui.tooling.preview.Preview
import com.girish.hisaab.domain.model.Channel
import com.girish.hisaab.domain.model.CreditType
import com.girish.hisaab.domain.model.DebitType
import com.girish.hisaab.domain.model.Direction
import com.girish.hisaab.domain.model.LimitMode
import com.girish.hisaab.domain.model.LimitSetting
import com.girish.hisaab.domain.model.LimitUsage
import com.girish.hisaab.domain.model.Money
import com.girish.hisaab.domain.model.NoteStatus
import com.girish.hisaab.domain.model.PeriodType
import com.girish.hisaab.domain.model.Txn
import com.girish.hisaab.domain.model.TxnWithLinks
import java.time.Instant

/** Every screen is previewed in light and dark (CODING-STANDARDS §6.2). */
@Preview(name = "Light", showBackground = true, backgroundColor = 0xFFFAFAF7)
@Preview(name = "Dark", showBackground = true, backgroundColor = 0xFF0E0E10, uiMode = Configuration.UI_MODE_NIGHT_YES)
annotation class ScreenPreviews

object PreviewData {
    private val at: Instant = Instant.parse("2026-12-12T08:30:00Z")

    val debit = TxnWithLinks(
        Txn(
            id = 1,
            direction = Direction.DEBIT,
            channel = Channel.UPI,
            debitType = DebitType.EXPENSE,
            amount = Money.ofRupees(2000),
            occurredAt = at,
            payeeName = "BARBEQUE NATION",
            note = "dinner",
            noteStatus = NoteStatus.NOTED,
            createdAt = at,
        ),
        returned = Money.ofRupees(1500),
    )
    val needsNote = TxnWithLinks(
        debit.txn.copy(
            id = 2,
            channel = Channel.CREDIT_CARD,
            payeeName = "AMAZON",
            note = null,
            noteStatus = NoteStatus.NEEDS_NOTE,
        ),
    )
    val credit = TxnWithLinks(
        Txn(
            id = 3,
            direction = Direction.CREDIT,
            channel = Channel.UPI,
            creditType = CreditType.MONEY_BACK,
            amount = Money.ofRupees(500),
            occurredAt = at,
            payeeName = "TEST USER",
            createdAt = at,
        ),
    )
    val usage = listOf(
        LimitUsage(LimitSetting(PeriodType.DAY), Money.ofRupees(340)),
        LimitUsage(LimitSetting(PeriodType.WEEK, LimitMode.MANUAL, Money.ofRupees(2000)), Money.ofRupees(2050)),
        LimitUsage(LimitSetting(PeriodType.MONTH, LimitMode.AUTO, Money.ofRupees(8000)), Money.ofRupees(6420)),
    )
}
