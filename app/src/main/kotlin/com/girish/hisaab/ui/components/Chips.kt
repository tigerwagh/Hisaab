package com.girish.hisaab.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.girish.hisaab.R
import com.girish.hisaab.domain.model.Category
import com.girish.hisaab.domain.model.LimitMode
import com.girish.hisaab.ui.theme.HisaabTheme
import com.girish.hisaab.ui.util.label

private const val TINT_ALPHA = 0.12f

/** A small label such as "Refund" or "Pending". */
@Composable
fun TypeChip(text: String, modifier: Modifier = Modifier, color: Color = HisaabTheme.colors.textSecondary) {
    Surface(modifier, HisaabTheme.shapes.chip, color.copy(alpha = TINT_ALPHA)) {
        Text(
            text,
            Modifier.padding(horizontal = HisaabTheme.spacing.sm, vertical = HisaabTheme.spacing.xs),
            color = color,
            style = HisaabTheme.type.caption,
        )
    }
}

@Composable
fun ModeBadge(mode: LimitMode, modifier: Modifier = Modifier) = TypeChip(
    stringResource(mode.label),
    modifier,
    if (mode == LimitMode.MANUAL) HisaabTheme.colors.accent else HisaabTheme.colors.textSecondary,
)

data class ChoiceOption<T>(val value: T, val label: String)

/** Pick one of a few options. Wraps onto more lines when the text is large. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> ChoiceChips(
    options: List<ChoiceOption<T>>,
    selected: T?,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(HisaabTheme.spacing.sm)) {
        options.forEach { option ->
            FilterChip(
                selected = option.value == selected,
                onClick = { onSelect(option.value) },
                label = { Text(option.label, style = HisaabTheme.type.label) },
                shape = HisaabTheme.shapes.chip,
            )
        }
    }
}

/** The categories, each with its chart colour (SPEC FR-K3). One tap picks one; all fit without scrolling. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryChips(
    selected: Category?,
    onSelect: (Category) -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null,
) {
    Column(modifier) {
        Text(
            stringResource(R.string.category_question),
            color = HisaabTheme.colors.textSecondary,
            style = HisaabTheme.type.label,
        )
        FlowRow(
            Modifier.padding(top = HisaabTheme.spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(HisaabTheme.spacing.sm),
        ) {
            Category.entries.forEach { category ->
                FilterChip(
                    selected = category == selected,
                    onClick = { onSelect(category) },
                    label = { Text(stringResource(category.label), style = HisaabTheme.type.label) },
                    leadingIcon = { CategoryDot(category) },
                    shape = HisaabTheme.shapes.chip,
                )
            }
        }
        if (error != null) Text(error, color = HisaabTheme.colors.danger, style = HisaabTheme.type.caption)
    }
}

/** The colour that stands for a category in every chart and list. */
@Composable
fun CategoryDot(category: Category?, modifier: Modifier = Modifier) {
    Box(modifier.size(DOT_SIZE).background(HisaabTheme.colors.of(category), CircleShape))
}

private val DOT_SIZE = 10.dp
