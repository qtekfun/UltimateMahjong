// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.di

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.qtekfun.ultimatemahjong.data.ClassicLayouts
import com.qtekfun.ultimatemahjong.data.GameAutosave
import com.qtekfun.ultimatemahjong.data.GameDatabase
import com.qtekfun.ultimatemahjong.data.GeneratedLevels
import com.qtekfun.ultimatemahjong.data.LevelSource
import com.qtekfun.ultimatemahjong.data.MIGRATION_1_2
import com.qtekfun.ultimatemahjong.data.PathProgress
import com.qtekfun.ultimatemahjong.data.RoomGameLog
import com.qtekfun.ultimatemahjong.data.RoomSavedGameStore
import com.qtekfun.ultimatemahjong.data.SettingsRepository
import java.security.SecureRandom
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** The objects shared by the screens, wired by hand. */
class AppContainer(context: Context) {
    private val application = context.applicationContext

    val classicLayouts = ClassicLayouts(application.assets)

    val levels: LevelSource = GeneratedLevels(classicLayouts)

    private val database = Room.databaseBuilder(application, GameDatabase::class.java, GameDatabase.NAME)
        .addMigrations(MIGRATION_1_2)
        .build()

    val path = PathProgress(database.path())

    val autosave = GameAutosave(
        RoomSavedGameStore(database.savedGames()),
        CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
        RoomGameLog(database)
    )

    private val settingsScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val settings = SettingsRepository(
        PreferenceDataStoreFactory.create(
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
            scope = settingsScope,
            produceFile = { application.preferencesDataStoreFile("settings") }
        ),
        settingsScope
    )

    /** Seeds of free games. The engine itself never reads a random source. */
    private val random = SecureRandom()

    fun newSeed(): Long = random.nextLong()
}
