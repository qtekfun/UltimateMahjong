// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.tools.bench

import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import org.junit.jupiter.api.Test

class BenchTest {
    private fun record(difficulty: Int, score: Double) = LevelRecord(
        difficulty = difficulty,
        sample = 0,
        tiles = 36,
        layers = 1,
        score = score,
        target = 1.0,
        successRate = 0.5,
        branching = 2.0,
        operations = 1000,
        millis = 3.0,
        hintSolved = true,
        hintMillis = 0.5
    )

    private fun series(vararg scores: Double) = summarise(scores.mapIndexed { i, score -> record(i + 1, score) })

    @Test
    fun `a rising or slightly noisy curve passes`() {
        regressions(series(*DoubleArray(30) { it * 0.1 })) shouldBe emptyList()
        regressions(series(*DoubleArray(30) { if (it % 2 == 0) 5.0 else 4.9 })) shouldBe emptyList()
    }

    @Test
    fun `a lasting fall is reported, also when it is gradual`() {
        regressions(series(*DoubleArray(40) { if (it < 20) 5.0 else 4.0 })).isNotEmpty() shouldBe true
        // Each step is within the tolerance, the sum is not.
        regressions(series(*DoubleArray(40) { 5.0 - it * 0.05 })).isNotEmpty() shouldBe true
        regressions(series(1.0, 2.0)) shouldBe emptyList()
    }

    @Test
    fun `the report holds one row per difficulty and per level`() {
        val levels = measureLevels(1..2, samples = 2)
        val summaries = summarise(levels)
        val text = markdown(summaries, levels, measureSolver(), emptyList())

        levels shouldHaveSize 4
        csv(levels).trim().lines() shouldHaveSize 5
        summaries shouldHaveSize 2
        text shouldContain "Monotonicity (windows of 10, tolerance 0.15): passed."
        text shouldContain "| 2 | 44 |"
        sparkline(listOf(1.0, 1.0)) shouldBe "▁▁"
        sparkline(listOf(0.0, 7.0)) shouldBe "▁█"
        markdown(summaries, levels, SolverSpeed(0, 0.0), listOf("x")) shouldContain "FAILED: x"
    }
}
