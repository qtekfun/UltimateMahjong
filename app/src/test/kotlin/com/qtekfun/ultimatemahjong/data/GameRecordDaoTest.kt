// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.data

import androidx.room.Room
import com.qtekfun.ultimatemahjong.engine.format.LevelOrigin
import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.engine.rules.Deal
import com.qtekfun.ultimatemahjong.engine.rules.GameState
import com.qtekfun.ultimatemahjong.ui.game.rowOf
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

// covers R-STAT-1
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GameRecordDaoTest {
    private val database = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), GameDatabase::class.java)
        .build()
    private val dao = database.gameRecords()

    @After
    fun close() = database.close()

    private val game = GameState.start(Deal(rowOf(Face.B1, Face.B1)))

    private fun record(endedAt: Long, origin: LevelOrigin?) =
        GameRecord.of(game, origin, PlayTime(1, endedAt, 3), GameResult.NoPairs)

    @Test
    fun recordsComeBackAsStoredOldestFirst() = runTest {
        val later = record(20, null)
        val earlier = record(10, NewGame(difficulty = 2, seed = 5).origin())

        dao.insert(later)
        dao.insert(earlier)

        assertEquals(listOf(earlier.copy(id = 2), later.copy(id = 1)), dao.all())
    }
}
