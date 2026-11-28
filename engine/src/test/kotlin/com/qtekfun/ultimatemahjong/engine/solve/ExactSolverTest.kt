// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.solve

import com.qtekfun.ultimatemahjong.engine.generate.LevelGenerator
import com.qtekfun.ultimatemahjong.engine.generate.LevelRequest
import com.qtekfun.ultimatemahjong.engine.model.Board
import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.engine.model.Position
import com.qtekfun.ultimatemahjong.engine.model.TileSet
import com.qtekfun.ultimatemahjong.engine.rng.Pcg32
import com.qtekfun.ultimatemahjong.engine.rules.TilePair
import com.qtekfun.ultimatemahjong.engine.rules.Topology
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.ints.shouldBeGreaterThanOrEqual
import io.kotest.matchers.ints.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.types.shouldBeInstanceOf
import org.junit.jupiter.api.Test

private fun row(vararg faces: Face): Board = board(*Array(faces.size) { Position(it * 2, 0, 0) to faces[it] })

// covers R-HELP-1 R-GAME-3
class ExactSolverTest {
    private fun assertClears(board: Board, path: List<TilePair>, from: TileSet = TileSet.full(board.size)) {
        val topology = Topology(board.layout)
        val present = from.copy()
        path.forEach {
            check(topology.isFree(it.first, present) && topology.isFree(it.second, present)) { "illegal $it" }
            check(board.faces[it.first].matches(board.faces[it.second])) { "no match $it" }
            present.remove(it.first)
            present.remove(it.second)
        }
        check(present.isEmpty())
    }

    @Test
    fun `boards that cannot be cleared are unsolvable`() {
        val ends = row(Face.B1, Face.D1, Face.B1, Face.D1)
        val tower = board(Position(0, 0, 0) to Face.B1, Position(0, 0, 1) to Face.B1)

        ExactSolver(ends).solve(1000) shouldBe SolveResult.Unsolvable
        ExactSolver(tower).solve(1000) shouldBe SolveResult.Unsolvable
    }

    @Test
    fun `a choice that traps is avoided`() {
        val path = ExactSolver(TRAP).solve(1000).shouldBeInstanceOf<SolveResult.Solvable>().path

        assertClears(TRAP, path)
        path.first() shouldNotBe TilePair(2, 3)
    }

    @Test
    fun `a dead end is backtracked and remembered`() {
        // Many equal tiles with one impossible pair underneath: every branch has to be explored.
        val positions = List(8) { Position(it * 4, 0, 0) to Face.B1 } +
            listOf(Position(40, 0, 0) to Face.D1, Position(40, 0, 1) to Face.D1)
        val board = board(*positions.toTypedArray())
        val solver = ExactSolver(board)

        solver.solve(100_000) shouldBe SolveResult.Unsolvable
        solver.nodes shouldBeGreaterThanOrEqual 2
        // 8 equal tiles reach at most 128 distinct states.
        solver.nodes shouldBeLessThanOrEqual 2_000
    }

    @Test
    fun `every generated deal is solvable or unknown, never unsolvable`() {
        var solved = 0
        var total = 0
        listOf(1, 2, 5, 10, 20, 40, 80, 150, 500).forEach { d ->
            repeat(8) { seed ->
                val board = LevelGenerator().generate(LevelRequest(seed = seed.toLong(), difficulty = d)).board
                val result = ExactSolver(board).solve(NodeBudget.HINT)

                result shouldNotBe SolveResult.Unsolvable
                total++
                if (result is SolveResult.Solvable) {
                    assertClears(board, result.path)
                    solved++
                }
            }
        }
        // A solver that almost always gave up would make hints useless.
        solved shouldBeGreaterThanOrEqual total * 8 / 10
    }

    @Test
    fun `the budget is respected`() {
        val board = LevelGenerator().generate(LevelRequest(seed = 3, difficulty = 40)).board
        val solver = ExactSolver(board)

        solver.solve(1) shouldBe SolveResult.Unknown
        solver.nodes shouldBe 1
        solver.solve(0) shouldBe SolveResult.Unknown
    }

    @Test
    fun `solving starts from the given position`() {
        val level = LevelGenerator().generate(LevelRequest(seed = 6, difficulty = 12))
        val present = TileSet.full(level.board.size)
        level.order.take(5).forEach {
            present.remove(it.first)
            present.remove(it.second)
        }
        val before = present.copy()

        val result = ExactSolver(level.board).solve(NodeBudget.HINT, present).shouldBeInstanceOf<SolveResult.Solvable>()

        assertClears(level.board, result.path, present)
        present shouldBe before
        ExactSolver(level.board).solve(1, TileSet(level.board.size)) shouldBe SolveResult.Solvable(emptyList())
        shouldThrow<IllegalArgumentException> { ExactSolver(level.board).solve(1, TileSet(2)) }
    }

    @Test
    fun `a hint keeps the game solvable, or is any pair when none does`() {
        val solver = ExactSolver(TRAP)
        solver.hint(TileSet.full(4)) shouldNotBe TilePair(2, 3)
        solver.hint(TileSet.full(4), nodeBudget = 0) shouldBe TilePair(1, 2)

        val ends = row(Face.B1, Face.B1, Face.D1, Face.C1)
        ExactSolver(ends).hint(TileSet.full(4)) shouldBe null
        val lost = row(Face.B1, Face.D1, Face.C1, Face.B1)
        ExactSolver(lost).hint(TileSet.full(4)) shouldBe TilePair(0, 3)
    }

    @Test
    fun `the memo is bounded and stores a zero hash`() {
        val memo = LosingStates(capacityLog2 = 3)
        (0 until 20).forEach { memo.add(Pcg32(it.toLong()).nextInt().toLong()) }
        memo.size shouldBe 6

        val zero = LosingStates(capacityLog2 = 3)
        (0L in zero) shouldBe false
        zero.add(0)
        zero.add(0)
        (0L in zero) shouldBe true
        zero.size shouldBe 1
    }
}
