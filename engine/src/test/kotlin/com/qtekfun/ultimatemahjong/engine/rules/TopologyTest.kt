// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.rules

import com.qtekfun.ultimatemahjong.engine.format.KmahjonggLayoutParser
import com.qtekfun.ultimatemahjong.engine.format.KmahjonggParseResult
import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.engine.model.Layout
import com.qtekfun.ultimatemahjong.engine.model.Position
import com.qtekfun.ultimatemahjong.engine.model.TileSet
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

/** Computed with an independent implementation of design §3.2. */
private val TURTLE_FREE = listOf(
    Position(3, 0, 0), Position(25, 0, 0), Position(7, 2, 0), Position(21, 2, 0),
    Position(5, 4, 0), Position(23, 4, 0), Position(1, 7, 0), Position(29, 7, 0),
    Position(5, 10, 0), Position(23, 10, 0), Position(7, 12, 0), Position(21, 12, 0),
    Position(3, 14, 0), Position(25, 14, 0), Position(9, 2, 1), Position(19, 2, 1),
    Position(9, 4, 1), Position(19, 4, 1), Position(9, 6, 1), Position(19, 6, 1),
    Position(9, 8, 1), Position(19, 8, 1), Position(9, 10, 1), Position(19, 10, 1),
    Position(9, 12, 1), Position(19, 12, 1), Position(11, 4, 2), Position(17, 4, 2),
    Position(11, 6, 2), Position(17, 6, 2), Position(11, 8, 2), Position(17, 8, 2),
    Position(11, 10, 2), Position(17, 10, 2), Position(14, 7, 4)
)

// covers R-GAME-1
class TopologyTest {
    private fun topology(vararg positions: Position) = Topology(Layout(positions.toList()))

    private fun at(x: Int, y: Int = 0, z: Int = 0) = Position(x, y, z)

    private fun Topology.free() = freeTiles(TileSet.full(size))

    @Test
    fun `only the ends of a row are free`() {
        val row = topology(at(0), at(2), at(4), at(6))

        row.free() shouldBe listOf(0, 3)
        val present = TileSet.full(4).apply { remove(0) }
        row.freeTiles(present) shouldBe listOf(1, 3)
        row.isFree(0, present) shouldBe false
    }

    @Test
    fun `a neighbour offset by half a tile blocks a side, a gap does not`() {
        topology(at(0, 1), at(2, 0), at(2, 2), at(4, 1)).left(3).toList() shouldBe listOf(1, 2)
        topology(at(0, 1), at(2, 0), at(4, 1)).free() shouldBe listOf(0, 2)
        topology(at(0), at(2, 2), at(4)).free() shouldBe listOf(0, 1, 2)
        topology(at(0), at(3), at(6)).free() shouldBe listOf(0, 1, 2)
    }

    @Test
    fun `only the top of a stack is free`() {
        val stack = topology(at(0, z = 0), at(0, z = 1), at(0, z = 2))

        stack.free() shouldBe listOf(2)
        stack.above(0).toList() shouldBe listOf(1, 2)
        topology(at(0), at(2)).right(0).toList() shouldBe listOf(1)
    }

    @Test
    fun `a half offset peak covers all four tiles below`() {
        val peak = topology(at(0, 0), at(2, 0), at(0, 2), at(2, 2), at(1, 1, 1))

        peak.free() shouldBe listOf(4)
        val present = TileSet.full(5).apply { remove(4) }
        peak.freeTiles(present) shouldBe listOf(0, 1, 2, 3)
    }

    @Test
    fun `any higher layer covers, not only the next one`() {
        // The top tile rests on the middle one and overlaps the bottom one, which nothing at layer 1 touches.
        val stairs = topology(at(0, z = 0), at(2, z = 1), at(1, z = 2))

        stairs.above(0).toList() shouldBe listOf(2)
        stairs.free() shouldBe listOf(2)
    }

    @Test
    fun `a tile above that only touches an edge does not cover`() {
        topology(at(0), at(2, 0, 1)).free() shouldBe listOf(0, 1)
        topology(at(0), at(0, 2, 1)).free() shouldBe listOf(0, 1)
    }

    @Test
    fun `free tiles of the turtle`() {
        val text = javaClass.getResource("/kmahjongg/default.layout")!!.readText()
        val layout = Layout((KmahjonggLayoutParser.parse(text) as KmahjonggParseResult.Success).positions)

        val free = Topology(layout).free().map { layout.positions[it] }

        free shouldBe TURTLE_FREE
    }

    @Test
    fun `pairs are free tiles with matching faces, in order`() {
        val row = topology(at(0), at(4), at(8), at(12), at(16), at(20))
        val faces = listOf(Face.F1, Face.B1, Face.F2, Face.B1, Face.B1, Face.D1)

        row.matchablePairs(faces, TileSet.full(6)) shouldBe
            listOf(TilePair(0, 2), TilePair(1, 3), TilePair(1, 4), TilePair(3, 4))
        topology(at(0), at(2), at(4)).matchablePairs(listOf(Face.B1, Face.B1, Face.D1), TileSet.full(3)) shouldBe
            emptyList()
    }

    @Test
    fun `a pair is ordered`() {
        TilePair.of(5, 2) shouldBe TilePair(2, 5)
        TilePair.of(2, 5).second shouldBe 5
        shouldThrow<IllegalArgumentException> { TilePair(3, 3) }
    }
}
