// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.format

import com.qtekfun.ultimatemahjong.engine.format.KmahjonggParseResult.InconsistentQuarter
import com.qtekfun.ultimatemahjong.engine.format.KmahjonggParseResult.InvalidDimension
import com.qtekfun.ultimatemahjong.engine.format.KmahjonggParseResult.MissingDimension
import com.qtekfun.ultimatemahjong.engine.format.KmahjonggParseResult.StrayQuarter
import com.qtekfun.ultimatemahjong.engine.format.KmahjonggParseResult.Success
import com.qtekfun.ultimatemahjong.engine.format.KmahjonggParseResult.UnknownFormat
import com.qtekfun.ultimatemahjong.engine.format.KmahjonggParseResult.WrongGridSize
import com.qtekfun.ultimatemahjong.engine.model.Position
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import java.io.File
import org.junit.jupiter.api.Test

// covers R-EXP-5
class KmahjonggLayoutParserTest {
    private fun layout(vararg rows: String, width: Int = 4, height: Int = 2, depth: Int = 1) =
        (listOf("kmahjongg-layout-v1.1", "w$width", "h$height", "d$depth") + rows).joinToString("\n")

    private fun parse(text: String) = KmahjonggLayoutParser.parse(text)

    private fun fixture(name: String) = File(javaClass.getResource("/kmahjongg/$name.layout")!!.toURI()).readText()

    @Test
    fun `reads tiles in layer, row and column order`() {
        val text = layout("1212", "4343", "# upper layer", ".12.", ".43.", depth = 2)

        parse(text) shouldBe Success(listOf(Position(0, 0, 0), Position(2, 0, 0), Position(1, 0, 1)))
    }

    @Test
    fun `accepts a byte order mark, Windows line ends, blank lines and other filler characters`() {
        val text = "\uFEFF" + layout("12 x", "", "43--").replace("\n", "\r\n") + "\r\n"

        parse(text) shouldBe Success(listOf(Position(0, 0, 0)))
    }

    @Test
    fun `version 1_0 uses the fixed grid size`() {
        val rows = List(16 * 5) { ".".repeat(32) }.toMutableList()
        rows[0] = "12".padEnd(32, '.')
        rows[1] = "43".padEnd(32, '.')

        parse((listOf("kmahjongg-layout-v1.0") + rows).joinToString("\n")) shouldBe Success(listOf(Position(0, 0, 0)))
    }

    @Test
    fun `rejects an unknown format`() {
        parse("") shouldBe UnknownFormat
        parse("kmahjongg-layout-v2.0") shouldBe UnknownFormat
    }

    @Test
    fun `rejects bad or missing dimensions`() {
        parse("kmahjongg-layout-v1.1\nwide") shouldBe InvalidDimension(2)
        parse("kmahjongg-layout-v1.1\nw0") shouldBe InvalidDimension(2)
        parse("kmahjongg-layout-v1.1\nw257") shouldBe InvalidDimension(2)
        parse("kmahjongg-layout-v1.1\nw4\nh2\nd17") shouldBe InvalidDimension(4)
        parse("kmahjongg-layout-v1.1\nh2\nd1") shouldBe MissingDimension
        parse("kmahjongg-layout-v1.1\nw4\nd1") shouldBe MissingDimension
        parse("kmahjongg-layout-v1.1\nw4\nh2") shouldBe MissingDimension
    }

    @Test
    fun `rejects a grid of the wrong size`() {
        parse(layout("1212", "434")) shouldBe WrongGridSize(expected = 8, actual = 7)
    }

    @Test
    fun `reports a wrong quarter with its line and column`() {
        parse(layout("12..", "32..")) shouldBe InconsistentQuarter(line = 6, column = 1, expected = '4', found = '3')
        parse(layout("1...", "43..")) shouldBe InconsistentQuarter(line = 5, column = 2, expected = '2', found = '.')
    }

    @Test
    fun `reports a tile that sticks out of the grid`() {
        parse(layout("...1", "...4")) shouldBe InconsistentQuarter(line = 5, column = 4, expected = '2', found = null)
        parse(layout("....", "12..")) shouldBe InconsistentQuarter(line = 6, column = 1, expected = '4', found = null)
    }

    @Test
    fun `reports tiles that overlap on a layer`() {
        // The second row starts a tile on quarters already used by the first one.
        val text = layout("12..", "4312", "..43", width = 4, height = 3)

        parse(text) shouldBe Success(listOf(Position(0, 0, 0), Position(2, 1, 0)))
        parse(layout("12", "13", "43", width = 2, height = 3)) shouldBe
            InconsistentQuarter(line = 6, column = 1, expected = '4', found = '1')
    }

    @Test
    fun `reports a quarter that belongs to no tile`() {
        parse(layout("..3.", "....")) shouldBe StrayQuarter(line = 5, column = 3, found = '3')
    }

    @Test
    fun `parses every bundled KMahjongg layout except the two with known typos`() {
        val directory = File(javaClass.getResource("/kmahjongg")!!.toURI())
        val results = directory.listFiles { file -> file.extension == "layout" }!!
            .sortedBy { it.name }
            .associate { it.nameWithoutExtension to parse(it.readText()) }

        results.size shouldBe 72
        results.filterValues { it !is Success }.keys.toList() shouldBe listOf("castle", "crab")
        results.values.filterIsInstance<Success>().forEach { (it.positions.size % 2) shouldBe 0 }
    }

    @Test
    fun `reads the turtle layout`() {
        val result = parse(fixture("default")).shouldBeInstanceOf<Success>()

        result.positions shouldHaveSize 144
        result.positions.maxOf { it.z } shouldBe 4
    }

    @Test
    fun `locates the typo in the castle layout`() {
        parse(fixture("castle")) shouldBe InconsistentQuarter(line = 45, column = 16, expected = '4', found = '3')
    }
}
