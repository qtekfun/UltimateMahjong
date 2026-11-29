// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.data

import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.qtekfun.ultimatemahjong.engine.rules.UndoPolicy
import com.qtekfun.ultimatemahjong.ui.board.BoardStyle
import com.qtekfun.ultimatemahjong.ui.board.TileTheme
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

// covers R-HELP-3 R-AA-4 R-UI-2 R-UI-3 R-MODE-7. Plain JVM tests: nothing here has a main thread to block.
class SettingsRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val everythingChanged = AppSettings(
        undoMode = UndoMode.Limited,
        undoLimit = 10,
        tileTheme = TileTheme.HighContrast,
        indexLabels = true,
        dimBlocked = true,
        largeBoards = true,
        tileSound = true,
        haptics = false,
        themeMode = ThemeMode.Dark,
        dynamicColor = true
    )

    /** Runs [block] on the settings in [file], and closes the store so that the file can be opened again. */
    private fun <T> open(file: File, block: suspend (SettingsRepository) -> T): T = runBlocking {
        val job = Job()
        val scope = CoroutineScope(job + Dispatchers.IO)
        val store = PreferenceDataStoreFactory.create(
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
            scope = scope,
            produceFile = { file }
        )
        try {
            block(SettingsRepository(store, scope))
        } finally {
            job.cancelAndJoin()
        }
    }

    private val file get() = File(folder.root, "settings.preferences_pb")

    private suspend fun SettingsRepository.current() = settings.filterNotNull().first()

    @Test
    fun theDefaultsAreQuietAndHelpFree() {
        val defaults = open(file) { it.current() }

        assertEquals(AppSettings(), defaults)
        assertEquals(UndoPolicy.Unlimited, defaults.undoPolicy)
        assertEquals(BoardStyle(TileTheme.Classic, indexLabels = false, dimBlocked = false), defaults.boardStyle)
        assertEquals(false, defaults.tileSound)
        assertEquals(true, defaults.haptics)
        assertEquals(false, defaults.dynamicColor)
        assertEquals(false, defaults.largeBoards)
        assertEquals(ThemeMode.System, defaults.themeMode)
    }

    @Test
    fun everySettingIsKept() {
        open(file) { repository ->
            repository.update { everythingChanged }.join()
            assertEquals(everythingChanged, repository.settings.first { it == everythingChanged })
        }

        assertEquals(everythingChanged, open(file) { it.current() })
    }

    @Test
    fun changesApplyOneOnTopOfAnother() {
        val settings = open(file) { repository ->
            repository.update { it.copy(tileSound = true) }.join()
            repository.update { it.copy(haptics = false) }.join()
            repository.settings.filterNotNull().first { !it.haptics }
        }

        assertEquals(AppSettings(tileSound = true, haptics = false), settings)
    }

    @Test
    fun aDamagedFileGivesTheDefaults() {
        file.writeText("not a preferences file")

        assertEquals(AppSettings(), open(file) { it.current() })
    }

    @Test
    fun unknownStoredValuesGiveTheDefaults() {
        val stored = preferencesOf(
            stringPreferencesKey("undoMode") to "SOMETIMES",
            intPreferencesKey("undoLimit") to 7,
            stringPreferencesKey("tileTheme") to "NEON",
            stringPreferencesKey("themeMode") to ""
        )

        assertEquals(AppSettings(), stored.toSettings())
    }

    @Test
    fun theUndoSettingBecomesAPolicy() {
        assertEquals(UndoPolicy.Off, AppSettings(undoMode = UndoMode.Off).undoPolicy)
        UNDO_LIMITS.forEach {
            assertEquals(UndoPolicy.Limited(it), AppSettings(undoMode = UndoMode.Limited, undoLimit = it).undoPolicy)
        }
    }

    @Test
    fun theThemeModeOverridesTheSystem() {
        assertEquals(true, ThemeMode.System.isDark(true))
        assertEquals(false, ThemeMode.System.isDark(false))
        assertEquals(false, ThemeMode.Light.isDark(true))
        assertEquals(true, ThemeMode.Dark.isDark(false))
    }
}
