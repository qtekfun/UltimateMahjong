// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.generate

import com.qtekfun.ultimatemahjong.engine.classicLayouts
import com.qtekfun.ultimatemahjong.engine.model.Layout
import com.qtekfun.ultimatemahjong.engine.model.Position
import com.qtekfun.ultimatemahjong.engine.model.TileSet
import com.qtekfun.ultimatemahjong.engine.rng.Pcg32
import com.qtekfun.ultimatemahjong.engine.rules.TilePair
import com.qtekfun.ultimatemahjong.engine.rules.Topology
import io.kotest.matchers.doubles.shouldBeGreaterThan
import io.kotest.matchers.maps.shouldHaveSize
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlin.math.abs
import org.junit.jupiter.api.Test

private val DEFAULT = RemovalWeights(distanceBias = 0.0, heightBias = 1.0)

// covers R-GAME-3
class RemovalOrderBuilderTest {
    private fun assertLegal(topology: Topology, order: List<TilePair>) {
        val present = TileSet.full(topology.size)
        order.forEach { pair ->
            check(topology.isFree(pair.first, present) && topology.isFree(pair.second, present)) { "illegal $pair" }
            present.remove(pair.first)
            present.remove(pair.second)
        }
        check(present.isEmpty()) { "tiles left: $present" }
    }

    @Test
    fun `every classic layout gets a legal order for 200 seeds`() {
        classicLayouts shouldHaveSize 72
        classicLayouts.values.parallelStream().forEach { layout ->
            val topology = Topology(layout)
            val builder = RemovalOrderBuilder(topology, DEFAULT)
            val seeds = Pcg32(layout.size.toLong())
            repeat(200) {
                val seed = seeds.nextInt().toLong()
                assertLegal(topology, builder.build(Pcg32(seed)).shouldNotBeNull())
            }
        }
    }

    @Test
    fun `the same seed gives the same order`() {
        val builder = RemovalOrderBuilder(Topology(classicLayouts.getValue("turtle")), DEFAULT)

        builder.build(Pcg32(1)) shouldBe builder.build(Pcg32(1))
    }

    @Test
    fun `a layout with no possible order gives null`() {
        val tower = Topology(Layout(listOf(Position(0, 0, 0), Position(0, 0, 1))))

        RemovalOrderBuilder(tower, DEFAULT).build(Pcg32(1)) shouldBe null
    }

    @Test
    fun `distance bias separates the pairs`() {
        // Eight tiles with gaps, so that all are free from the start.
        val topology = Topology(Layout(List(8) { Position(it * 4, 0, 0) }))
        fun meanDistance(bias: Double): Double {
            val builder = RemovalOrderBuilder(topology, RemovalWeights(distanceBias = bias, heightBias = 1.0))
            return (0 until 500).map { seed ->
                val first = builder.build(Pcg32(seed.toLong()))!!.first()
                abs(first.first - first.second).toDouble()
            }.average()
        }

        meanDistance(4.0) shouldBeGreaterThan meanDistance(0.0) + 0.8
    }

    @Test
    fun `height bias takes high tiles first`() {
        // Four separate tiles on the ground and two on top of other tiles.
        val positions = listOf(
            Position(0, 0, 0),
            Position(8, 0, 0),
            Position(16, 0, 0),
            Position(24, 0, 0),
            Position(0, 0, 1),
            Position(8, 0, 1)
        )
        fun highFirst(bias: Double): Double {
            val builder = RemovalOrderBuilder(Topology(Layout(positions)), RemovalWeights(0.0, bias))
            return (0 until 500).count { seed ->
                builder.build(Pcg32(seed.toLong()))!!.first() == TilePair(4, 5)
            } / 500.0
        }

        highFirst(5.0) shouldBeGreaterThan highFirst(0.0) + 0.5
    }
}
