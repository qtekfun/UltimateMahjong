// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.io

import android.net.Uri
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import com.qtekfun.ultimatemahjong.FakeDocuments
import com.qtekfun.ultimatemahjong.data.AppSettings
import com.qtekfun.ultimatemahjong.data.AppSettingsBackup
import com.qtekfun.ultimatemahjong.data.BackupStore
import com.qtekfun.ultimatemahjong.data.Documents
import com.qtekfun.ultimatemahjong.data.GameDatabase
import com.qtekfun.ultimatemahjong.data.GameRecord
import com.qtekfun.ultimatemahjong.data.GameResult
import com.qtekfun.ultimatemahjong.data.NewGame
import com.qtekfun.ultimatemahjong.data.PlayTime
import com.qtekfun.ultimatemahjong.data.SettingsRepository
import com.qtekfun.ultimatemahjong.data.ThemeMode
import com.qtekfun.ultimatemahjong.data.UndoMode
import com.qtekfun.ultimatemahjong.data.asText
import com.qtekfun.ultimatemahjong.data.customLayoutEntity
import com.qtekfun.ultimatemahjong.data.importedEntity
import com.qtekfun.ultimatemahjong.data.origin
import com.qtekfun.ultimatemahjong.data.settingsOfText
import com.qtekfun.ultimatemahjong.engine.format.AppInfo
import com.qtekfun.ultimatemahjong.engine.format.LevelOrigin
import com.qtekfun.ultimatemahjong.engine.format.levelId
import com.qtekfun.ultimatemahjong.engine.format.validation.BackedUpLevel
import com.qtekfun.ultimatemahjong.engine.format.validation.ImportProblem
import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.engine.model.Layout
import com.qtekfun.ultimatemahjong.engine.model.Position
import com.qtekfun.ultimatemahjong.engine.rules.Deal
import com.qtekfun.ultimatemahjong.engine.rules.GameState
import com.qtekfun.ultimatemahjong.ui.board.TileTheme
import com.qtekfun.ultimatemahjong.ui.game.rowOf
import java.io.File
import java.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

private val CHANGED = AppSettings(
    undoMode = UndoMode.Limited,
    undoLimit = 5,
    tileTheme = TileTheme.HighContrast,
    indexLabels = true,
    dimBlocked = true,
    largeBoards = true,
    tileSound = true,
    haptics = false,
    themeMode = ThemeMode.Dark,
    dynamicColor = true
)

// covers R-EXP-6
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackupTest {
    private val context = RuntimeEnvironment.getApplication()
    private val dispatcher = UnconfinedTestDispatcher()

    /** One app: its database, settings and language. */
    private inner class Install(name: String) {
        val database = Room.inMemoryDatabaseBuilder(context, GameDatabase::class.java).build()
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val settings = SettingsRepository(
            PreferenceDataStoreFactory.create(scope = scope) {
                File(context.filesDir, "$name-${System.nanoTime()}.preferences_pb")
            },
            scope
        )
        var language = ""
        val languagesSet = mutableListOf<String>()
        private val settingsBackup = AppSettingsBackup(
            settings,
            language = { language },
            setLanguage = {
                language = it
                languagesSet += it
            },
            main = dispatcher
        )
        val store = BackupStore(database, settingsBackup, AppInfo("UltimateMahjong", "1.0.0")) {
            Instant.parse("2026-11-29T23:30:00Z")
        }

        fun close() {
            database.close()
            scope.cancel()
        }
    }

    private val old = Install("old")
    private val new = Install("new")
    private val documents = Documents(context.contentResolver)

    private val board = rowOf(Face.B1, Face.D1, Face.D1, Face.B1)
    private val layout = Layout((0..3).map { Position(it * 2, 0, 0) })

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        FakeDocuments.install()
    }

    @After
    fun tearDown() {
        old.close()
        new.close()
        Dispatchers.resetMain()
    }

    private fun record(game: NewGame, result: GameResult) =
        GameRecord.of(GameState.start(Deal(board)), game.origin(), PlayTime(10, 20, 5), result)

    private suspend fun fill(install: Install) {
        install.database.path().solve(1, 100)
        install.database.path().solve(2, 200)
        install.database.gameRecords().insert(record(NewGame.path(2), GameResult.Won))
        install.database.gameRecords().insert(record(NewGame(3, 9, "custom:ab12"), GameResult.NoPairs))
        val other = rowOf(Face.C1, Face.C1)
        install.database.importedLevels().upsert(
            listOf(
                importedEntity(BackedUpLevel(levelId(board), board, "Mine", null, false, null), 1234),
                importedEntity(BackedUpLevel(levelId(other), other, "", LevelOrigin("custom"), true, null), 99)
            )
        )
        install.database.customLayouts().upsert(customLayoutEntity(layout, "Row"))
        install.settings.update { CHANGED }.join()
        install.language = "es"
    }

    /** Everything a backup carries, as it is now. */
    private suspend fun data(install: Install): List<Any?> {
        val dao = install.database.backup()
        return listOf(
            dao.games().map { it.copy(id = 0) },
            dao.progress(),
            dao.solved(),
            dao.imported(),
            dao.layouts(),
            install.settings.stored(),
            install.language
        )
    }

    private suspend fun backup(from: Install): Uri {
        val file = from.store.export()!!
        assertEquals("ultimatemahjong-backup-2026-11-29.json", file.name)
        return FakeDocuments.holding("backup.json", file.text)
    }

    private suspend fun RestoreViewModel.settled() =
        state.first { it != RestoreState.Reading && it != RestoreState.Restoring }

    private fun model(install: Install) = RestoreViewModel(documents, install.store, dispatcher)

    @Test
    fun aBackupBringsEverythingBackAndReplacesWhatWasThere() = runTest(dispatcher) {
        fill(old)
        val uri = backup(old)
        new.database.path().solve(9, 900)
        new.database.gameRecords().insert(record(NewGame(1, 1), GameResult.Exited))
        new.database.customLayouts().upsert(customLayoutEntity(Layout(layout.positions.take(2)), "Gone"))
        val before = data(new)
        val model = model(new)

        model.open(uri)
        val question = model.settled() as RestoreState.Confirm
        assertEquals(3, question.backup.path.currentLevel)
        assertEquals(2, question.backup.games.size)
        assertEquals(2, question.backup.levels.size)
        assertEquals(1, question.backup.layouts.size)
        // Nothing changes before the player agrees.
        assertEquals(before, data(new))

        model.confirm()

        assertEquals(RestoreState.Done, model.settled())
        assertEquals(data(old), data(new))
        assertEquals(listOf("es"), new.languagesSet)

        // Restoring the same again leaves the language alone.
        model.open(uri)
        model.settled()
        model.confirm()
        model.settled()
        assertEquals(listOf("es"), new.languagesSet)
        assertEquals(data(old), data(new))
    }

    @Test
    fun theBackupOfAnEmptyAppEmptiesTheApp() = runTest(dispatcher) {
        val uri = backup(old)
        fill(new)
        val model = model(new)

        model.open(uri)
        model.settled()
        model.confirm()
        model.settled()

        assertEquals(data(old), data(new))
    }

    @Test
    fun leavingTheQuestionChangesNothing() = runTest(dispatcher) {
        fill(old)
        val model = model(new)
        model.open(backup(old))
        model.settled()

        model.dismiss()
        model.confirm()
        model.open(null)

        assertEquals(RestoreState.Idle, model.state.value)
        assertTrue(new.database.backup().games().isEmpty())
    }

    @Test
    fun aWrongFileIsRefused() = runTest(dispatcher) {
        val model = model(new)

        model.open(FakeDocuments.holding("bad.json", "{}"))
        val failed = model.settled() as RestoreState.Failed
        assertEquals(ImportFailure.Invalid(ImportProblem.UnknownFormat), failed.failure)

        model.open(Uri.parse("content://no.such.provider/x"))
        assertEquals(RestoreState.Failed(ImportFailure.Unreadable), model.settled())
        model.dismiss()
        model.unavailable()
        assertEquals(RestoreState.Failed(ImportFailure.Unreadable), model.state.value)
    }

    @Test
    fun settingsSurviveTheirTextForm() {
        assertEquals(CHANGED, settingsOfText(CHANGED.asText()))
        assertEquals(AppSettings(), settingsOfText(AppSettings().asText()))
        val damaged = mapOf("undoLimit" to "many", "haptics" to "no", "tileTheme" to "PINK", "other" to "1")
        assertEquals(AppSettings(), settingsOfText(damaged))
    }

    @Test
    fun aBackupWithoutSettingsKeepsThem() = runTest(dispatcher) {
        new.settings.update { CHANGED }.join()
        val text = """{"format":"ultimatemahjong-backup","formatVersion":1}"""
        val model = model(new)

        model.open(FakeDocuments.holding("bare.json", text))
        model.settled()
        model.confirm()
        model.settled()

        assertEquals(CHANGED, new.settings.stored())
        assertTrue(new.languagesSet.isEmpty())
    }
}
