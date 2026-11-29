// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.data

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.ui.game.rowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

private const val NAME = "migration-test.db"

// covers R-GAME-7 R-STAT-1
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), GameDatabase::class.java)

    private val board = rowOf(Face.B1, Face.D1, Face.D1, Face.B1)
    private val level = levelFile(board, NewGame(difficulty = 3, seed = 7).origin())

    /** A database as the installed builds left it, with a game in progress. */
    private fun createVersion1() {
        helper.createDatabase(NAME, 1).apply {
            execSQL(
                "INSERT INTO saved_game (id, level, history, redo, hintsUsed, undosUsed, activeMs, open) " +
                    "VALUES (0, ?, '0-3', '', 2, 1, 4321, 1)",
                arrayOf<Any>(level)
            )
            close()
        }
    }

    @Test
    fun version1BecomesVersion2() {
        createVersion1()

        // Validates every table and column against the exported schema of version 2.
        val database = helper.runMigrationsAndValidate(NAME, 2, true, MIGRATION_1_2)

        val tables = listOf("game_record", "path_progress", "path_solved", "imported_level", "custom_layout")
        tables.forEach { table ->
            database.query("SELECT COUNT(*) FROM $table").use {
                it.moveToFirst()
                assertEquals(table, 0, it.getInt(0))
            }
        }
        database.close()
    }

    @Test
    fun theSavedGameSurvivesTheMigration() = runTest {
        createVersion1()
        val context = RuntimeEnvironment.getApplication()
        val database = Room.databaseBuilder(context, GameDatabase::class.java, NAME)
            .addMigrations(MIGRATION_1_2)
            .build()

        val saved = RoomSavedGameStore(database.savedGames()).load()!!

        assertEquals(SavedGame(level, "0-3", "", 2, 1, 4321, open = true), saved)
        val game = saved.restore()!!.first
        assertEquals(board, game.deal.board)
        assertEquals(listOf(1, 2), game.present.toList())
        database.close()
    }
}
