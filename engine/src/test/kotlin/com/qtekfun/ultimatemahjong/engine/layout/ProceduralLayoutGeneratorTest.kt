// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.layout

import com.qtekfun.ultimatemahjong.engine.difficulty.DifficultyCurve
import com.qtekfun.ultimatemahjong.engine.generate.RemovalOrderBuilder
import com.qtekfun.ultimatemahjong.engine.generate.RemovalWeights
import com.qtekfun.ultimatemahjong.engine.model.Layout
import com.qtekfun.ultimatemahjong.engine.model.Position
import com.qtekfun.ultimatemahjong.engine.rng.Pcg32
import com.qtekfun.ultimatemahjong.engine.rules.Topology
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldBeSortedWith
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeLessThanOrEqual
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.junit.jupiter.api.Test

class ProceduralLayoutGeneratorTest {
    private fun generate(difficulty: Int, seed: Long, largeBoards: Boolean = false): Layout {
        val params = DifficultyCurve.params(difficulty, largeBoards)
        val spec = LayoutSpec(params.tileCount, params.maxLayers, params.halfOffsets)
        return ProceduralLayoutGenerator.generate(spec, Pcg32(seed))
    }

    private fun check(difficulty: Int, seed: Long, largeBoards: Boolean) {
        val params = DifficultyCurve.params(difficulty, largeBoards)
        val layout = generate(difficulty, seed, largeBoards)

        layout.size shouldBe params.tileCount
        LayoutValidation.check(layout, requireSupport = true) shouldBe null
        layout.positions.maxOf { it.z } + 1 shouldBeLessThanOrEqual params.maxLayers
        layout.positions.minOf { it.x } shouldBe 0
        layout.positions.minOf { it.y } shouldBe 0
        val width = layout.positions.maxOf { it.x }
        layout.positions.map { Position(width - it.x, it.y, it.z) }.toSet() shouldBe layout.positions.toSet()
        layout.positions.shouldBeSortedWith(compareBy({ it.z }, { it.y }, { it.x }))
        RemovalOrderBuilder(Topology(layout), RemovalWeights(params.distanceBias, params.heightBias))
            .build(Pcg32(seed + 1)).shouldNotBeNull()
    }

    @Test
    fun `layouts are valid, symmetric, supported and clearable for difficulties 1 to 200`() {
        (1..200).toList().parallelStream().forEach { d ->
            repeat(3) { check(d, d * 1000L + it, largeBoards = false) }
            check(d, d * 1000L + 7, largeBoards = true)
        }
    }

    @Test
    fun `layer sizes halve, stay even and add up`() {
        ProceduralLayoutGenerator.layerSizes(36, 5) shouldBe listOf(24, 12)
        ProceduralLayoutGenerator.layerSizes(144, 5) shouldBe listOf(80, 38, 18, 8)
        ProceduralLayoutGenerator.layerSizes(144, 1) shouldBe listOf(144)
        ProceduralLayoutGenerator.layerSizes(4, 5) shouldBe listOf(4)
        ProceduralLayoutGenerator.layerSizes(288, 7) shouldBe listOf(152, 74, 36, 18, 8)
        for (n in 2..288 step 2) {
            val sizes = ProceduralLayoutGenerator.layerSizes(n, 7)
            sizes.sum() shouldBe n
            sizes.all { it % 2 == 0 && it > 0 } shouldBe true
            sizes.zipWithNext().all { (lower, upper) -> lower >= upper } shouldBe true
        }
    }

    @Test
    fun `the same seed gives the same layout and other seeds differ`() {
        generate(30, 5) shouldBe generate(30, 5)
        generate(30, 5) shouldNotBe generate(30, 6)
    }

    @Test
    fun `large layouts use their layers and half offsets appear when allowed`() {
        generate(90, 1, largeBoards = true).positions.maxOf { it.z } shouldBeGreaterThan 2
        val offsets = (0L until 20).count { seed -> generate(40, seed).positions.any { it.x % 2 != 0 } }
        offsets shouldBeGreaterThan 10
        (0L until 20).all { seed -> generate(12, seed).positions.all { it.y % 2 == 0 } } shouldBe true
    }

    @Test
    fun `very small and odd shaped requests still work`() {
        listOf(2, 4, 6, 10).forEach {
            ProceduralLayoutGenerator.generate(LayoutSpec(it, 5, halfOffsets = true), Pcg32(1)).size shouldBe it
        }
        // Many layers on few tiles force the shortfall back to the ground.
        ProceduralLayoutGenerator.generate(LayoutSpec(64, 16, halfOffsets = false), Pcg32(2)).size shouldBe 64
        shouldThrow<IllegalArgumentException> {
            ProceduralLayoutGenerator.generate(LayoutSpec(3, 1, halfOffsets = false), Pcg32(1))
        }
    }
}
