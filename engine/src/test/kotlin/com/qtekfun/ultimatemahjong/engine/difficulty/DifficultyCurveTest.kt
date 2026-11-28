// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.difficulty

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

// covers R-MODE-6 R-MODE-7
class DifficultyCurveTest {
    @Test
    fun `the first level is small and plain`() {
        DifficultyCurve.params(1) shouldBe DifficultyParams(
            tileCount = 36,
            maxLayers = 1,
            similarity = 0.0,
            distanceBias = 0.0,
            heightBias = 1.0,
            tokenSpread = 0.1 + 1 / 60.0,
            halfOffsets = false,
            candidates = 4,
            playouts = 66,
            targetScore = DifficultyCurve.params(1).targetScore
        )
        DifficultyCurve.params(1).targetScore shouldBe (4.0 * kotlin.math.ln(1.2) plusOrMinus 1e-12)
        shouldThrow<IllegalArgumentException> { DifficultyCurve.params(0) }
    }

    @Test
    fun `parameters follow the table and saturate`() {
        val d20 = DifficultyCurve.params(20)
        d20.tileCount shouldBe 144
        d20.maxLayers shouldBe 5
        d20.similarity shouldBe 0.25
        d20.distanceBias shouldBe 0.5
        d20.halfOffsets shouldBe true
        d20.candidates shouldBe 14

        val huge = DifficultyCurve.params(Int.MAX_VALUE)
        huge.tileCount shouldBe 144
        huge.maxLayers shouldBe 5
        huge.similarity shouldBe 1.0
        huge.distanceBias shouldBe 1.5
        huge.tokenSpread shouldBe 0.9
        huge.candidates shouldBe 96
        huge.playouts shouldBe 256
    }

    @Test
    fun `large boards grow past 144 tiles only when asked`() {
        DifficultyCurve.params(29, largeBoards = true).tileCount shouldBe 144
        DifficultyCurve.params(40, largeBoards = true).tileCount shouldBe 184
        DifficultyCurve.params(500, largeBoards = true).tileCount shouldBe 288
        DifficultyCurve.params(59, largeBoards = true).maxLayers shouldBe 5
        DifficultyCurve.params(90, largeBoards = true).maxLayers shouldBe 6
        DifficultyCurve.params(500, largeBoards = true).maxLayers shouldBe 7
        DifficultyCurve.params(500).tileCount shouldBe 144
    }

    @Test
    fun `tile counts are multiples of four and the target rises`() {
        var previous = 0.0
        for (d in 1..400) {
            DifficultyCurve.params(d).tileCount % 4 shouldBe 0
            DifficultyCurve.params(d, largeBoards = true).tileCount % 4 shouldBe 0
            val target = DifficultyCurve.params(d).targetScore
            (target > previous) shouldBe true
            previous = target
        }
    }
}
