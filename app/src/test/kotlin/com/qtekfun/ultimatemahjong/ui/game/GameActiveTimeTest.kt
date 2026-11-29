// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.game

import com.qtekfun.ultimatemahjong.data.GameAutosave
import com.qtekfun.ultimatemahjong.data.NewGame
import com.qtekfun.ultimatemahjong.data.SavedGame
import com.qtekfun.ultimatemahjong.data.SavedGameStore
import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.engine.rules.GameAction
import com.qtekfun.ultimatemahjong.engine.rules.UndoPolicy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// covers R-AA-3 R-GAME-7
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GameActiveTimeTest {
    private class MemoryStore : SavedGameStore {
        var saved: SavedGame? = null

        override suspend fun load() = saved

        override suspend fun save(game: SavedGame) {
            saved = game
        }

        override suspend fun clear() {
            saved = null
        }
    }

    private var now = 0L
    private val store = MemoryStore()

    /** B1 D1 D1 B1: two moves solve it. */
    private val board = rowOf(Face.B1, Face.D1, Face.D1, Face.B1)

    private fun model() = GameViewModel(
        levels = { _: NewGame -> board },
        undoPolicy = UndoPolicy.Unlimited,
        background = Dispatchers.Unconfined,
        autosave = GameAutosave(store, CoroutineScope(Dispatchers.Unconfined)),
        clock = { now }
    )

    private fun started() = model().apply {
        setScreenResumed(true)
        play(board)
    }

    private val GameViewModel.playing get() = state.value as GameUiState.Playing

    @Test
    fun everyMoveSavesTheTime() {
        val model = started()
        now += 100
        model.tap(0)
        assertEquals(100L, store.saved?.activeMs)

        now += 50
        model.tap(3)

        assertEquals(150L, store.saved?.activeMs)
    }

    @Test
    fun pausingSavesAndStopsTheTime() {
        val model = started()
        now += 100

        model.setScreenResumed(false)
        assertEquals(100L, store.saved?.activeMs)
        assertEquals(true, store.saved?.open)
        now += 10_000
        model.setScreenResumed(true)
        now += 20
        model.tap(0)

        assertEquals(120L, store.saved?.activeMs)
    }

    @Test
    fun theTimeIsGivenOnlyOnceSolvedAndThenStops() {
        val model = started()
        now += 100
        model.tap(0)
        model.tap(3)
        assertNull(model.playing.activeMs)

        now += 100
        model.tap(1)
        model.tap(2)
        now += 10_000
        model.setScreenResumed(false)

        assertEquals(200L, model.playing.activeMs)
        assertNull(store.saved)
    }

    @Test
    fun theTimeStopsOutsideTheGameAndGoesOnWhenContinued() {
        val model = started()
        now += 100
        model.exit()
        assertEquals(100L, store.saved?.activeMs)
        now += 10_000
        model.setScreenResumed(false)
        model.setScreenResumed(true)
        now += 10_000

        model.resume()
        now += 1
        model.tap(0)

        assertEquals(101L, store.saved?.activeMs)
    }

    @Test
    fun aRestoredGameKeepsItsTime() {
        started().apply {
            now += 100
            setScreenResumed(false)
        }
        // The clock starts again with the device.
        now = 5

        val restored = model()
        restored.setScreenResumed(true)
        now += 30
        restored.tap(0)

        assertEquals(130L, store.saved?.activeMs)
    }

    @Test
    fun aRestoredGameThatWasLeftWaitsToBeContinued() {
        started().apply {
            now += 100
            exit()
        }

        val restored = model()
        restored.setScreenResumed(true)
        now += 10_000
        restored.resume()
        now += 30
        restored.tap(0)

        assertEquals(130L, store.saved?.activeMs)
    }

    @Test
    fun restartAndNewGameStartFromZero() {
        val model = started()
        now += 100
        model.act(GameAction.Restart)
        assertEquals(0L, store.saved?.activeMs)

        now += 100
        model.newGame(NewGame(difficulty = 1, seed = 1))
        now += 7
        model.tap(0)

        assertEquals(7L, store.saved?.activeMs)
    }
}
