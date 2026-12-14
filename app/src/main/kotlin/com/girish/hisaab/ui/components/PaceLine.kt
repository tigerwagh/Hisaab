package com.girish.hisaab.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.girish.hisaab.R
import com.girish.hisaab.domain.model.PaceForecast
import com.girish.hisaab.domain.util.format
import com.girish.hisaab.ui.theme.HisaabTheme
import com.girish.hisaab.ui.util.shortDate

/** Where this month is heading (SPEC FR-F4). */
@Composable
fun PaceLine(forecast: PaceForecast, modifier: Modifier = Modifier) {
    val text = when (forecast) {
        PaceForecast.AlreadyCrossed -> stringResource(R.string.pace_crossed)

        is PaceForecast.OnTrack -> stringResource(R.string.pace_on_track, forecast.projected.format())

        is PaceForecast.WillCross ->
            stringResource(R.string.pace_will_cross, forecast.dailyPace.format(), shortDate(forecast.crossDate))
    }
    val color = when (forecast) {
        PaceForecast.AlreadyCrossed -> HisaabTheme.colors.danger
        is PaceForecast.OnTrack -> HisaabTheme.colors.textSecondary
        is PaceForecast.WillCross -> HisaabTheme.colors.warning
    }
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(HisaabTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (forecast !is PaceForecast.OnTrack) AppIcon(R.drawable.ic_warning, null, tint = color)
        Text(text, color = color, style = HisaabTheme.type.label)
    }
}
