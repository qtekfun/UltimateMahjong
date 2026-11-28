// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.generate

import com.qtekfun.ultimatemahjong.engine.classicLayouts
import com.qtekfun.ultimatemahjong.engine.difficulty.DifficultyCurve
import com.qtekfun.ultimatemahjong.engine.difficulty.Hardness
import com.qtekfun.ultimatemahjong.engine.difficulty.HardnessMeasure
import com.qtekfun.ultimatemahjong.engine.model.Board
import com.qtekfun.ultimatemahjong.engine.model.Layout
import com.qtekfun.ultimatemahjong.engine.model.Position
import com.qtekfun.ultimatemahjong.engine.rules.Deal
import com.qtekfun.ultimatemahjong.engine.rules.GameAction
import com.qtekfun.ultimatemahjong.engine.rules.GameState
import com.qtekfun.ultimatemahjong.engine.rules.GameStatus
import com.qtekfun.ultimatemahjong.engine.rules.UndoPolicy
import com.qtekfun.ultimatemahjong.engine.rules.reduce
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.doubles.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlin.math.abs
import org.junit.jupiter.api.Test

// covers R-GAME-3 R-MODE-1 R-MODE-5
class LevelGeneratorTest {
    private val generator = LevelGenerator()

    /** Plays the removal order through the reducer, the same way a player would. */
    private fun solvedByItsOrder(level: GeneratedLevel): Boolean {
        val end = level.order.fold(GameState.start(Deal(level.board))) { state, pair ->
            val selected = reduce(state, GameAction.Tap(pair.first), UndoPolicy.Off)
            reduce(selected, GameAction.Tap(pair.second), UndoPolicy.Off)
        }
        return end.status == GameStatus.Won
    }

    @Test
    fun `every generated deal is solvable`() {
        listOf(1, 2, 5, 10, 20, 40, 80, 150, 500).parallelStream().forEach { d ->
            repeat(4) { seed ->
                val level = generator.generate(LevelRequest(seed = seed.toLong(), difficulty = d))

                level.board.size shouldBe DifficultyCurve.params(d).tileCount
                solvedByItsOrder(level) shouldBe true
            }
        }
        val large = generator.generate(LevelRequest(seed = 1, difficulty = 120, largeBoards = true))
        large.board.size shouldBe 288
        solvedByItsOrder(large) shouldBe true
    }

    @Test
    fun `the same request gives the same level`() {
        val request = LevelRequest(seed = 77, difficulty = 25)

        generator.generate(request) shouldBe generator.generate(request)
        generator.generate(request.copy(seed = 78)).board shouldNotBe generator.generate(request).board
    }

    @Test
    fun `a given layout is used as it is`() {
        val layout = classicLayouts.getValue("aztec")
        val level = generator.generate(LevelRequest(seed = 3, difficulty = 50, layout = layout))

        level.board.layout shouldBe layout
        solvedByItsOrder(level) shouldBe true
    }

    private fun scored(score: Double) = Hardness(score, successRate = 0.5, meanBranching = 1.0, wins = 1, playouts = 2)

    @Test
    fun `candidates are screened and only the best are measured in full`() {
        val request = LevelRequest(seed = 5, difficulty = 16)
        val params = DifficultyCurve.params(16)
        val calls = mutableListOf<Pair<Int, Board>>()
        // Screening scores 0, 1, 2, ...; in full, the finalists score further from the target the later they come.
        val fake = HardnessMeasure { board, _, playouts, _, _ ->
            calls += playouts to board
            val finalist = calls.size - params.candidates - 1
            scored(if (finalist < 0) calls.size - 1.0 else params.targetScore + finalist)
        }

        val level = LevelGenerator(fake).generate(request)

        val screening = calls.take(params.candidates)
        val finals = calls.drop(params.candidates)
        screening.map { it.first }.toSet() shouldBe setOf(32)
        finals.map { it.first } shouldBe List(4) { params.playouts }
        val closest = screening.indices.sortedBy { abs(it - params.targetScore) }.take(4).sorted()
        finals.map { it.second } shouldBe closest.map { screening[it].second }
        level.board shouldBe finals.first().second
        level.hardness.score shouldBe params.targetScore
    }

    @Test
    fun `ties go to the earliest candidate`() {
        val boards = mutableListOf<Board>()
        val level = LevelGenerator { board, _, _, _, _ ->
            boards += board
            scored(1.0)
        }.generate(LevelRequest(seed = 5, difficulty = 16))

        level.board shouldBe boards.first()
    }

    @Test
    fun `harder requests give harder deals`() {
        fun meanScore(d: Int) = (0L until 6).map { generator.generate(LevelRequest(it, d)).hardness.score }.average()

        meanScore(30) shouldBeGreaterThan meanScore(8)
        meanScore(8) shouldBeGreaterThan meanScore(1)
    }

    @Test
    fun `a layout that cannot be cleared is an error`() {
        val tower = Layout(listOf(Position(0, 0, 0), Position(0, 0, 1)))

        shouldThrow<IllegalStateException> { generator.generate(LevelRequest(1, 1, layout = tower)) }
    }

    @Test
    fun `path seeds are fixed`() {
        // SplitMix64 of "UMPATH" xor n, computed independently.
        PathLevels.seed(1).toULong() shouldBe 0x702bb7f7c429e365uL
        PathLevels.seed(2).toULong() shouldBe 0x29a4574ad5380411uL
        shouldThrow<IllegalArgumentException> { PathLevels.level(0, classicLayouts) }
    }

    @Test
    fun `every tenth path level uses a classic layout that fits`() {
        for (n in 1..200) {
            val level = PathLevels.level(n, classicLayouts)
            val id = level.classicLayoutId

            level.request.difficulty shouldBe n
            level.request.largeBoards shouldBe false
            (id != null) shouldBe (n % 10 == 0)
            level.request.layout shouldBe id?.let(classicLayouts::getValue)
            if (id != null) (classicLayouts.getValue(id).size <= DifficultyCurve.params(n).tileCount) shouldBe true
        }
        PathLevels.level(10, emptyMap()).classicLayoutId shouldBe null
    }
}
