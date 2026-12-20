package com.girish.hisaab.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.girish.hisaab.ui.theme.HisaabTheme

private val MIN_TOUCH = 48.dp
private val ICON_SIZE = 24.dp

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = MIN_TOUCH),
        enabled = enabled,
        shape = HisaabTheme.shapes.chip,
    ) { Text(text, style = HisaabTheme.type.bodyStrong) }
}

@Composable
fun QuietButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = HisaabTheme.colors.accent,
) {
    TextButton(onClick = onClick, modifier = modifier.heightIn(min = MIN_TOUCH)) {
        Text(text, color = color, style = HisaabTheme.type.label)
    }
}

/** A 24 dp icon. Pass a null [description] when the text next to it says the same. */
@Composable
fun AppIcon(
    @DrawableRes icon: Int,
    description: String?,
    modifier: Modifier = Modifier,
    tint: Color = HisaabTheme.colors.textSecondary,
) {
    Icon(painterResource(icon), description, modifier.size(ICON_SIZE), tint)
}

@Composable
fun AppIconButton(
    @DrawableRes icon: Int,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    IconButton(onClick = onClick, modifier = modifier.size(MIN_TOUCH), enabled = enabled) {
        AppIcon(icon, description, tint = if (enabled) HisaabTheme.colors.textPrimary else HisaabTheme.colors.outline)
    }
}

/** Flat surface with a hairline border: the app uses no shadows. */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val border = BorderStroke(1.dp, HisaabTheme.colors.outline)
    val body: @Composable () -> Unit = { Column(Modifier.padding(HisaabTheme.spacing.lg), content = content) }
    if (onClick == null) {
        Surface(modifier, HisaabTheme.shapes.card, HisaabTheme.colors.surface, border = border, content = body)
    } else {
        Surface(
            onClick,
            modifier,
            shape = HisaabTheme.shapes.card,
            color = HisaabTheme.colors.surface,
            border = border,
            content = body,
        )
    }
}

@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier.padding(top = HisaabTheme.spacing.xl, bottom = HisaabTheme.spacing.sm).semantics { heading() },
        color = HisaabTheme.colors.textSecondary,
        style = HisaabTheme.type.label,
    )
}

/** A date above the transactions of that day, with the day's total. */
@Composable
fun DayHeader(day: String, total: String, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(top = HisaabTheme.spacing.xl, bottom = HisaabTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            day,
            Modifier.weight(1f).semantics { heading() },
            color = HisaabTheme.colors.textSecondary,
            style = HisaabTheme.type.label,
        )
        Text(total, color = HisaabTheme.colors.textSecondary, style = HisaabTheme.type.label)
    }
}

@Composable
fun EmptyState(text: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(HisaabTheme.spacing.xxxl), contentAlignment = Alignment.Center) {
        Text(
            text,
            textAlign = TextAlign.Center,
            color = HisaabTheme.colors.textSecondary,
            style = HisaabTheme.type.body,
        )
    }
}
