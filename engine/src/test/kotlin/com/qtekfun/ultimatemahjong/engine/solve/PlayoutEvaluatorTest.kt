// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.solve

import com.qtekfun.ultimatemahjong.engine.difficulty.Hardness
import com.qtekfun.ultimatemahjong.engine.generate.LevelGenerator
import com.qtekfun.ultimatemahjong.engine.generate.LevelRequest
import com.qtekfun.ultimatemahjong.engine.model.Board
import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.engine.model.Layout
import com.qtekfun.ultimatemahjong.engine.model.Position
import com.qtekfun.ultimatemahjong.engine.model.TileSet
import com.qtekfun.ultimatemahjong.engine.rng.Pcg32
import com.qtekfun.ultimatemahjong.engine.rules.TilePair
import com.qtekfun.ultimatemahjong.engine.rules.Topology
import com.qtekfun.ultimatemahjong.engine.rules.matchablePairs
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.doubles.shouldBeLessThan
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

internal fun board(vararg tiles: Pair<Position, Face>) = Board(Layout(tiles.map { it.first }), tiles.map { it.second })

/** A stack of two and two single tiles, all alike: taking the two singles first leaves only the stack. */
internal val TRAP = board(
    Position(0, 0, 0) to Face.B1,
    Position(0, 0, 1) to Face.B1,
    Position(6, 0, 0) to Face.B1,
    Position(12, 0, 0) to Face.B1
)

class PlayoutEvaluatorTest {
    @Test
    fun `a flat row of pairs is always won`() {
        val row = board(*Array(8) { Position(it * 2, 0, 0) to listOf(Face.B1, Face.D1, Face.D1, Face.B1)[it % 4] })
        val flat = board(*Array(8) { Position(it * 4, 0, 0) to Face.entries[it / 2] })

        PlayoutEvaluator(flat).evaluate(50, Pcg32(1)) shouldBe PlayoutStats(50, 50, 2.5, steps = 200)
        PlayoutEvaluator(row).evaluate(50, Pcg32(1)).wins shouldBe 50
        Hardness.measure(flat, 64, similarity = 0.0, Pcg32(1)).successRate shouldBe (64.5 / 65)
    }

    @Test
    fun `a trap board is sometimes lost by the random player only`() {
        val evaluator = PlayoutEvaluator(TRAP)
        val rng = Pcg32(2)

        (0 until 300).count { evaluator.play(careful = false, rng) } shouldBeInRange 170..230
        (0 until 300).all { evaluator.play(careful = true, rng) } shouldBe true
        val stats = evaluator.evaluate(600, rng)
        stats.wins shouldBeInRange 470..530
        Hardness.measure(TRAP, 64, similarity = 0.0, Pcg32(3)).successRate shouldBeLessThan 1.0
    }

    @Test
    fun `a board that cannot be cleared is never won`() {
        val dead = board(Position(0, 0, 0) to Face.B1, Position(0, 0, 1) to Face.B1)

        PlayoutEvaluator(dead).evaluate(10, Pcg32(1)) shouldBe PlayoutStats(0, 10, 0.0, steps = 0)
        shouldThrow<IllegalArgumentException> { PlayoutEvaluator(dead).evaluate(0, Pcg32(1)) }
    }

    @Test
    fun `the score adds size and similarity`() {
        val flat = board(*Array(8) { Position(it * 4, 0, 0) to Face.entries[it / 2] })
        val plain = Hardness.measure(flat, 31, similarity = 0.0, Pcg32(1))

        plain.score shouldBe (-log2(31.5 / 32) + 0.5 * log2(8 / 36.0) plusOrMinus 1e-12)
        Hardness.measure(flat, 31, similarity = 0.7, Pcg32(1)).score shouldBe (plain.score + 0.7 plusOrMinus 1e-12)
    }

    private fun log2(value: Double) = kotlin.math.log2(value)

    @Test
    fun `the incremental free set agrees with the rules`() {
        val board = LevelGenerator().generate(LevelRequest(seed = 4, difficulty = 40)).board
        val topology = Topology(board.layout)
        val state = PlayState(topology, board.faces)
        val present = TileSet.full(board.size)
        val rng = Pcg32(5)
        val removed = ArrayDeque<Int>()
        val buffer = IntArray(state.maxMoves())
        repeat(2000) {
            if (removed.isNotEmpty() && (rng.nextInt(3) == 0 || present.isEmpty())) {
                val tile = removed.removeLast()
                state.restore(tile)
                present.add(tile)
            } else {
                val tile = present.toList()[rng.nextInt(present.size)]
                state.remove(tile)
                present.remove(tile)
                removed.addLast(tile)
            }
            (0 until board.size).filter { state.isFree(it) } shouldBe topology.freeTiles(present)
            val pairs = (0 until state.matchableMoves(buffer)).map {
                TilePair(firstOf(buffer[it]), secondOf(buffer[it]))
            }
            pairs.toSet() shouldBe topology.matchablePairs(board.faces, present).toSet()
            state.remaining shouldBe present.size
        }
    }

    @Test
    fun `safe moves need every remaining tile of the class to be free`() {
        fun safe(board: Board) = PlayState(Topology(board.layout), board.faces).safeMove()

        // Two left, both free.
        safe(board(Position(0, 0, 0) to Face.B1, Position(4, 0, 0) to Face.B1)) shouldBe move(0, 1)
        // Four left, all free.
        safe(board(*Array(4) { Position(it * 4, 0, 0) to Face.B1 })) shouldBe move(0, 1)
        // Four left, one covered.
        safe(TRAP) shouldBe -1
        // Six left: not a safe case even when all are free.
        safe(board(*Array(6) { Position(it * 4, 0, 0) to Face.B1 })) shouldBe -1
    }
}
