// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.rules

import com.qtekfun.ultimatemahjong.engine.model.Board
import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.engine.model.Layout
import com.qtekfun.ultimatemahjong.engine.model.Position
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

// covers R-GAME-7
class RestoreTest {
    private val faces = listOf(Face.B1, Face.D1, Face.D1, Face.B1)
    private val deal = Deal(Board(Layout(List(4) { Position(it * 2, 0, 0) }), faces))
    private val outer = TilePair(0, 3)
    private val inner = TilePair(1, 2)

    private fun play(vararg actions: GameAction) =
        actions.fold(GameState.start(deal)) { state, action -> reduce(state, action, UndoPolicy.Unlimited) }

    @Test
    fun `a restored game equals the one that was played`() {
        val played = play(GameAction.Tap(0), GameAction.Tap(3), GameAction.Tap(1), GameAction.Tap(2))
        restoreGame(deal, listOf(outer, inner), emptyList(), 0, 0) shouldBe played

        // Three pairs, so that the game is still going after two moves and can be undone.
        val faces = listOf(Face.B1, Face.D1, Face.C1, Face.C1, Face.D1, Face.B1)
        val longer = Deal(Board(Layout(List(6) { Position(it * 2, 0, 0) }), faces))
        val undone = listOf(0, 5, 1, 4)
            .map { GameAction.Tap(it) as GameAction }
            .plus(listOf(GameAction.Undo, GameAction.Undo))
            .fold(GameState.start(longer)) { state, action -> reduce(state, action, UndoPolicy.Unlimited) }
        restoreGame(longer, undone.history, undone.redo, 0, 2) shouldBe undone
        undone.redo shouldBe listOf(TilePair(1, 4), TilePair(0, 5))
    }

    @Test
    fun `moves that do not fit the deal are rejected`() {
        restoreGame(deal, listOf(inner), emptyList(), 0, 0) shouldBe null
        restoreGame(deal, listOf(TilePair(0, 1)), emptyList(), 0, 0) shouldBe null
        restoreGame(deal, listOf(TilePair(0, 9)), emptyList(), 0, 0) shouldBe null
        restoreGame(deal, listOf(outer, outer), emptyList(), 0, 0) shouldBe null
        restoreGame(deal, emptyList(), listOf(inner), 0, 0) shouldBe null
        restoreGame(deal, emptyList(), emptyList(), -1, 0) shouldBe null
        restoreGame(deal, emptyList(), emptyList(), 0, -1) shouldBe null
    }
}
