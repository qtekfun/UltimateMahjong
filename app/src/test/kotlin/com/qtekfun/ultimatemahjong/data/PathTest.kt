// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.data

import androidx.room.Room
import com.qtekfun.ultimatemahjong.engine.generate.LevelGenerator
import com.qtekfun.ultimatemahjong.engine.generate.PathLevels
import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.engine.rules.Deal
import com.qtekfun.ultimatemahjong.engine.rules.GameState
import com.qtekfun.ultimatemahjong.ui.game.rowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

// covers R-MODE-1 R-MODE-2 R-MODE-3 R-MODE-5
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PathTest {
    private val context = RuntimeEnvironment.getApplication()
    private val database = Room.inMemoryDatabaseBuilder(context, GameDatabase::class.java).build()
    private val progress = PathProgress(database.path())
    private val log = RoomGameLog(database)
    private val layouts = ClassicLayouts(context.assets)

    @After
    fun close() = database.close()

    private fun record(level: Int?, result: GameResult, endedAt: Long): GameRecord {
        val game = GameState.start(Deal(rowOf(Face.B1, Face.B1)))
        val origin = (level?.let(NewGame::path) ?: NewGame(difficulty = 1, seed = 1)).origin()
        return GameRecord.of(game, origin, PlayTime(0, endedAt, 0), result)
    }

    @Test
    fun onlyWinningAPathLevelMovesThePathOn() = runTest {
        assertEquals(1, progress.currentLevel.first())

        log.add(record(1, GameResult.NoPairs, 10))
        log.add(record(1, GameResult.Exited, 20))
        log.add(record(null, GameResult.Won, 30))
        assertEquals(1, progress.currentLevel.first())
        assertEquals(emptyList<SolvedLevel>(), progress.solved.first())

        log.add(record(1, GameResult.Won, 40))
        log.add(record(2, GameResult.Won, 50))

        assertEquals(3, progress.currentLevel.first())
        assertEquals(listOf(SolvedLevel(2, 50), SolvedLevel(1, 40)), progress.solved.first())
        assertEquals(2, database.path().progress()?.highestSolved)
        assertEquals(5, database.gameRecords().all().size)
    }

    @Test
    fun aReplayKeepsThePlaceOnThePathAndTheFirstDate() = runTest {
        log.add(record(1, GameResult.Won, 10))
        log.add(record(2, GameResult.Won, 20))

        log.add(record(1, GameResult.Won, 90))

        assertEquals(3, progress.currentLevel.first())
        assertEquals(listOf(SolvedLevel(2, 20), SolvedLevel(1, 10)), progress.solved.first())
        assertEquals(2, database.path().progress()?.highestSolved)
    }

    // covers R-STAT-5
    @Test
    fun theTwoResetsAreSeparate() = runTest {
        log.add(record(1, GameResult.Won, 10))
        log.add(record(2, GameResult.Won, 20))

        database.gameRecords().deleteAll()

        assertEquals(emptyList<GameRecord>(), database.gameRecords().all())
        assertEquals(3, progress.currentLevel.first())
        assertEquals(2, progress.solved.first().size)

        log.add(record(null, GameResult.Won, 30))
        database.path().reset()

        assertEquals(1, progress.currentLevel.first())
        assertEquals(emptyList<SolvedLevel>(), progress.solved.first())
        assertEquals(1, database.gameRecords().all().size)
    }

    @Test
    fun aLevelThePathHasNotReachedChangesNothing() = runTest {
        log.add(record(7, GameResult.Won, 10))

        assertEquals(1, progress.currentLevel.first())
        assertEquals(emptyList<SolvedLevel>(), progress.solved.first())
        assertEquals(1, database.gameRecords().all().size)
    }

    @Test
    fun thePathGameIsTheOneTheEngineDefines() {
        val source = GeneratedLevels(layouts)
        val byId = layouts.all.associate { it.id to it.layout }

        for (number in listOf(1, 7, 20)) {
            val expected = PathLevels.level(number, byId)
            val game = source.resolve(NewGame.path(number))

            assertEquals(NewGame(number, expected.request.seed, expected.classicLayoutId, number), game)
            assertEquals(LevelGenerator().generate(expected.request).board, source.board(game))
        }
        // Every tenth level uses a classic layout when one is small enough (design §6.5).
        assertNotNull(source.resolve(NewGame.path(20)).layoutId)
    }

    @Test
    fun pathGamesSayTheyArePathGames() {
        val origin = NewGame.path(4).origin()

        assertEquals("path", origin.mode)
        assertEquals(4, origin.pathLevel)
        assertEquals(4, origin.difficulty)
        assertEquals("procedural", origin.layout)
    }

    @Test
    fun everyClassicLayoutIsListedWithANameInBothLanguages() {
        assertEquals(72, layouts.all.size)
        assertTrue(layouts.all.all { "en" in it.names && "es" in it.names })
        assertEquals("Tortuga", layouts.read("turtle").name("es"))
        assertEquals("Turtle", layouts.read("turtle").name("fr"))
    }
}
