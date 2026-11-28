// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.generate

import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.engine.model.MatchClass
import com.qtekfun.ultimatemahjong.engine.rng.Pcg32
import com.qtekfun.ultimatemahjong.engine.rng.shuffle
import com.qtekfun.ultimatemahjong.engine.rules.TilePair
import io.kotest.matchers.doubles.shouldBeGreaterThan
import io.kotest.matchers.doubles.shouldBeLessThan
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

// covers R-GAME-8
class FaceAssignerTest {
    private fun order(tiles: Int) = List(tiles / 2) { TilePair(it * 2, it * 2 + 1) }

    private fun assign(tiles: Int, similarity: Double = 0.0, spread: Double = 0.5, seed: Long = 1) =
        FaceAssigner.assign(order(tiles), FaceWeights(similarity, spread), Pcg32(seed))

    @Test
    fun `faces are consistent for every board size`() {
        for (tiles in 2..288 step 2) {
            for (seed in 0L until 3) {
                val faces = assign(tiles, similarity = seed / 2.0, seed = seed)

                faces.size shouldBe tiles
                order(tiles).forEach { faces[it.first].matches(faces[it.second]) shouldBe true }
                val perClass = faces.groupingBy { it.matchClass }.eachCount()
                val sets = if (tiles <= 144) 1 else 2
                perClass.values.all { it % 2 == 0 && it <= 4 * sets } shouldBe true
                // All groups but at most one are complete.
                perClass.size shouldBe minOf((tiles + 3) / 4, MatchClass.COUNT)
                faces.filter { it.isFlower || it.isSeason }.groupingBy { it }.eachCount()
                    .values.all { it <= sets } shouldBe true
            }
        }
    }

    @Test
    fun `a full set is the classic set`() {
        val counts = assign(144).groupingBy { it }.eachCount()

        Face.entries.forEach { counts[it] shouldBe if (it.isFlower || it.isSeason) 1 else 4 }
    }

    @Test
    fun `without similarity the groups are as distinct as possible`() {
        FaceGroups.choose(9, similarity = 0.0, Pcg32(1)) shouldBe listOf(
            Face.D1, Face.B1, Face.C1, Face.WE, Face.DR, Face.F1, Face.S1, Face.D2, Face.B2
        ).map { it.matchClass }
    }

    @Test
    fun `with full similarity the groups run along a suit`() {
        val groups = FaceGroups.choose(12, similarity = 1.0, Pcg32(1))

        groups.take(9) shouldBe (Face.D1.ordinal..Face.D9.ordinal).map { MatchClass(it) }
        groups.drop(9) shouldBe listOf(Face.B1, Face.B2, Face.B3).map { it.matchClass }
        FaceGroups.choose(72, similarity = 1.0, Pcg32(1)).groupingBy { it }.eachCount().values.toSet() shouldBe setOf(2)
    }

    @Test
    fun `similarity brings more neighbouring faces`() {
        fun neighbours(similarity: Double) = (0 until 200).map { seed ->
            val classes = assign(48, similarity = similarity, seed = seed.toLong())
                .filter { it.ordinal <= Face.C9.ordinal }
                .map { it.ordinal }
                .toSet()
            classes.count { it % 9 != 8 && it + 1 in classes }.toDouble()
        }.average()

        neighbours(1.0) shouldBeGreaterThan neighbours(0.5) + 1.0
        neighbours(0.5) shouldBeGreaterThan neighbours(0.0) + 1.0
    }

    @Test
    fun `token spread separates the two pairs of a face`() {
        fun meanGap(spread: Double) = (0 until 200).map { seed ->
            val faces = assign(144, spread = spread, seed = seed.toLong())
            order(144).withIndex().groupBy { faces[it.value.first].matchClass }
                .values.map { steps -> (steps[1].index - steps[0].index).toDouble() }
                .average()
        }.average()

        meanGap(0.0) shouldBeLessThan 3.0
        meanGap(0.9) shouldBeGreaterThan meanGap(0.4) + 4.0
        meanGap(0.4) shouldBeGreaterThan meanGap(0.0) + 4.0
    }

    @Test
    fun `the same seed gives the same faces`() {
        assign(144, similarity = 0.5, seed = 9) shouldBe assign(144, similarity = 0.5, seed = 9)
    }

    @Test
    fun `shuffle keeps the items`() {
        val items = MutableList(20) { it }
        Pcg32(3).shuffle(items)

        items.sorted() shouldBe List(20) { it }
        (items == List(20) { it }) shouldBe false
    }
}
