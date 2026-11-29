// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.di

import android.content.Context
import androidx.room.Room
import com.qtekfun.ultimatemahjong.data.GameAutosave
import com.qtekfun.ultimatemahjong.data.GameDatabase
import com.qtekfun.ultimatemahjong.data.GeneratedLevels
import com.qtekfun.ultimatemahjong.data.LevelSource
import com.qtekfun.ultimatemahjong.data.MIGRATION_1_2
import com.qtekfun.ultimatemahjong.data.RoomSavedGameStore
import java.security.SecureRandom
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** The objects shared by the screens, wired by hand. */
class AppContainer(context: Context) {
    private val application = context.applicationContext

    val levels: LevelSource = GeneratedLevels(application.assets)

    private val database = Room.databaseBuilder(application, GameDatabase::class.java, GameDatabase.NAME)
        .addMigrations(MIGRATION_1_2)
        .build()

    val autosave = GameAutosave(
        RoomSavedGameStore(database.savedGames()),
        CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
        database.gameRecords()::insert
    )

    /** Seeds of free games. The engine itself never reads a random source. */
    private val random = SecureRandom()

    fun newSeed(): Long = random.nextLong()
}
