// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.game

import com.qtekfun.ultimatemahjong.data.GameMode
import com.qtekfun.ultimatemahjong.data.GameResult
import com.qtekfun.ultimatemahjong.data.NewGame
import com.qtekfun.ultimatemahjong.data.origin
import com.qtekfun.ultimatemahjong.engine.format.formatSeed
import com.qtekfun.ultimatemahjong.engine.format.validation.LevelImport
import com.qtekfun.ultimatemahjong.engine.format.validation.LevelImportResult
import com.qtekfun.ultimatemahjong.engine.generate.GENERATOR_VERSION
import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.engine.rules.GameAction
import com.qtekfun.ultimatemahjong.engine.rules.UndoPolicy
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// covers R-STAT-1
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GameRecordsTest {
    private var elapsed = 0L
    private var wall = 1_000L
    private val store = MemoryStore()

    /** B1 D1 D1 B1: two moves solve it. */
    private val solvable = rowOf(Face.B1, Face.D1, Face.D1, Face.B1)

    /** After the ends, no pair is left. */
    private val trap = rowOf(Face.B1, Face.C1, Face.D1, Face.C1, Face.D1, Face.B1)

    private val free = NewGame(difficulty = 4, seed = -9, layoutId = "turtle").origin()

    private fun model() = GameViewModel(
        levels = { _: NewGame -> solvable },
        undoPolicy = UndoPolicy.Unlimited,
        background = Dispatchers.Unconfined,
        autosave = store.autosave(),
        clock = GameClock({ elapsed }, { wall })
    ).apply { setScreenResumed(true) }

    private fun GameViewModel.tap(vararg tiles: Int) = tiles.forEach { tap(it) }

    private fun pass(millis: Long) {
        elapsed += millis
        wall += millis
    }

    private val results get() = store.records.map { it.result }

    @Test
    fun onlyALeftPathGameIsGivenUpForAResetPath() {
        val model = model()
        model.play(solvable, free)
        model.tap(0, 3)
        model.exit()
        model.giveUpPathGame()
        assertEquals(GameUiState.Idle(canContinue = true), model.state.value)

        model.play(solvable, free.copy(mode = "path", pathLevel = 4))
        model.tap(0, 3)
        model.exit()
        model.giveUpPathGame()

        assertEquals(GameUiState.Idle(), model.state.value)
        assertNull(store.saved)
        assertEquals(listOf(GameResult.Exited, GameResult.Exited), results)
        model.play(solvable, free)
        assertEquals(2, store.records.size)
    }

    @Test
    fun aSolvedGameIsRecordedOnceWithAllItsData() {
        val model = model()
        model.play(solvable, free)
        pass(100)
        model.tap(0, 3)
        model.act(GameAction.Undo)
        model.tap(0, 3)
        pass(50)
        model.tap(1, 2)
        model.setScreenResumed(false)
        model.exit()
        model.play(solvable)

        val record = store.records.single()
        assertEquals(GameResult.Won, record.result)
        assertEquals(GameMode.Free, record.mode)
        assertNull(record.pathLevel)
        assertEquals(4, record.difficulty)
        assertEquals(GENERATOR_VERSION, record.generatorVersion)
        assertEquals(formatSeed(-9), record.seed)
        assertEquals("classic:turtle", record.layoutId)
        assertEquals(4, record.tileCount)
        assertEquals(1_000L, record.startedAt)
        assertEquals(1_150L, record.endedAt)
        assertEquals(150L, record.activeMs)
        assertEquals(0, record.hints)
        assertEquals(1, record.undos)
        val level = LevelImport(solverBudget = 0).read(record.level!!) as LevelImportResult.Success
        assertEquals(solvable, level.levels.single().board)
    }

    @Test
    fun aPathGameKeepsItsNumberAndNoLevel() {
        val model = model()
        model.play(solvable, free.copy(mode = "path", pathLevel = 4, layout = "procedural"))
        model.tap(0, 3, 1, 2)

        val record = store.records.single()
        assertEquals(GameMode.Path, record.mode)
        assertEquals(4, record.pathLevel)
        assertNull(record.level)
    }

    @Test
    fun restartingWithNoPairsLeftRecordsThatAttempt() {
        val model = model()
        model.play(trap, free)
        pass(30)
        model.tap(0, 5)
        model.act(GameAction.Restart)
        pass(20)
        model.tap(0, 5)
        model.act(GameAction.Restart)

        assertEquals(listOf(GameResult.NoPairs, GameResult.NoPairs), results)
        assertEquals(listOf(30L, 20L), store.records.map { it.activeMs })
        assertEquals(listOf(1_000L, 1_030L), store.records.map { it.startedAt })
    }

    @Test
    fun restartingAGameThatCouldGoOnRecordsItAsExited() {
        val model = model()
        model.play(solvable, free)
        model.tap(0, 3)
        model.act(GameAction.Restart)

        assertEquals(listOf(GameResult.Exited), results)
    }

    @Test
    fun aLeftGameIsRecordedOnlyOnceAnotherTakesItsPlace() {
        val model = model()
        model.play(solvable, free)
        pass(10)
        model.tap(0, 3)
        model.exit()
        model.resume()
        model.exit()
        assertEquals(emptyList<GameResult>(), results)

        pass(500)
        model.newGame(NewGame(difficulty = 1, seed = 1))

        assertEquals(listOf(GameResult.Exited), results)
        assertEquals(10L, store.records.single().activeMs)
        assertEquals(1_510L, store.records.single().endedAt)
    }

    @Test
    fun aGameLeftWithNoPairsIsRecordedAsSuch() {
        val model = model()
        model.play(trap, free)
        model.tap(0, 5)
        model.exit()
        model.play(solvable, free)

        assertEquals(listOf(GameResult.NoPairs), results)
    }

    @Test
    fun aGameInWhichNothingWasDoneIsNotRecorded() {
        val model = model()
        model.play(solvable, free)
        model.act(GameAction.Restart)
        model.tap(0)
        model.exit()
        model.play(solvable, free)

        assertEquals(emptyList<GameResult>(), results)
    }

    @Test
    fun aGameSavedByAnEarlierProcessIsRecordedWhenReplaced() {
        model().apply {
            play(solvable, free)
            pass(40)
            tap(0, 3)
            exit()
        }
        elapsed = 0

        model().play(solvable, free)

        val record = store.records.single()
        assertEquals(GameResult.Exited, record.result)
        assertEquals(1_000L, record.startedAt)
        assertEquals(40L, record.activeMs)
        assertEquals(4, record.difficulty)
    }

    @Test
    fun aGameSavedWithoutAStartTimeStartsWhenItIsRestored() {
        model().apply {
            play(solvable, free)
            tap(0, 3)
        }
        store.saved = store.saved!!.copy(startedAt = 0)
        wall = 9_000

        model().tap(1, 2)

        assertEquals(9_000L, store.records.single().startedAt)
    }
}
