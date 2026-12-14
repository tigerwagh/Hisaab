package com.girish.hisaab.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.girish.hisaab.R
import com.girish.hisaab.domain.model.LimitUsage
import com.girish.hisaab.domain.model.Money
import com.girish.hisaab.domain.model.PaceForecast
import com.girish.hisaab.domain.model.PeriodType
import com.girish.hisaab.domain.model.TxnWithLinks
import com.girish.hisaab.domain.util.format
import com.girish.hisaab.ui.components.AmountText
import com.girish.hisaab.ui.components.AppCard
import com.girish.hisaab.ui.components.AppIconButton
import com.girish.hisaab.ui.components.EmptyState
import com.girish.hisaab.ui.components.HealthBanner
import com.girish.hisaab.ui.components.HeroAmount
import com.girish.hisaab.ui.components.LimitProgressBar
import com.girish.hisaab.ui.components.NeedsNoteBanner
import com.girish.hisaab.ui.components.PaceLine
import com.girish.hisaab.ui.components.QuietButton
import com.girish.hisaab.ui.components.ScreenScaffold
import com.girish.hisaab.ui.components.SectionHeader
import com.girish.hisaab.ui.components.TxnRow
import com.girish.hisaab.ui.theme.HisaabTheme
import com.girish.hisaab.ui.util.PreviewData
import com.girish.hisaab.ui.util.ScreenPreviews
import com.girish.hisaab.ui.util.monthName
import java.time.LocalDate

@Composable
fun HomeScreen(state: HomeUiState, onAction: (HomeAction) -> Unit, modifier: Modifier = Modifier) {
    ScreenScaffold(
        title = if (state.isLoading) "" else monthName(state.today),
        modifier = modifier,
        actions = {
            AppIconButton(
                R.drawable.ic_settings,
                stringResource(R.string.home_settings),
                { onAction(HomeAction.OpenSettings) },
            )
        },
    ) {
        if (state.isLoading) return@ScreenScaffold
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(bottom = HisaabTheme.spacing.xl),
            verticalArrangement = Arrangement.spacedBy(HisaabTheme.spacing.lg),
        ) {
            if (state.isCaptureBlocked) HealthBanner({ onAction(HomeAction.OpenPhoneSetup) })
            state.hero?.let { Hero(it, state.pace, onAction) }
            SmallCards(state, onAction)
            if (state.needsNote > 0) NeedsNoteBanner(state.needsNote, { onAction(HomeAction.OpenNeedsNote) })
            Recent(state.recent, onAction)
        }
    }
}

@Composable
private fun Hero(usage: LimitUsage, pace: PaceForecast?, onAction: (HomeAction) -> Unit) {
    val limit = usage.limit
    val percent = usage.percent
    Column(verticalArrangement = Arrangement.spacedBy(HisaabTheme.spacing.sm)) {
        HeroAmount(usage.spent)
        if (limit == null || percent == null) {
            Text(
                stringResource(R.string.home_no_limit),
                color = HisaabTheme.colors.textSecondary,
                style = HisaabTheme.type.body,
            )
            QuietButton(stringResource(R.string.home_set_limit), { onAction(HomeAction.OpenLimits) })
        } else {
            Text(
                stringResource(usage.setting.period.heroText, limit.format(), percent),
                color = HisaabTheme.colors.textSecondary,
                style = HisaabTheme.type.body,
            )
            LimitProgressBar(percent)
        }
        pace?.let { PaceLine(it) }
    }
}

private val PeriodType.heroText: Int
    get() = when (this) {
        PeriodType.DAY -> R.string.home_of_limit_day
        PeriodType.WEEK -> R.string.home_of_limit_week
        PeriodType.MONTH -> R.string.home_of_limit_month
    }

@Composable
private fun SmallCards(state: HomeUiState, onAction: (HomeAction) -> Unit) {
    Row(
        Modifier.height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(HisaabTheme.spacing.md),
    ) {
        val cards = listOf(R.string.home_today to PeriodType.DAY, R.string.home_week to PeriodType.WEEK)
        cards.forEach { (title, period) ->
            state.usageOf(period)?.let { usage ->
                UsageCard(stringResource(title), usage, Modifier.weight(1f).fillMaxHeight()) {
                    onAction(HomeAction.OpenLimits)
                }
            }
        }
    }
}

@Composable
private fun UsageCard(title: String, usage: LimitUsage, modifier: Modifier, onClick: () -> Unit) {
    val limit = usage.limit
    val percent = usage.percent
    AppCard(modifier, onClick) {
        Text(title, color = HisaabTheme.colors.textSecondary, style = HisaabTheme.type.label)
        AmountText(usage.spent, style = HisaabTheme.type.title)
        if (limit == null || percent == null) {
            Text(
                stringResource(R.string.home_card_no_limit),
                color = HisaabTheme.colors.textSecondary,
                style = HisaabTheme.type.caption,
            )
        } else {
            Text(
                stringResource(R.string.home_card_of, limit.format(), percent),
                color = HisaabTheme.colors.textSecondary,
                style = HisaabTheme.type.caption,
            )
            LimitProgressBar(percent, Modifier.padding(top = HisaabTheme.spacing.sm))
        }
    }
}

@Composable
private fun Recent(recent: List<TxnWithLinks>, onAction: (HomeAction) -> Unit) {
    if (recent.isEmpty()) {
        EmptyState(stringResource(R.string.empty_transactions))
        return
    }
    Column {
        SectionHeader(stringResource(R.string.home_recent))
        recent.forEach { TxnRow(it, { onAction(HomeAction.OpenTxn(it.txn.id)) }) }
    }
}

@ScreenPreviews
@Composable
private fun HomeScreenPreview() = HisaabTheme {
    HomeScreen(
        HomeUiState(
            today = LocalDate.of(2026, 12, 12),
            usage = PreviewData.usage,
            pace = PaceForecast.WillCross(LocalDate.of(2026, 12, 22), Money.ofRupees(320)),
            needsNote = 3,
            recent = listOf(PreviewData.debit, PreviewData.credit, PreviewData.needsNote),
            isLoading = false,
        ),
        {},
    )
}

@ScreenPreviews
@Composable
private fun HomeScreenEmptyPreview() = HisaabTheme {
    HomeScreen(HomeUiState(isLoading = false, isCaptureBlocked = true), {})
}
