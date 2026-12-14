package com.girish.hisaab.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.girish.hisaab.domain.model.AlertLevel
import com.girish.hisaab.domain.model.Direction
import com.girish.hisaab.domain.model.Money
import com.girish.hisaab.domain.util.format
import com.girish.hisaab.domain.util.formatSigned
import com.girish.hisaab.ui.theme.HisaabTheme
import com.girish.hisaab.ui.theme.Motion

private val BAR_HEIGHT = 8.dp
private const val FULL = 100f

/** Money in is green with a plus. Money out stays neutral, because red is kept for "over limit". */
@Composable
fun AmountText(
    amount: Money,
    modifier: Modifier = Modifier,
    direction: Direction = Direction.DEBIT,
    style: TextStyle = HisaabTheme.type.bodyStrong,
    isVoid: Boolean = false,
) {
    val isCredit = direction == Direction.CREDIT
    Text(
        text = if (isCredit) amount.formatSigned() else amount.format(),
        modifier = modifier,
        color = when {
            isVoid -> HisaabTheme.colors.textSecondary
            isCredit -> HisaabTheme.colors.credit
            else -> HisaabTheme.colors.textPrimary
        },
        textDecoration = if (isVoid) TextDecoration.LineThrough else null,
        style = style,
        maxLines = 1,
    )
}

/** The big number on Home. It counts up in whole rupees and always ends on the exact amount. */
@Composable
fun HeroAmount(amount: Money, modifier: Modifier = Modifier) {
    val progress by animateFloatAsState(amount.paise.toFloat(), tween(Motion.COUNT_UP_MS), label = "hero")
    val isDone = progress == amount.paise.toFloat()
    val shown = if (isDone) amount else Money.ofRupees(progress.toLong() / Money.PAISE_PER_RUPEE)
    AmountText(shown, modifier, style = HisaabTheme.type.hero)
}

/** Colour follows the alert levels: accent, amber from 80%, red from 100%. */
@Composable
fun limitColor(percent: Int): Color = when {
    percent >= AlertLevel.BREACH.percent -> HisaabTheme.colors.danger
    percent >= AlertLevel.WARN.percent -> HisaabTheme.colors.warning
    else -> HisaabTheme.colors.accent
}

/** Always shown next to a written percentage, so colour is never the only signal (SPEC §8.7). */
@Composable
fun LimitProgressBar(percent: Int, modifier: Modifier = Modifier) {
    val filled by animateFloatAsState(
        (percent / FULL).coerceIn(0f, 1f),
        tween(Motion.STANDARD_MS),
        label = "limit",
    )
    Box(modifier.fillMaxWidth().height(BAR_HEIGHT).clip(CircleShape).background(HisaabTheme.colors.outline)) {
        Box(Modifier.fillMaxWidth(filled).fillMaxHeight().clip(CircleShape).background(limitColor(percent)))
    }
}
