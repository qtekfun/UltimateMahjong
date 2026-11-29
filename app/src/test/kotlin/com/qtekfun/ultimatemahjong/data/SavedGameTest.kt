// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.data

import androidx.room.Room
import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.engine.rules.Deal
import com.qtekfun.ultimatemahjong.engine.rules.GameAction
import com.qtekfun.ultimatemahjong.engine.rules.GameState
import com.qtekfun.ultimatemahjong.engine.rules.UndoPolicy
import com.qtekfun.ultimatemahjong.engine.rules.reduce
import com.qtekfun.ultimatemahjong.ui.game.rowOf
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

// covers R-GAME-7
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SavedGameTest {
    private val database = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), GameDatabase::class.java)
        .build()
    private val store = RoomSavedGameStore(database.savedGames())

    @After
    fun close() = database.close()

    // Three pairs, so that the game is still going after two moves and one can be undone.
    private val board = rowOf(Face.B1, Face.D1, Face.C1, Face.C1, Face.D1, Face.B1)
    private val origin = NewGame(difficulty = 3, seed = -5, layoutId = "turtle").origin()

    private val played = listOf(0, 5, 1, 4)
        .map { GameAction.Tap(it) as GameAction }
        .plus(GameAction.Undo)
        .fold(GameState.start(Deal(board))) { state, action -> reduce(state, action, UndoPolicy.Unlimited) }

    @Test
    fun theGameSurvivesTheDatabase() = runTest {
        assertNull(store.load())
        val saved = SavedGame.of(played, origin, open = true, activeMs = 1234)

        store.save(saved)
        store.save(saved.copy(hintsUsed = 2))

        val loaded = store.load()!!
        assertEquals(saved.copy(hintsUsed = 2), loaded)
        val (game, from) = loaded.restore()!!
        assertEquals(board, game.deal.board)
        assertEquals(played.history, game.history)
        assertEquals(played.redo, game.redo)
        assertEquals(1, game.undosUsed)
        assertEquals(2, game.hintsUsed)
        assertEquals(origin, from)
        assertEquals(1234, loaded.activeMs)

        store.clear()
        assertNull(store.load())
    }

    @Test
    fun aDamagedRecordIsNotRestored() {
        val saved = SavedGame.of(played, origin, open = true, activeMs = 0)

        assertNull(saved.copy(level = "{}").restore())
        assertNull(saved.copy(history = "x").restore())
        assertNull(saved.copy(history = "5-0").restore())
        assertNull(saved.copy(redo = "1").restore())
        assertNull(saved.copy(history = "1-2").restore())
    }
}
