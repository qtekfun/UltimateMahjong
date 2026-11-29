// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.qtekfun.ultimatemahjong.R
import com.qtekfun.ultimatemahjong.data.SolvedPoint
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.roundToInt

internal const val CHART_TAG = "chart"

private val HEIGHT = 180.dp
private val LINE = 2.dp
private val GRID = 1.dp
private val DOT = 4.dp
private val RING = 2.dp
private val LABEL_GAP = 8.dp

/** With more points than this, only the latest and the chosen one are marked. */
private const val MARKED_POINTS = 30
private const val MIDDLE = 0.5f

/**
 * The values at the bottom and top of the chart: whole numbers around [values], never below zero, an even distance
 * apart so that the middle line is a whole number too.
 */
internal fun axisRange(values: List<Int>): IntRange {
    val low = values.min()
    val high = values.max()
    val bottom = if (low == high) maxOf(0, low - 1) else low
    val top = maxOf(high, bottom + 2)
    return bottom..(top + (top - bottom) % 2)
}

/** The index of the point nearest to [x] when [count] points are spread evenly from [left] to [right]. */
internal fun nearestPoint(x: Float, left: Float, right: Float, count: Int): Int = if (count < 2 || right <= left) {
    0
} else {
    ((x - left) / (right - left) * (count - 1)).roundToInt().coerceIn(0, count - 1)
}

private data class ChartColors(val line: Color, val grid: Color, val surface: Color)

/** Where the points go: between the labels at the left and the edge at the right. */
private fun Density.plotSides(labels: List<Pair<Int, TextLayoutResult>>, width: Float) =
    (labels.maxOf { it.second.size.width } + (LABEL_GAP + DOT).toPx()) to width - (DOT + RING).toPx()

/**
 * The difficulty of the solved levels over time, one point per level, oldest on the left. There is one series, so it
 * needs no legend. Tapping reads a point; screen readers get a summary, and the history lists every level.
 */
@Composable
internal fun DifficultyChart(points: List<SolvedPoint>, modifier: Modifier = Modifier) {
    val locale = LocalConfiguration.current.locales[0]
    val dates = remember(locale) {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).withZone(ZoneId.systemDefault())
    }
    fun date(point: SolvedPoint) = dates.format(Instant.ofEpochMilli(point.solvedAt))

    var chosen by remember(points) { mutableStateOf<Int?>(null) }
    val values = points.map { it.difficulty }
    val range = axisRange(values)
    val description = stringResource(
        R.string.stats_chart_description,
        points.size,
        date(points.first()),
        date(points.last()),
        values.min(),
        values.max(),
        values.last()
    )
    val colors = ChartColors(
        line = MaterialTheme.colorScheme.primary,
        grid = MaterialTheme.colorScheme.outlineVariant,
        surface = MaterialTheme.colorScheme.surfaceContainer
    )
    val labelStyle = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val measurer = rememberTextMeasurer()
    val labels = listOf(range.first, (range.first + range.last) / 2, range.last)
        .map { it to measurer.measure("$it", labelStyle) }

    Column(modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Canvas(
            Modifier.fillMaxWidth().height(HEIGHT)
                .testTag(CHART_TAG)
                .semantics { contentDescription = description }
                .pointerInput(points) {
                    detectTapGestures {
                        val (left, right) = plotSides(labels, size.width.toFloat())
                        chosen = nearestPoint(it.x, left, right, points.size)
                    }
                }
        ) {
            drawChart(values, range, labels, chosen, colors)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(date(points.first()), style = labelStyle)
            if (points.size > 1) Text(date(points.last()), style = labelStyle)
        }
        val read = chosen?.let(points::getOrNull)
        Text(
            read?.let { stringResource(R.string.stats_chart_point, date(it), it.difficulty) }
                ?: pluralStringResource(R.plurals.stats_chart_caption, points.size, points.size),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun DrawScope.drawChart(
    values: List<Int>,
    range: IntRange,
    labels: List<Pair<Int, TextLayoutResult>>,
    chosen: Int?,
    colors: ChartColors
) {
    val (left, right) = plotSides(labels, size.width)
    val top = labels.first().second.size.height / 2f
    val bottom = size.height - top

    fun y(value: Int) = bottom - (value - range.first).toFloat() / (range.last - range.first) * (bottom - top)

    fun at(index: Int): Offset {
        // A single point sits in the middle.
        val part = if (values.size < 2) MIDDLE else index.toFloat() / (values.size - 1)
        return Offset(left + part * (right - left), y(values[index]))
    }

    labels.forEach { (value, text) ->
        drawLine(colors.grid, Offset(left - DOT.toPx(), y(value)), Offset(size.width, y(value)), GRID.toPx())
        drawText(text, topLeft = Offset(0f, y(value) - text.size.height / 2f))
    }
    val line = Path()
    values.indices.forEach {
        val point = at(it)
        if (it == 0) line.moveTo(point.x, point.y) else line.lineTo(point.x, point.y)
    }
    drawPath(line, colors.line, style = Stroke(LINE.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    if (chosen != null && chosen in values.indices) {
        drawLine(colors.line, Offset(at(chosen).x, top), Offset(at(chosen).x, bottom), GRID.toPx())
    }
    values.indices
        .filter { values.size <= MARKED_POINTS || it == values.lastIndex || it == chosen }
        .forEach {
            // A ring of the background keeps marks apart where they crowd.
            drawCircle(colors.surface, (DOT + RING).toPx(), at(it))
            drawCircle(colors.line, DOT.toPx(), at(it))
        }
}
