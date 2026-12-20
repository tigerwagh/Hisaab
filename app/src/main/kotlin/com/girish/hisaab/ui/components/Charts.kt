package com.girish.hisaab.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.girish.hisaab.domain.model.CategorySpend
import com.girish.hisaab.ui.theme.HisaabTheme
import com.girish.hisaab.ui.theme.Motion
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.sqrt

// Charts are drawn on a Canvas: no chart library, so no new dependency and the theme applies (ARCHITECTURE §3).

private val DONUT_SIZE = 200.dp
private val SHARE_BAR_HEIGHT = 8.dp

/** Ring width as a part of the chart's width. */
private const val RING = 0.16f

/** The tapped slice gets this much thicker. */
private const val PICKED_GROWTH = 1.35f

/** Slices that aren't picked fade to this. */
private const val DIM_ALPHA = 0.3f

/** Degrees of space between two slices. */
private const val GAP_DEGREES = 2f
private const val FULL_CIRCLE = 360f
private const val TOP = -90f
private const val HALF_CIRCLE_DEGREES = 180f

/** How many ring widths in from the edge a tap still counts. */
private const val TAP_BAND = 3

/**
 * Each category's share as a ring, biggest first from the top, clockwise (SPEC FR-I3). Tapping a slice picks it;
 * [content] goes in the middle. [description] is what TalkBack reads: the slices themselves aren't focusable,
 * the list next to the chart is.
 */
@Composable
fun DonutChart(
    shares: List<CategorySpend>,
    picked: Int?,
    onPick: (Int) -> Unit,
    description: String,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val colors = HisaabTheme.colors
    val total = shares.sumOf { it.amount.paise }.toFloat()
    val sweeps = shares.map { if (total > 0f) it.amount.paise / total * FULL_CIRCLE else 0f }
    val grow by animateFloatAsState(if (picked == null) 0f else 1f, tween(Motion.STANDARD_MS), label = "pick")
    Box(
        modifier.size(DONUT_SIZE)
            .semantics { contentDescription = description }
            .pointerInput(sweeps) {
                detectTapGestures { tap -> sliceAt(tap, size.width.toFloat(), sweeps)?.let(onPick) }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.matchParentSize()) {
            val ring = size.minDimension * RING
            val inset = ring * PICKED_GROWTH / 2
            val arcSize = Size(size.width - 2 * inset, size.height - 2 * inset)
            val gap = if (shares.size > 1) GAP_DEGREES else 0f
            var start = TOP
            shares.forEachIndexed { index, share ->
                val isPicked = picked == index
                val alpha = if (picked == null || isPicked) 1f else 1f - (1f - DIM_ALPHA) * grow
                val width = if (isPicked) ring * (1f + (PICKED_GROWTH - 1f) * grow) else ring
                drawArc(
                    color = colors.of(share.category).copy(alpha = alpha),
                    startAngle = start + gap / 2,
                    sweepAngle = (sweeps[index] - gap).coerceAtLeast(0f),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width),
                )
                start += sweeps[index]
            }
        }
        content()
    }
}

/** Which slice a tap on the ring hit, or null for the hole or outside. */
private fun sliceAt(tap: Offset, width: Float, sweeps: List<Float>): Int? {
    val radius = width / 2
    val dx = tap.x - radius
    val dy = tap.y - radius
    val distance = sqrt(dx * dx + dy * dy)
    // Generous on the inside: the ring is thin, and a near miss should still pick the slice.
    if (distance > radius || distance < radius * (1 - TAP_BAND * RING)) return null
    // 0° at the top, growing clockwise, like the slices.
    var angle = (atan2(dy, dx) * HALF_CIRCLE_DEGREES / PI).toFloat() - TOP
    if (angle < 0f) angle += FULL_CIRCLE
    var end = 0f
    sweeps.forEachIndexed { index, sweep ->
        end += sweep
        if (angle < end) return index
    }
    return null
}

/** A category's share as a bar, next to its written amount and percentage so colour is never the only signal. */
@Composable
fun ShareBar(fraction: Float, color: Color, modifier: Modifier = Modifier) {
    val filled by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(Motion.STANDARD_MS), label = "share")
    Box(
        modifier.fillMaxWidth().height(SHARE_BAR_HEIGHT).clip(CircleShape)
            .background(HisaabTheme.colors.outline),
    ) {
        Box(Modifier.fillMaxWidth(filled).fillMaxHeight().clip(CircleShape).background(color))
    }
}
