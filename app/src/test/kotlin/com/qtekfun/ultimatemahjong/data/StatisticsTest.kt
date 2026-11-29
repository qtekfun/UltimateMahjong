// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.data

import com.qtekfun.ultimatemahjong.engine.generate.GENERATOR_VERSION
import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.engine.rules.Deal
import com.qtekfun.ultimatemahjong.engine.rules.GameState
import com.qtekfun.ultimatemahjong.ui.game.rowOf
import com.qtekfun.ultimatemahjong.ui.stats.aRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// covers R-STAT-2 R-STAT-3
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StatisticsTest {
    @Test
    fun anEmptyHistorySumsUpToNothing() {
        assertEquals(Statistics(0, 0, emptyList(), emptyList()), Statistics.of(emptyList()))
    }

    @Test
    fun everyGameIsPlayedButOnlySolvedOnesAreAveraged() {
        val statistics = Statistics.of(
            listOf(
                aRecord(1, difficulty = 3).copy(activeMs = 10_000, hints = 1),
                aRecord(2, difficulty = 10).copy(activeMs = 20_000, undos = 5),
                aRecord(3, difficulty = 4, result = GameResult.Exited).copy(activeMs = 999_000, hints = 9),
                aRecord(4, difficulty = 11, result = GameResult.NoPairs),
                aRecord(5, difficulty = 101).copy(activeMs = 7_000),
                aRecord(6, difficulty = null, mode = GameMode.Imported)
            )
        )

        assertEquals(6, statistics.played)
        assertEquals(4, statistics.solved)
        assertEquals(
            listOf(
                BandAverages(DifficultyBand(1, 10), solved = 2, activeMs = 15_000, hints = 0.5, undos = 2.5),
                BandAverages(DifficultyBand(101, null), solved = 1, activeMs = 7_000, hints = 0.0, undos = 0.0)
            ),
            statistics.bands
        )
    }

    @Test
    fun theBandsMeetWithoutGaps() {
        val limits = listOf(1, 10, 11, 25, 26, 50, 51, 100, 101, 999_999_999)

        val bands = Statistics.of(limits.mapIndexed { index, d -> aRecord(index.toLong(), difficulty = d) }).bands

        val expected = listOf(1 to 10, 11 to 25, 26 to 50, 51 to 100, 101 to null)
        assertEquals(expected, bands.map { it.band.first to it.band.last })
        assertTrue(bands.all { it.solved == 2 })
    }

    @Test
    fun theTrendHasTheLatestSolvedLevelsOldestFirst() {
        val records = (1L..TREND_LENGTH + 5L).map { aRecord(it, difficulty = it.toInt()) }

        val trend = Statistics.of(records.reversed()).trend

        assertEquals(TREND_LENGTH, trend.size)
        assertEquals(6, trend.first().difficulty)
        assertEquals(TREND_LENGTH + 5, trend.last().difficulty)
    }

    @Test
    fun onlyALevelThatComesOutTheSameCanBeReplayed() {
        val path = aRecord(1, mode = GameMode.Path)
        assertTrue(path.canReplay)
        assertFalse(path.copy(generatorVersion = GENERATOR_VERSION - 1).canReplay)
        assertFalse(aRecord(2).canReplay)
        assertNull(aRecord(2).keptLevel())
        assertNull(aRecord(2).copy(level = "nonsense").keptLevel())
    }

    @Test
    fun theKeptLevelIsTheOneThatWasPlayed() {
        val board = rowOf(Face.B1, Face.D1, Face.D1, Face.B1)
        val origin = NewGame(difficulty = 4, seed = 9).origin()
        val record = GameRecord.of(GameState.start(Deal(board)), origin, PlayTime(1, 2, 3), GameResult.Exited)

        assertTrue(record.canReplay)
        assertEquals(board to origin, record.keptLevel())
    }
}
