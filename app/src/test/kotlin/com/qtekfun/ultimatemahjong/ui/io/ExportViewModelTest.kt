// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.io

import android.content.Intent
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import com.qtekfun.ultimatemahjong.FakeDocuments
import com.qtekfun.ultimatemahjong.data.ClassicLayouts
import com.qtekfun.ultimatemahjong.data.Documents
import com.qtekfun.ultimatemahjong.data.ExportCache
import com.qtekfun.ultimatemahjong.data.GameRecord
import com.qtekfun.ultimatemahjong.data.GameResult
import com.qtekfun.ultimatemahjong.data.GeneratedLevels
import com.qtekfun.ultimatemahjong.data.LevelExports
import com.qtekfun.ultimatemahjong.data.NewGame
import com.qtekfun.ultimatemahjong.data.PlayTime
import com.qtekfun.ultimatemahjong.data.origin
import com.qtekfun.ultimatemahjong.engine.format.AppInfo
import com.qtekfun.ultimatemahjong.engine.format.validation.LevelImport
import com.qtekfun.ultimatemahjong.engine.format.validation.LevelImportResult
import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.engine.rules.Deal
import com.qtekfun.ultimatemahjong.engine.rules.GameState
import com.qtekfun.ultimatemahjong.ui.game.rowOf
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

// covers R-EXP-1 R-EXP-3 R-STAT-3
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExportViewModelTest {
    private val context = RuntimeEnvironment.getApplication()
    private val dispatcher = UnconfinedTestDispatcher()
    private val levels = GeneratedLevels(ClassicLayouts(context.assets))
    private val exports = LevelExports(
        levels,
        AppInfo("UltimateMahjong", "1.0.0"),
        { "Named" },
        { Instant.parse("2026-11-29T10:00:00.500Z") }
    )
    private val cache = ExportCache(context.cacheDir)
    private val saved = SavedStateHandle()
    private val board = rowOf(Face.B1, Face.D1, Face.D1, Face.B1)
    private val origin = NewGame(difficulty = 3, seed = 9).origin()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        FakeDocuments.install()
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun model() = ExportViewModel(exports, cache, Documents(context.contentResolver), saved, dispatcher)

    private fun ready(model: ExportViewModel) = model.state.value as ExportState.Ready

    private fun read(text: String) = (LevelImport().read(text) as LevelImportResult.Success).levels.single()

    @Test
    fun aLevelIsPreparedAndWrittenToTheChosenDocument() {
        val model = model()
        model.level(board, origin)
        val file = ready(model).file
        assertEquals("ultimatemahjong-free-d3-0x0000000000000009.json", file.name)

        model.chooseDocument(file)
        assertEquals(ExportState.Idle, model.state.value)
        // A longer old content must not survive.
        val target = FakeDocuments.holding("out.json", "x".repeat(10_000))
        // The app was closed while the picker was open: only the saved state is left.
        model().save(target)

        val level = read(FakeDocuments.file(target).readText())
        assertEquals(board, level.board)
        assertEquals(origin, level.document.origin)
        assertEquals("Named", level.document.name)
        assertEquals("2026-11-29T10:00:00Z", level.document.createdAt)
    }

    @Test
    fun leavingThePickerWritesNothing() {
        val model = model()
        model.level(board, origin)
        model.chooseDocument(ready(model).file)

        model.save(null)
        model.save(FakeDocuments.uri("never.json"))

        assertEquals(ExportState.Idle, model.state.value)
        assertFalse(FakeDocuments.file(FakeDocuments.uri("never.json")).exists())
    }

    @Test
    fun aDocumentThatCannotBeWrittenIsReported() {
        val model = model()
        model.level(board, origin)
        model.chooseDocument(ready(model).file)

        model.save(Uri.parse("content://no.such.provider/file"))

        assertEquals(ExportState.Failed, model.state.value)
        model.dismiss()
        assertEquals(ExportState.Idle, model.state.value)
    }

    @Test
    fun aFileClearedFromTheCacheIsReported() {
        val model = model()
        model.level(board, origin)
        val file = ready(model).file
        model.chooseDocument(file)
        file.delete()

        model.save(FakeDocuments.uri("late.json"))

        assertEquals(ExportState.Failed, model.state.value)
    }

    private fun recordOf(game: NewGame): GameRecord {
        val played = GameState.start(Deal(levels.board(game)))
        return GameRecord.of(played, game.origin(), PlayTime(1, 2, 3), GameResult.Won)
    }

    @Test
    fun aGameOfTheHistoryCanBeExported() {
        val free = NewGame(difficulty = 2, seed = 5)
        val path = levels.resolve(NewGame.path(2))
        val model = model()

        model.record(recordOf(free))
        assertEquals(levels.board(free), read(ready(model).file.readText()).board)

        // A path level is not stored: it is generated again.
        val record = recordOf(path)
        assertNull(record.level)
        model.record(record)
        assertEquals(levels.board(path), read(ready(model).file.readText()).board)
    }

    @Test
    fun aGameThatCannotBeMadeAgainIsReported() {
        val record = recordOf(levels.resolve(NewGame.path(1)))
        val model = model()

        for (broken in listOf(record.copy(generatorVersion = 1), record.copy(seed = "0x1"), record.copy(level = "{"))) {
            assertNull(exports.record(broken))
        }
        model.record(record.copy(generatorVersion = 1))

        assertEquals(ExportState.Failed, model.state.value)
    }

    @Test
    fun theShareSheetGetsOneReadableFileAndNothingElse() {
        val model = model()
        model.level(board, origin)

        val chooser = shareIntent(context, ready(model).file)

        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        val send = chooser.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)!!
        assertEquals(Intent.ACTION_SEND, send.action)
        assertEquals("application/json", send.type)
        assertNotNull(send.clipData)
        val uri = send.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)!!
        assertEquals("${context.packageName}.exports", uri.authority)
        assertTrue(uri.path!!.endsWith(ready(model).file.name))
        assertTrue(send.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        assertEquals(0, send.flags and Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
    }

    @Test(expected = IllegalArgumentException::class)
    fun theFileProviderShowsNothingOutsideTheExportFolder() {
        val outside = context.cacheDir.resolve("other.json").apply { writeText("{}") }

        shareIntent(context, outside)
    }
}
