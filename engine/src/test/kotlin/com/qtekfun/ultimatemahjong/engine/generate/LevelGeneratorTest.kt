// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.generate

import com.qtekfun.ultimatemahjong.engine.classicLayouts
import com.qtekfun.ultimatemahjong.engine.difficulty.DifficultyCurve
import com.qtekfun.ultimatemahjong.engine.difficulty.HardnessMeasure
import com.qtekfun.ultimatemahjong.engine.model.Layout
import com.qtekfun.ultimatemahjong.engine.model.Position
import com.qtekfun.ultimatemahjong.engine.rules.Deal
import com.qtekfun.ultimatemahjong.engine.rules.GameAction
import com.qtekfun.ultimatemahjong.engine.rules.GameState
import com.qtekfun.ultimatemahjong.engine.rules.GameStatus
import com.qtekfun.ultimatemahjong.engine.rules.UndoPolicy
import com.qtekfun.ultimatemahjong.engine.rules.reduce
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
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

    @Test
    fun `the candidate closest to the target wins, the earliest on ties`() {
        val request = LevelRequest(seed = 5, difficulty = 16)
        val params = DifficultyCurve.params(16)
        val scores = mutableListOf<Double>()
        // Scores the candidates 0, 1, 2, ... in the order they are measured.
        val counting = HardnessMeasure { _, _, _ -> scores.size.toDouble().also { scores += it } }

        val level = LevelGenerator(counting).generate(request)

        scores.size shouldBe params.candidates
        level.score shouldBe scores.minBy { kotlin.math.abs(it - params.targetScore) }
        LevelGenerator { _, _, _ -> 1.0 }.generate(request).board shouldBe generator.generate(request).board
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
