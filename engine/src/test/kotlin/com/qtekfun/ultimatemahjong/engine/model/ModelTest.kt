// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.model

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.property.Arb
import io.kotest.property.PropTestConfig
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.list
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test

// covers R-GAME-8
class ModelTest {
    @Test
    fun `there are 42 faces in 36 match classes`() {
        Face.entries.size shouldBe 42
        Face.entries.map { it.matchClass.index }.distinct() shouldContainExactly (0 until MatchClass.COUNT).toList()
        Face.entries.forEach { Face.fromId(it.id) shouldBe it }
        Face.fromId("X1") shouldBe null
    }

    @Test
    fun `equal faces, any two flowers and any two seasons match`() {
        Face.B3.matches(Face.B3) shouldBe true
        Face.B3.matches(Face.B4) shouldBe false
        Face.B3.matches(Face.D3) shouldBe false
        Face.F1.matches(Face.F4) shouldBe true
        Face.S2.matches(Face.S3) shouldBe true
        Face.F1.matches(Face.S1) shouldBe false
        Face.F1.matchClass shouldBe MatchClass.FLOWER
        Face.S4.matchClass shouldBe MatchClass.SEASON
    }

    @Test
    fun `a board needs one face per position`() {
        val layout = Layout(listOf(Position(0, 0, 0), Position(2, 0, 0)))

        Board(layout, listOf(Face.WE, Face.WE)).size shouldBe 2
        shouldThrow<IllegalArgumentException> { Board(layout, listOf(Face.WE)) }
    }

    @Test
    fun `tile set adds, removes and iterates in ascending order`() {
        val set = TileSet(200)
        listOf(199, 0, 64, 63, 5).forEach { set.add(it) shouldBe true }

        set.add(5) shouldBe false
        set.size shouldBe 5
        set.toList() shouldBe listOf(0, 5, 63, 64, 199)
        set.remove(64) shouldBe true
        set.remove(64) shouldBe false
        (64 in set) shouldBe false
        set.size shouldBe 4
        set.toString() shouldBe "TileSet(0, 5, 63, 199)"
        shouldThrow<IllegalArgumentException> { set.add(200) }
        shouldThrow<IllegalArgumentException> { -1 in set }
        shouldThrow<IllegalArgumentException> { TileSet(-1) }
    }

    @Test
    fun `empty sets are empty`() {
        TileSet(0).toList() shouldBe emptyList()
        TileSet(70).isEmpty() shouldBe true
        shouldThrow<NoSuchElementException> { TileSet(70).iterator().nextInt() }
        TileSet.full(70).toList() shouldBe (0 until 70).toList()
        TileSet.full(70).size shouldBe 70
    }

    @Test
    fun `copies are independent and equality follows the content`() {
        val set = TileSet.full(10)
        val copy = set.copy()
        copy.remove(3)

        set.size shouldBe 10
        copy.size shouldBe 9
        copy shouldNotBe set
        copy.add(3)
        copy shouldBe set
        copy.hashCode() shouldBe set.hashCode()
        TileSet(10) shouldNotBe TileSet(11)
        set.equals("set") shouldBe false
    }

    @Test
    fun `hash is stable`() {
        // Computed independently from SplitMix64; the solver memo and any saved hash rely on it.
        TileSet.full(144).hash64().toULong() shouldBe 0xa75607032c6f7e6buL
        TileSet(144).hash64() shouldNotBe TileSet(143).hash64()
    }

    @Test
    fun `behaves like a sorted set`() = runBlocking<Unit> {
        checkAll(PropTestConfig(seed = 1L), Arb.list(Arb.int(0..143), 0..200)) { values ->
            val set = TileSet(144)
            val model = sortedSetOf<Int>()
            values.forEachIndexed { i, value ->
                if (i % 3 == 2) {
                    set.remove(value) shouldBe model.remove(value)
                } else {
                    set.add(value) shouldBe model.add(value)
                }
            }
            set.toList() shouldBe model.toList()
            set.size shouldBe model.size
        }
    }
}
