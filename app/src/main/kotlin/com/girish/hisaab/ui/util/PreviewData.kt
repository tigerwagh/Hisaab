package com.girish.hisaab.ui.util

import android.content.res.Configuration
import androidx.compose.ui.tooling.preview.Preview
import com.girish.hisaab.domain.model.Category
import com.girish.hisaab.domain.model.Channel
import com.girish.hisaab.domain.model.CreditType
import com.girish.hisaab.domain.model.DebitType
import com.girish.hisaab.domain.model.Direction
import com.girish.hisaab.domain.model.Insights
import com.girish.hisaab.domain.model.InsightsRange
import com.girish.hisaab.domain.model.LimitMode
import com.girish.hisaab.domain.model.LimitSetting
import com.girish.hisaab.domain.model.LimitUsage
import com.girish.hisaab.domain.model.Money
import com.girish.hisaab.domain.model.NoteStatus
import com.girish.hisaab.domain.model.PeriodType
import com.girish.hisaab.domain.model.Txn
import com.girish.hisaab.domain.model.TxnWithLinks
import com.girish.hisaab.domain.policy.CategoryBreakdown
import com.girish.hisaab.domain.util.spanOf
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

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
            category = Category.FOOD,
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
            category = null,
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

    private fun spent(id: Long, rupees: Long, payee: String, note: String, category: Category?) = TxnWithLinks(
        debit.txn.copy(id = id, amount = Money.ofRupees(rupees), payeeName = payee, note = note, category = category),
    )

    private val december = InsightsRange.Calendar(PeriodType.MONTH, LocalDate.of(2026, 12, 12))
    private val spentInDecember = listOf(
        spent(10, 12_000, "LANDLORD", "December rent", Category.RENT),
        spent(11, 2_400, "SWIGGY", "biryani", Category.FOOD),
        spent(12, 1_100, "UBER", "airport", Category.TRAVEL),
        spent(13, 850, "BLINKIT", "milk and eggs", Category.GROCERIES),
        spent(14, 640, "PVR", "movie", Category.ENTERTAINMENT),
        spent(15, 320, "THIRD WAVE", "coffee", Category.DRINKS),
        spent(16, 700, "SHOP", "from before categories", null),
    )
    val insights: Insights = CategoryBreakdown.of(spentInDecember).let { categories ->
        Insights(
            range = december,
            span = spanOf(december, ZoneOffset.UTC),
            total = CategoryBreakdown.totalOf(categories),
            previousTotal = Money.ofRupees(16_500),
            categories = categories,
            items = spentInDecember,
        )
    }
}
