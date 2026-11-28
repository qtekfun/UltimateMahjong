// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.layout

import com.qtekfun.ultimatemahjong.engine.model.Layout
import com.qtekfun.ultimatemahjong.engine.model.Position
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class LayoutValidationTest {
    private fun check(vararg positions: Position, requireSupport: Boolean = true) =
        LayoutValidation.check(Layout(positions.toList()), requireSupport)

    private val origin = Position(0, 0, 0)

    @Test
    fun `a supported pair is valid`() {
        check(origin, Position(1, 1, 1)) shouldBe null
    }

    @Test
    fun `the tile count is even and within limits`() {
        check() shouldBe LayoutProblem.BadTileCount(0)
        check(origin) shouldBe LayoutProblem.BadTileCount(1)
        check(origin, Position(2, 0, 0), Position(4, 0, 0)) shouldBe LayoutProblem.BadTileCount(3)
        val huge = Layout(List(578) { Position(it % 100 * 2, it / 100 * 2, 0) })
        LayoutValidation.check(huge, requireSupport = true) shouldBe LayoutProblem.BadTileCount(578)
    }

    @Test
    fun `coordinates are within range`() {
        listOf(
            Position(-1, 0, 0),
            Position(256, 0, 0),
            Position(0, -1, 0),
            Position(0, 256, 0),
            Position(0, 0, -1),
            Position(0, 0, 16)
        ).forEach { check(origin, it) shouldBe LayoutProblem.OutOfRange(1) }
    }

    @Test
    fun `positions are unique and do not overlap on a layer`() {
        check(origin, origin) shouldBe LayoutProblem.DuplicatePosition(0, 1)
        check(origin, Position(1, 1, 0)) shouldBe LayoutProblem.SameLayerOverlap(0, 1)
    }

    @Test
    fun `support is required only when asked`() {
        val floating = arrayOf(origin, Position(6, 0, 1))

        check(*floating) shouldBe LayoutProblem.Unsupported(1)
        check(*floating, requireSupport = false) shouldBe null
        // A tile two layers up with nothing right below it is unsupported too.
        check(origin, Position(0, 0, 2)) shouldBe LayoutProblem.Unsupported(1)
    }
}
