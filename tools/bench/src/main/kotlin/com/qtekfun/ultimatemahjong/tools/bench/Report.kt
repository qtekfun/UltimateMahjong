// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.tools.bench

import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

private const val WINDOW = 10
private const val TOLERANCE = 0.15
private const val SPARKS = "▁▂▃▄▅▆▇█"
private const val P95 = 0.95
private const val PERCENT = 100
private const val MEDIAN = 0.5
private const val MILLION = 1_000_000.0
private const val FINE = 4

/** All samples of one difficulty. */
data class Summary(val difficulty: Int, val records: List<LevelRecord>) {
    val meanScore = records.map { it.score }.average()
    val minScore = records.minOf { it.score }
    val maxScore = records.maxOf { it.score }
}

fun summarise(records: List<LevelRecord>): List<Summary> =
    records.groupBy { it.difficulty }.toSortedMap().map { Summary(it.key, it.value) }

/**
 * Design §6.6: the mean score over windows of ten difficulties must not fall more than the tolerance below any earlier
 * window. Returns a description of each window that does.
 */
fun regressions(summaries: List<Summary>): List<String> {
    var highest = Double.NEGATIVE_INFINITY
    return summaries.windowed(minOf(WINDOW, summaries.size.coerceAtLeast(1))).mapNotNull { window ->
        val mean = window.map { it.meanScore }.average()
        val fell = mean < highest - TOLERANCE
        highest = maxOf(highest, mean)
        if (!fell) {
            null
        } else {
            "d ${window.first().difficulty}-${window.last().difficulty}: ${number(mean)} after ${number(highest)}"
        }
    }
}

fun csv(records: List<LevelRecord>): String = buildString {
    appendLine(
        "difficulty,sample,tiles,layers,score,target,successRate,branching,operations,millis,hintSolved,hintMillis"
    )
    records.forEach {
        appendLine(
            listOf(
                it.difficulty,
                it.sample,
                it.tiles,
                it.layers,
                number(it.score),
                number(it.target),
                number(it.successRate, FINE),
                number(it.branching),
                it.operations,
                number(it.millis, 1),
                it.hintSolved,
                number(it.hintMillis, 1)
            ).joinToString(",")
        )
    }
}

fun markdown(
    summaries: List<Summary>,
    records: List<LevelRecord>,
    solver: SolverSpeed,
    regressions: List<String>
): String = buildString {
    appendLine("# Difficulty bench")
    appendLine()
    appendLine(
        "${records.size} levels, difficulties ${summaries.first().difficulty} to ${summaries.last().difficulty}."
    )
    appendLine()
    appendLine("Mean score by difficulty: `${sparkline(summaries.map { it.meanScore })}`")
    appendLine()
    val verdict = if (regressions.isEmpty()) "passed" else "FAILED: ${regressions.joinToString("; ")}"
    appendLine("Monotonicity (windows of $WINDOW, tolerance $TOLERANCE): $verdict.")
    appendLine()
    appendLine("## Timing on this machine")
    appendLine()
    appendLine("| | median | p95 | max |")
    appendLine("|---|---|---|---|")
    appendLine(timingRow("Generation (ms)", records.map { it.millis }))
    appendLine(timingRow("Hint solve from the start (ms)", records.map { it.hintMillis }))
    appendLine()
    val solved = records.count { it.hintSolved } * PERCENT / records.size
    appendLine("Solved within the hint budget: $solved %. Solver speed: ${solver.nodesPerSecond} nodes/s")
    appendLine("(${solver.nodes} nodes in ${number(solver.millis, 0)} ms).")
    appendLine()
    appendLine("## By difficulty")
    appendLine()
    appendLine("| d | tiles | layers | target | mean | min | max | success | branching | Mops | ms |")
    appendLine("|---|---|---|---|---|---|---|---|---|---|---|")
    summaries.forEach { appendLine(row(it)) }
}

private fun row(summary: Summary): String {
    val records = summary.records
    return listOf(
        summary.difficulty,
        records.first().tiles,
        number(records.map { it.layers.toDouble() }.average(), 1),
        number(records.first().target),
        number(summary.meanScore),
        number(summary.minScore),
        number(summary.maxScore),
        number(records.map { it.successRate }.average(), FINE),
        number(records.map { it.branching }.average(), 1),
        number(records.map { it.operations.toDouble() }.average() / MILLION, 2),
        number(records.map { it.millis }.average(), 0)
    ).joinToString(" | ", "| ", " |")
}

private fun timingRow(label: String, values: List<Double>): String {
    val sorted = values.sorted()
    fun at(fraction: Double) = sorted[(ceil(sorted.size * fraction).toInt() - 1).coerceIn(sorted.indices)]
    return "| $label | ${number(at(MEDIAN), 1)} | ${number(at(P95), 1)} | ${number(sorted.last(), 1)} |"
}

fun sparkline(values: List<Double>): String {
    val low = values.min()
    val span = values.max() - low
    return values.joinToString("") {
        val level = if (span == 0.0) 0 else ((it - low) / span * SPARKS.lastIndex).roundToInt()
        SPARKS[level].toString()
    }
}

private fun number(value: Double, decimals: Int = 2): String = String.format(Locale.ROOT, "%.${decimals}f", value)
