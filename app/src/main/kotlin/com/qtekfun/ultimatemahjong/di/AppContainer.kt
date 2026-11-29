// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.di

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.qtekfun.ultimatemahjong.BuildConfig
import com.qtekfun.ultimatemahjong.R
import com.qtekfun.ultimatemahjong.data.AppSettingsBackup
import com.qtekfun.ultimatemahjong.data.BackupStore
import com.qtekfun.ultimatemahjong.data.ClassicLayouts
import com.qtekfun.ultimatemahjong.data.CustomLayouts
import com.qtekfun.ultimatemahjong.data.Documents
import com.qtekfun.ultimatemahjong.data.ExportCache
import com.qtekfun.ultimatemahjong.data.GameAutosave
import com.qtekfun.ultimatemahjong.data.GameDatabase
import com.qtekfun.ultimatemahjong.data.GeneratedLevels
import com.qtekfun.ultimatemahjong.data.ImportedLevels
import com.qtekfun.ultimatemahjong.data.LevelExports
import com.qtekfun.ultimatemahjong.data.LevelSource
import com.qtekfun.ultimatemahjong.data.MIGRATION_1_2
import com.qtekfun.ultimatemahjong.data.PathProgress
import com.qtekfun.ultimatemahjong.data.RoomGameLog
import com.qtekfun.ultimatemahjong.data.RoomSavedGameStore
import com.qtekfun.ultimatemahjong.data.SettingsRepository
import com.qtekfun.ultimatemahjong.data.suggestions
import com.qtekfun.ultimatemahjong.engine.format.AppInfo
import com.qtekfun.ultimatemahjong.engine.format.LevelOrigin
import com.qtekfun.ultimatemahjong.ui.settings.AppLanguage
import com.qtekfun.ultimatemahjong.ui.settings.PerAppLanguage
import java.security.SecureRandom
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** The objects shared by the screens, wired by hand. */
class AppContainer(context: Context) {
    private val application = context.applicationContext

    val classicLayouts = ClassicLayouts(application.assets)

    val levels: LevelSource = GeneratedLevels(classicLayouts) { customLayouts.find(it)?.layout }

    private val database = Room.databaseBuilder(application, GameDatabase::class.java, GameDatabase.NAME)
        .addMigrations(MIGRATION_1_2)
        .build()

    val path = PathProgress(database.path())

    /** Every game played or given up, the latest first (R-STAT-1). */
    val history = database.gameRecords().watchAll()

    /** The difficulty suggested for free mode (R-STAT-4). */
    val suggestedDifficulty = suggestions(database.gameRecords(), database.path())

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

    val imported = ImportedLevels(database.importedLevels())

    val customLayouts = CustomLayouts(database.customLayouts())

    val documents = Documents(application.contentResolver)

    val exportCache = ExportCache(application.cacheDir)

    val appInfo = AppInfo(application.getString(R.string.app_name), BuildConfig.VERSION_NAME)

    val exports = LevelExports(levels, appInfo, ::levelName)

    val backup = BackupStore(
        database,
        AppSettingsBackup(
            settings,
            language = { PerAppLanguage.get().tag },
            setLanguage = { PerAppLanguage.set(AppLanguage.of(it)) }
        ),
        appInfo
    )

    /** The name written in an exported level. */
    private fun levelName(origin: LevelOrigin?): String {
        val path = origin?.pathLevel
        val difficulty = origin?.difficulty
        return when {
            path != null -> application.getString(R.string.path_level, path)
            difficulty != null -> application.getString(R.string.export_name_free, difficulty)
            else -> application.getString(R.string.export_name_other)
        }
    }

    /** The two separate resets of R-STAT-5. */
    suspend fun resetStatistics() = database.gameRecords().deleteAll()

    suspend fun resetPath() = database.path().reset()

    /** Seeds of free games. The engine itself never reads a random source. */
    private val random = SecureRandom()

    fun newSeed(): Long = random.nextLong()
}
