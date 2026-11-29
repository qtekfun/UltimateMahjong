// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.format

import com.qtekfun.ultimatemahjong.engine.format.validation.KmahjonggImport
import com.qtekfun.ultimatemahjong.engine.format.validation.KmahjonggImportResult
import com.qtekfun.ultimatemahjong.engine.format.validation.LayoutFileProblem
import com.qtekfun.ultimatemahjong.engine.layout.LayoutProblem
import com.qtekfun.ultimatemahjong.engine.model.Layout
import com.qtekfun.ultimatemahjong.engine.model.Position
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.types.shouldBeInstanceOf
import org.junit.jupiter.api.Test

/** A layout file of [width] by [height] half tiles with one block per layer. */
private fun file(width: Int, height: Int, vararg layers: List<String>) =
    "kmahjongg-layout-v1.1\nw$width\nh$height\nd${layers.size}\n" +
        layers.joinToString("\n") { it.joinToString("\n") }

/** [count] tiles in one row. */
private fun row(count: Int) = listOf("12".repeat(count), "43".repeat(count))

// covers R-EXP-5
class KmahjonggImportTest {
    private fun problem(text: String) =
        KmahjonggImport.read(text).shouldBeInstanceOf<KmahjonggImportResult.Rejected>().problem

    @Test
    fun `a good file gives its layout`() {
        val read = KmahjonggImport.read(file(8, 2, row(4))).shouldBeInstanceOf<KmahjonggImportResult.Success>()

        read.layout.positions shouldBe (0..3).map { Position(it * 2, 0, 0) }
    }

    @Test
    fun `a file that cannot be parsed says why`() {
        problem("not a layout") shouldBe LayoutFileProblem.Unparsable(KmahjonggParseResult.UnknownFormat)
        problem("") shouldBe LayoutFileProblem.Unparsable(KmahjonggParseResult.UnknownFormat)
        problem("kmahjongg-layout-v1.1\nw999999999\nh2\nd1") shouldBe
            LayoutFileProblem.Unparsable(KmahjonggParseResult.InvalidDimension(2))
    }

    @Test
    fun `the tile count must be even and not too large`() {
        problem(file(6, 2, row(3))) shouldBe LayoutFileProblem.Invalid(LayoutProblem.BadTileCount(3))
        problem(file(2, 2, listOf("..", ".."))) shouldBe
            LayoutFileProblem.Invalid(LayoutProblem.BadTileCount(0))
        val layer = (1..2).flatMap { row(100) }
        problem(file(200, 4, layer, layer)) shouldBe LayoutFileProblem.TooManyTiles(400)
    }

    @Test
    fun `a layout that can never be cleared is refused`() {
        // A tile on top of another: only one of the two is ever free.
        problem(file(2, 2, row(1), row(1))) shouldBe LayoutFileProblem.CannotBeDealt
    }

    @Test
    fun `the id depends only on where the tiles lie`() {
        val one = Layout(listOf(Position(0, 0, 0), Position(2, 0, 0)))

        KmahjonggImport.id(one) shouldBe KmahjonggImport.id(Layout(one.positions.reversed()))
        KmahjonggImport.id(one).length shouldBe 16
        KmahjonggImport.id(Layout(listOf(Position(0, 0, 0), Position(4, 0, 0)))) shouldNotBe KmahjonggImport.id(one)
    }
}
