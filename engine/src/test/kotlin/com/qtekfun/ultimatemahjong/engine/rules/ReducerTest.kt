// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.rules

import com.qtekfun.ultimatemahjong.engine.model.Board
import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.engine.model.Layout
import com.qtekfun.ultimatemahjong.engine.model.Position
import com.qtekfun.ultimatemahjong.engine.rng.Pcg32
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import org.junit.jupiter.api.Test

// covers R-GAME-1 R-GAME-2 R-GAME-4 R-HELP-2 R-HELP-3 R-HELP-4
class ReducerTest {
    /** A row of tiles that touch each other: only both ends are free. */
    private fun row(vararg faces: Face) =
        GameState.start(Deal(Board(Layout(List(faces.size) { Position(it * 2, 0, 0) }), faces.toList())))

    private val unlimited = UndoPolicy.Unlimited

    private fun GameState.act(vararg actions: GameAction, policy: UndoPolicy = UndoPolicy.Unlimited) =
        actions.fold(this) { state, action -> reduce(state, action, policy) }

    private fun tap(index: Int) = GameAction.Tap(index)

    /** B1 D1 D1 B1: remove the ends, then the middle. */
    private val nested = row(Face.B1, Face.D1, Face.D1, Face.B1)

    // covers R-GAME-5
    @Test
    fun `these are all the actions on a game, and none of them shuffles`() {
        GameAction::class.java.declaredClasses.map { it.simpleName }.sorted() shouldBe
            listOf("Hint", "Redo", "Restart", "Tap", "Undo")
    }

    @Test
    fun `tapping selects, moves the selection and deselects`() {
        val state = row(Face.B1, Face.D1, Face.C1, Face.D1)

        state.act(tap(0)).selected shouldBe 0
        state.act(tap(0), tap(3)).selected shouldBe 3
        state.act(tap(0), tap(0)).selected shouldBe null
    }

    @Test
    fun `a blocked or removed tile does nothing`() {
        val selected = nested.act(tap(0))
        selected.act(tap(1)) shouldBeSameInstanceAs selected

        val removed = nested.act(tap(0), tap(3))
        removed.act(tap(0)) shouldBeSameInstanceAs removed
    }

    @Test
    fun `matching tiles are removed and the last pair wins`() {
        val state = nested.act(tap(0), tap(3))

        state.present.toList() shouldBe listOf(1, 2)
        state.history shouldBe listOf(TilePair(0, 3))
        state.selected shouldBe null
        state.status shouldBe GameStatus.Playing
        state.act(tap(2), tap(1)).status shouldBe GameStatus.Won
        // The earlier state is unchanged.
        state.present.size shouldBe 2
    }

    @Test
    fun `no matchable pair means stuck, and undo gets out of it`() {
        row(Face.B1, Face.B1, Face.D1, Face.D1).status shouldBe GameStatus.Stuck

        val state = row(Face.B1, Face.C1, Face.D1, Face.C1, Face.D1, Face.B1).act(tap(0), tap(5))
        state.status shouldBe GameStatus.Stuck
        state.canUndo(unlimited) shouldBe true
        state.act(GameAction.Undo).status shouldBe GameStatus.Playing
    }

    @Test
    fun `a hint is counted, shown until the next action and must be playable`() {
        val hinted = nested.act(GameAction.Hint(TilePair(0, 3)))

        hinted.hint shouldBe TilePair(0, 3)
        hinted.hintsUsed shouldBe 1
        hinted.act(tap(0)).hint shouldBe null
        hinted.act(GameAction.Hint(TilePair(0, 3))).hintsUsed shouldBe 2
        nested.act(GameAction.Hint(TilePair(1, 2))) shouldBeSameInstanceAs nested
        nested.act(GameAction.Hint(TilePair(0, 1))) shouldBeSameInstanceAs nested
        val unmatched = row(Face.B1, Face.D1)
        unmatched.act(GameAction.Hint(TilePair(0, 1))) shouldBeSameInstanceAs unmatched
    }

    @Test
    fun `undo restores, redo repeats and a new move discards redo`() {
        val moved = nested.act(tap(0), tap(3))
        val undone = moved.act(GameAction.Undo)

        undone.present shouldBe nested.present
        undone.undosUsed shouldBe 1
        undone.redo shouldBe listOf(TilePair(0, 3))
        val redone = undone.act(GameAction.Redo)
        redone.present shouldBe moved.present
        redone.history shouldBe moved.history
        redone.redo shouldBe emptyList()
        redone.undosUsed shouldBe 1
        undone.act(tap(0), tap(3)).redo shouldBe emptyList()
    }

    @Test
    fun `undo follows the setting`() {
        val moved = nested.act(tap(0), tap(3))

        moved.act(GameAction.Undo, policy = UndoPolicy.Off) shouldBeSameInstanceAs moved
        val once = moved.act(GameAction.Undo, policy = UndoPolicy.Limited(1))
        once.undosUsed shouldBe 1
        val again = once.act(GameAction.Redo, policy = UndoPolicy.Limited(1))
        again.canUndo(UndoPolicy.Limited(1)) shouldBe false
        again.canUndo(UndoPolicy.Limited(3)) shouldBe true
        once.canRedo(UndoPolicy.Off) shouldBe false
        once.act(GameAction.Redo, policy = UndoPolicy.Off) shouldBeSameInstanceAs once
    }

    @Test
    fun `nothing to undo at the start or after winning`() {
        nested.act(GameAction.Undo) shouldBeSameInstanceAs nested
        nested.act(GameAction.Redo) shouldBeSameInstanceAs nested
        val won = nested.act(tap(0), tap(3), tap(1), tap(2))
        won.act(GameAction.Undo) shouldBeSameInstanceAs won
    }

    @Test
    fun `restart begins again with fresh counters`() {
        val played = nested.act(GameAction.Hint(TilePair(0, 3)), tap(0), tap(3), GameAction.Undo)

        played.act(GameAction.Restart) shouldBe GameState.start(nested.deal)
    }

    @Test
    fun `invariants hold over random games`() {
        // Covers design §11: tiles come back only through undo, undo and redo mirror each other, counters add up.
        repeat(300) { seed -> randomGame(Pcg32(seed.toLong())) }
    }

    private fun randomGame(rng: Pcg32) {
        val positions = buildList {
            for (x in 0 until 4) for (y in 0 until 2) add(Position(x * 2, y * 2, 0))
            add(Position(2, 0, 1))
            add(Position(3, 2, 1))
        }
        val faces = List(positions.size) { listOf(Face.B1, Face.D1, Face.F1, Face.F2)[rng.nextInt(4)] }
        var state = GameState.start(Deal(Board(Layout(positions), faces)))
        var hints = 0
        var undos = 0
        repeat(200) {
            val action = randomAction(rng, state)
            val next = reduce(state, action, unlimited)
            val changed = next !== state
            if (changed && action is GameAction.Hint) hints++
            if (changed && action == GameAction.Undo) {
                undos++
                reduce(next, GameAction.Redo, unlimited).present shouldBe state.present
            }
            if (action != GameAction.Undo && action != GameAction.Restart) {
                next.present.all { it in state.present } shouldBe true
            }
            if (action == GameAction.Restart) {
                hints = 0
                undos = 0
            }
            state = next
            state.hintsUsed shouldBe hints
            state.undosUsed shouldBe undos
            state.present.size + 2 * state.history.size shouldBe positions.size
            state.status shouldBe statusOf(state.deal, state.present)
        }
    }

    private fun randomAction(rng: Pcg32, state: GameState): GameAction {
        val pairs = state.matchablePairs()
        return when (rng.nextInt(10)) {
            0 -> GameAction.Undo
            1 -> GameAction.Redo
            2 -> if (pairs.isEmpty()) GameAction.Undo else GameAction.Hint(pairs[rng.nextInt(pairs.size)])
            3 -> if (rng.nextInt(5) == 0) GameAction.Restart else GameAction.Undo
            else -> GameAction.Tap(rng.nextInt(state.deal.board.size))
        }
    }
}
