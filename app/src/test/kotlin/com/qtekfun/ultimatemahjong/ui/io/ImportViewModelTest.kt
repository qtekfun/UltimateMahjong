// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.io

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import com.qtekfun.ultimatemahjong.FakeDocuments
import com.qtekfun.ultimatemahjong.data.ClassicLayouts
import com.qtekfun.ultimatemahjong.data.CustomLayouts
import com.qtekfun.ultimatemahjong.data.Documents
import com.qtekfun.ultimatemahjong.data.ExportCache
import com.qtekfun.ultimatemahjong.data.GameDatabase
import com.qtekfun.ultimatemahjong.data.GeneratedLevels
import com.qtekfun.ultimatemahjong.data.ImportedLevelEntity
import com.qtekfun.ultimatemahjong.data.ImportedLevels
import com.qtekfun.ultimatemahjong.data.LevelExports
import com.qtekfun.ultimatemahjong.data.Library
import com.qtekfun.ultimatemahjong.data.NewGame
import com.qtekfun.ultimatemahjong.data.origin
import com.qtekfun.ultimatemahjong.engine.format.AppInfo
import com.qtekfun.ultimatemahjong.engine.format.LevelOrigin
import com.qtekfun.ultimatemahjong.engine.format.validation.ImportProblem
import com.qtekfun.ultimatemahjong.engine.model.Board
import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.ui.game.rowOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

// covers R-EXP-1 R-EXP-2 R-EXP-3 R-EXP-4
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ImportViewModelTest {
    private val context = RuntimeEnvironment.getApplication()
    private val dispatcher = UnconfinedTestDispatcher()
    private val database = Room.inMemoryDatabaseBuilder(context, GameDatabase::class.java).build()
    private var now = 1000L
    private val imported = ImportedLevels(database.importedLevels()) { now++ }
    private val layouts = CustomLayouts(database.customLayouts())
    private val library = Library(imported, layouts)
    private val documents = Documents(context.contentResolver)
    private val levels = GeneratedLevels(ClassicLayouts(context.assets))
    private val exports = LevelExports(levels, AppInfo("UltimateMahjong", "1.0.0"), { "Named" })

    private val board = rowOf(Face.B1, Face.D1, Face.D1, Face.B1)
    private val other = rowOf(Face.C1, Face.C2, Face.C2, Face.C1)

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        FakeDocuments.install()
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    private fun model() = ImportViewModel(documents, library, dispatcher)

    /** Imports [uri] and waits for the outcome. */
    private suspend fun ImportViewModel.importing(uri: Uri): ImportState {
        levels(uri)
        return settled()
    }

    private suspend fun ImportViewModel.settled() = state.first { it !is ImportState.Working }

    /** Exports with the export screen's own steps to a document of the test. */
    private suspend fun export(name: String, start: ExportViewModel.() -> Unit): Uri {
        val model = ExportViewModel(exports, ExportCache(context.cacheDir), documents, SavedStateHandle(), dispatcher)
        model.start()
        val ready = model.state.first { it !is ExportState.Working } as ExportState.Ready
        model.chooseDocument(ready.file)
        val uri = FakeDocuments.uri(name)
        FakeDocuments.file(uri).createNewFile()
        model.save(uri)
        // The write is a coroutine of its own: importing before it ends would read an empty document.
        model.viewModelScope.coroutineContext.job.children.toList().joinAll()
        return uri
    }

    private fun document(name: String, text: String) = FakeDocuments.holding(name, text)

    private fun level(positions: String, tiles: String) =
        """{"format":"ultimatemahjong-level","formatVersion":1,"board":{"positions":$positions,"tiles":$tiles}}"""

    private suspend fun ImportViewModel.opened(id: String): Pair<Board, LevelOrigin> {
        val result = CompletableDeferred<Pair<Board, LevelOrigin>>()
        open(id) { board, origin -> result.complete(board to origin) }
        return result.await()
    }

    @Test
    fun anExportedLevelComesBackAsItWas() = runTest(dispatcher) {
        val origin = NewGame(difficulty = 3, seed = 9).origin()
        val uri = export("one.json") { level(board, origin) }
        val model = model()

        assertEquals(ImportState.Done(added = 1, skipped = 0, unverified = 0), model.importing(uri))

        val item = imported.items.first().single()
        assertEquals("Named", item.name)
        assertEquals(4, item.tileCount)
        assertEquals(3, item.difficulty)
        assertTrue(item.verified)
        val (opened, from) = model.opened(item.id)
        assertEquals(board, opened)
        // It is a game of an imported level, and still says how it was generated.
        assertEquals(origin.copy(mode = "imported"), from)

        // Exported again from the list, it is the same level.
        val again = export("again.json") { file { imported.file(item.id)?.let { stored(it) } } }
        model.delete(item.id)
        imported.items.first { it.isEmpty() }
        assertEquals(ImportState.Done(1, 0, 0), model.importing(again))
        assertEquals(item, imported.items.first().single())
    }

    @Test
    fun aPackOfPathLevelsComesBackAndNeverMovesThePathOn() = runTest(dispatcher) {
        val uri = export("pack.json") { pack(1, 3, "Path 1–3") }
        val model = model()

        assertEquals(ImportState.Done(3, 0, 0), model.importing(uri))

        val items = imported.items.first()
        assertEquals(listOf(1, 2, 3), items.map { it.difficulty })
        assertEquals(listOf("Named", "Named", "Named"), items.map { it.name })
        val (opened, from) = model.opened(items[1].id)
        assertEquals(levels.board(levels.resolve(NewGame.path(2))), opened)
        assertEquals("imported", from.mode)
        assertNull(from.pathLevel)
    }

    @Test
    fun unnamedLevelsOfAPackTakeItsName() = runTest(dispatcher) {
        val one = level("[[0,0,0],[2,0,0]]", """["B1","B1"]""")
        val two = level("[[0,0,0],[2,0,0]]", """["B2","B2"]""")
        val pack = """{"format":"ultimatemahjong-pack","formatVersion":1,"name":"Mine","levels":[$one,$two]}"""
        val model = model()

        model.importing(document("pack.json", pack))
        model.importing(document("one.json", level("[[0,0,0],[2,0,0]]", """["B3","B3"]""")))

        val items = imported.items.first()
        assertEquals(listOf("", "Mine 1", "Mine 2"), items.map { it.name })
        assertEquals("imported", model.opened(items.first().id).second.mode)
    }

    @Test
    fun duplicatesAreOfferedToBeSkippedOrReplaced() = runTest(dispatcher) {
        val first = export("first.json") { level(board, null) }
        val model = model()
        model.importing(first)
        val one = level("[[0,0,0],[2,0,0],[4,0,0],[6,0,0]]", """["B1","D1","D1","B1"]""")
        val two = level("[[0,0,0],[2,0,0],[4,0,0],[6,0,0]]", """["C1","C2","C2","C1"]""")
        val pack = """{"format":"ultimatemahjong-pack","formatVersion":1,"levels":[$one,$two,$two]}"""
        val uri = document("pack.json", pack)

        val question = model.importing(uri) as ImportState.Duplicates
        assertEquals(1, question.duplicates)
        model.duplicates(replace = false)

        assertEquals(ImportState.Done(added = 1, skipped = 1, unverified = 0), model.settled())
        assertEquals(setOf("Named", ""), imported.items.first().map { it.name }.toSet())

        assertEquals(2, (model.importing(uri) as ImportState.Duplicates).duplicates)
        model.duplicates(replace = true)
        assertEquals(ImportState.Done(added = 2, skipped = 0, unverified = 0), model.settled())
        assertEquals(setOf(""), imported.items.first().map { it.name }.toSet())

        model.importing(uri)
        model.dismiss()
        assertEquals(ImportState.Idle, model.state.value)
        model.duplicates(replace = true)
        assertEquals(ImportState.Idle, model.state.value)
    }

    @Test
    fun aLevelThatCouldNotBeCheckedIsMarked() = runTest(dispatcher) {
        val model = ImportViewModel(documents, library, dispatcher, solverBudget = 0)
        val uri = export("one.json") { level(other, null) }

        assertEquals(ImportState.Done(added = 1, skipped = 0, unverified = 1), model.importing(uri))
        assertEquals(false, imported.items.first().single().verified)
    }

    private fun problem(state: ImportState) = ((state as ImportState.Failed).failure as ImportFailure.Invalid).problem

    @Test
    fun hostileFilesAreRefusedWithoutHarm() = runTest(dispatcher) {
        val model = model()
        val bad = mapOf(
            "" to ImportProblem.NotJson,
            "\u0000\u0001ZIP" to ImportProblem.NotJson,
            "[".repeat(100_000) to ImportProblem.NotJson,
            "{\"format\":\"ultimatemahjong-level\"" to ImportProblem.NotJson,
            "{}" to ImportProblem.UnknownFormat,
            """{"format":"ultimatemahjong-level","formatVersion":2}""" to ImportProblem.NewerVersion(2),
            """{"format":"ultimatemahjong-level","formatVersion":1}""" to ImportProblem.Malformed,
            level("[[0,0,0]]", """["B1","B1"]""") to ImportProblem.SizeMismatch(1, 2),
            level("[[0,0],[2,0,0]]", """["B1","B1"]""") to ImportProblem.BadPosition(0),
            level("[[0,0,0],[2,0,0]]", """["B1","XX"]""") to ImportProblem.UnknownFace(1, "XX"),
            level("[[0,0,0],[0,0,1]]", """["B1","B1"]""") to ImportProblem.Unsolvable
        )

        for ((text, expected) in bad) {
            assertEquals(text.take(80), expected, problem(model.importing(document("bad.json", text))))
        }
        assertTrue(imported.items.first().isEmpty())
    }

    @Test
    fun filesThatAreTooLargeOrCannotBeReadAreRefused() = runTest(dispatcher) {
        val model = model()

        val large = document("large.json", " ".repeat(MAX_LEVEL_FILE_BYTES + 1))
        assertEquals(ImportState.Failed(ImportFailure.FileTooLarge), model.importing(large))
        val missing = Uri.parse("content://no.such.provider/x")
        assertEquals(ImportState.Failed(ImportFailure.Unreadable), model.importing(missing))
        model.dismiss()
        model.levels(null)
        assertEquals(ImportState.Idle, model.state.value)
        model.unavailable()
        assertEquals(ImportState.Failed(ImportFailure.Unreadable), model.state.value)
    }

    @Test
    fun aStoredLevelThatIsDamagedIsLeftAlone() = runTest(dispatcher) {
        database.importedLevels().upsert(listOf(ImportedLevelEntity("x", "Broken", "{", true, 1)))

        assertTrue(imported.items.first().isEmpty())
        assertNull(imported.open("x"))
        assertNull(imported.open("nothing"))
    }
}
