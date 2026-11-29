// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.SavedStateHandle
import com.qtekfun.ultimatemahjong.data.AppSettings
import com.qtekfun.ultimatemahjong.data.ClassicLayouts
import com.qtekfun.ultimatemahjong.data.Documents
import com.qtekfun.ultimatemahjong.data.ExportCache
import com.qtekfun.ultimatemahjong.data.GameMode
import com.qtekfun.ultimatemahjong.data.GameRecord
import com.qtekfun.ultimatemahjong.data.GameResult
import com.qtekfun.ultimatemahjong.data.GeneratedLevels
import com.qtekfun.ultimatemahjong.data.ImportedItem
import com.qtekfun.ultimatemahjong.data.LevelExports
import com.qtekfun.ultimatemahjong.data.NewGame
import com.qtekfun.ultimatemahjong.data.SolvedLevel
import com.qtekfun.ultimatemahjong.data.Statistics
import com.qtekfun.ultimatemahjong.data.UndoMode
import com.qtekfun.ultimatemahjong.data.origin
import com.qtekfun.ultimatemahjong.engine.format.AppInfo
import com.qtekfun.ultimatemahjong.engine.format.BackupPath
import com.qtekfun.ultimatemahjong.engine.format.validation.Backup
import com.qtekfun.ultimatemahjong.engine.model.Board
import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.engine.model.Layout
import com.qtekfun.ultimatemahjong.engine.model.Position
import com.qtekfun.ultimatemahjong.engine.rules.Deal
import com.qtekfun.ultimatemahjong.engine.rules.GameState
import com.qtekfun.ultimatemahjong.ui.about.AboutScreen
import com.qtekfun.ultimatemahjong.ui.about.LICENCE_TAG
import com.qtekfun.ultimatemahjong.ui.about.Licence
import com.qtekfun.ultimatemahjong.ui.about.LicenceScreen
import com.qtekfun.ultimatemahjong.ui.end.EndScreen
import com.qtekfun.ultimatemahjong.ui.end.SolvedSummary
import com.qtekfun.ultimatemahjong.ui.free.FreeSetup
import com.qtekfun.ultimatemahjong.ui.free.FreeSetupActions
import com.qtekfun.ultimatemahjong.ui.free.FreeSetupScreen
import com.qtekfun.ultimatemahjong.ui.free.LayoutPickerScreen
import com.qtekfun.ultimatemahjong.ui.game.GameActions
import com.qtekfun.ultimatemahjong.ui.game.GameScreen
import com.qtekfun.ultimatemahjong.ui.game.GameUiState
import com.qtekfun.ultimatemahjong.ui.home.HomeEntries
import com.qtekfun.ultimatemahjong.ui.home.HomeScreen
import com.qtekfun.ultimatemahjong.ui.home.PathEntry
import com.qtekfun.ultimatemahjong.ui.io.ConfirmDelete
import com.qtekfun.ultimatemahjong.ui.io.ExportDialogs
import com.qtekfun.ultimatemahjong.ui.io.ExportViewModel
import com.qtekfun.ultimatemahjong.ui.io.FILES_LIST_TAG
import com.qtekfun.ultimatemahjong.ui.io.FilesActions
import com.qtekfun.ultimatemahjong.ui.io.FilesScreen
import com.qtekfun.ultimatemahjong.ui.io.ImportDialogs
import com.qtekfun.ultimatemahjong.ui.io.ImportFailure
import com.qtekfun.ultimatemahjong.ui.io.ImportState
import com.qtekfun.ultimatemahjong.ui.io.RestoreDialogs
import com.qtekfun.ultimatemahjong.ui.io.RestoreState
import com.qtekfun.ultimatemahjong.ui.path.PathListScreen
import com.qtekfun.ultimatemahjong.ui.settings.AppLanguage
import com.qtekfun.ultimatemahjong.ui.settings.LanguageChoice
import com.qtekfun.ultimatemahjong.ui.settings.Resets
import com.qtekfun.ultimatemahjong.ui.settings.SettingsScreen
import com.qtekfun.ultimatemahjong.ui.stats.StatisticsActions
import com.qtekfun.ultimatemahjong.ui.stats.StatisticsData
import com.qtekfun.ultimatemahjong.ui.stats.StatisticsScreen
import com.qtekfun.ultimatemahjong.ui.stats.aRecord
import com.qtekfun.ultimatemahjong.ui.theme.UltimateMahjongTheme
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val EN_PORTRAIT = "en-w360dp-h740dp-port-xhdpi"
private const val ES_SMALL = "es-w320dp-h640dp-port-xhdpi"
private const val ES_LANDSCAPE = "es-w740dp-h360dp-land-xhdpi"

private val WIDTHS = mapOf("en" to EN_PORTRAIT, "es" to ES_SMALL, "es-land" to ES_LANDSCAPE)
private val SCALES = listOf(1f, 1.5f, 2f)

/** A row of touching tiles: only the two ends are free. */
private fun row(vararg faces: Face) = Board(Layout(List(faces.size) { Position(it * 2, 0, 0) }), faces.toList())

/**
 * Every screen, at the usual and the large font sizes, in both languages: every control has a name, a touch target of
 * 48 dp and can be brought into view, and no text is cut or broken (R-UI-5).
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class ScreensAccessibilityTest(private val window: String, private val scale: Float) {
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0} x{1}")
        fun parameters(): List<Array<Any>> = WIDTHS.keys.flatMap { window ->
            SCALES.map { arrayOf<Any>(window, it) }
        }
    }

    @get:Rule
    val compose = createComposeRule()

    private val layouts by lazy { ClassicLayouts(RuntimeEnvironment.getApplication().assets) }
    private val spanish get() = window != "en"

    private fun show(screen: @Composable () -> Unit) {
        RuntimeEnvironment.setQualifiers(WIDTHS.getValue(window))
        RuntimeEnvironment.setFontScale(scale)
        compose.setContent { UltimateMahjongTheme { screen() } }
        compose.waitForIdle()
    }

    private fun check(picture: String) {
        compose.savePicture("a11y-$picture-$window-$scale")
        compose.assertControlsAccessible()
        compose.assertTextsWhole()
    }

    private fun click(english: String, es: String) {
        compose.onNodeWithText(if (spanish) es else english).performClick()
        compose.waitForIdle()
    }

    @Test
    fun home() {
        show {
            HomeScreen(
                onFreeMode = {},
                onContinue = {},
                path = PathEntry(128, {}, {}),
                entries = HomeEntries(onSettings = {}, onImport = {}, onStatistics = {})
            )
        }
        check("home")
    }

    @Test
    fun settings() {
        show {
            SettingsScreen(
                AppSettings(undoMode = UndoMode.Limited),
                {},
                LanguageChoice(AppLanguage.System) {},
                onBack = {},
                onAbout = {},
                resets = Resets(statistics = {}, path = {})
            )
        }
        check("settings")
    }

    @Test
    fun resetDialog() {
        show {
            SettingsScreen(
                AppSettings(),
                {},
                LanguageChoice(AppLanguage.System) {},
                onBack = {},
                onAbout = {},
                resets = Resets(statistics = {}, path = {})
            )
        }
        compose.onNodeWithText(if (spanish) "Reiniciar el camino" else "Reset path progress")
            .performScrollTo()
            .performClick()
        compose.waitForIdle()
        check("reset")
    }

    private val history = listOf(
        aRecord(3, mode = GameMode.Path, difficulty = 128).copy(activeMs = 5_025_000, hints = 12, undos = 30),
        aRecord(2, difficulty = 40, layoutId = "classic:turtle").copy(level = "kept"),
        aRecord(1, mode = GameMode.Imported, result = GameResult.NoPairs).copy(level = "kept")
    )

    private fun statistics(records: List<GameRecord>) = show {
        StatisticsScreen(
            data = StatisticsData(Statistics.of(records), records),
            layoutNames = mapOf("classic:turtle" to if (spanish) "Tortuga" else "Turtle"),
            actions = StatisticsActions({}, {}, {})
        )
    }

    @Test
    fun statisticsOverview() {
        statistics(history)
        check("stats")
    }

    @Test
    fun statisticsHistory() {
        statistics(history)
        click("History", "Historial")
        check("history")
    }

    @Test
    fun emptyStatistics() {
        statistics(emptyList())
        check("stats-empty")
    }

    private val filesActions = FilesActions({}, {}, {}, { _, _ -> }, {}, {}, {}, {}, {})

    private val imported = listOf(
        ImportedItem("a", "", tileCount = 144, difficulty = 128, verified = false),
        ImportedItem("b", "Camino 1-10", tileCount = 72, difficulty = null, verified = true)
    )

    @Test
    fun files() {
        show { FilesScreen(imported, filesActions) }
        check("files")
    }

    @Test
    fun customLayouts() {
        val own = listOf(layouts.read("castle2").copy(id = "custom:1"))
        show { FilesScreen(emptyList(), filesActions, layouts = own) }
        compose.onNodeWithTag(FILES_LIST_TAG).performScrollToNode(hasText(if (spanish) "Eliminar" else "Delete"))
        check("custom")
    }

    @Test
    fun backup() {
        show { FilesScreen(emptyList(), filesActions) }
        val restore = if (spanish) "Restaurar copia de seguridad" else "Restore backup"
        compose.onNodeWithTag(FILES_LIST_TAG).performScrollToNode(hasText(restore))
        check("backup")
    }

    @Test
    fun restoreDialog() {
        val backup = Backup(emptyMap(), BackupPath(currentLevel = 128), emptyList(), emptyList(), emptyList())
        show { RestoreDialogs(RestoreState.Confirm(backup), {}, {}) }
        check("restore")
    }

    @Test
    fun deleteDialog() {
        show { ConfirmDelete("Camino 1-10", {}, {}) }
        check("delete")
    }

    @Test
    fun importedLayout() = importing(ImportState.LayoutAdded(144), "import-layout")

    private fun importing(state: ImportState, picture: String) {
        show { ImportDialogs(state, {}, {}) }
        check(picture)
    }

    @Test
    fun importProgress() {
        importing(ImportState.Working(done = 3, total = 500), "import-progress")
    }

    @Test
    fun importFailed() = importing(ImportState.Failed(ImportFailure.FileTooLarge), "import-failed")

    @Test
    fun importDuplicates() = importing(ImportState.Duplicates(emptyList(), null, emptySet(), 12), "import-twice")

    @Test
    fun importDone() = importing(ImportState.Done(added = 12, skipped = 3, unverified = 1), "import-done")

    @Test
    fun exportDialog() {
        val context = RuntimeEnvironment.getApplication()
        val exports = LevelExports(
            GeneratedLevels(layouts),
            AppInfo("UltimateMahjong", "1.0.0"),
            { "Named" },
            { Instant.EPOCH }
        )
        val model = ExportViewModel(
            exports,
            ExportCache(context.cacheDir),
            Documents(context.contentResolver),
            SavedStateHandle(),
            Dispatchers.Unconfined
        )
        show { ExportDialogs(model) }
        compose.runOnUiThread {
            model.level(row(Face.B1, Face.D1, Face.D1, Face.B1), NewGame(difficulty = 3, seed = 9).origin())
        }
        compose.waitForIdle()
        compose.onNodeWithText(if (spanish) "Compartir" else "Share").assertExists()
        check("export")
    }

    @Test
    fun about() {
        show { AboutScreen(onBack = {}, onLicence = {}) }
        check("about")
    }

    @Test
    fun licence() {
        show { LicenceScreen(Licence.Ofl, {}) }
        compose.waitUntil {
            compose.onAllNodesWithTag(LICENCE_TAG).fetchSemanticsNodes().single().children.isNotEmpty()
        }
        compose.savePicture("a11y-licence-$window-$scale")
        compose.assertControlsAccessible()
    }

    @Test
    fun freeSetup() {
        val setup = FreeSetup(layoutId = "turtle", randomSeed = false, seedText = "1234")
        val layout = layouts.read("turtle")
        show { FreeSetupScreen(setup, layout, FreeSetupActions({}, {}, {}, {})) }
        check("free")
    }

    @Test
    fun layoutPicker() {
        val some = listOf("bat", "castle2").map(layouts::read)
        show { LayoutPickerScreen(some, "turtle", {}, {}) }
        check("layouts")
    }

    @Test
    fun pathList() {
        show { PathListScreen(listOf(SolvedLevel(128, 0), SolvedLevel(2, 0)), {}, {}) }
        check("path")
    }

    @Test
    fun emptyPathList() {
        show { PathListScreen(emptyList(), {}, {}) }
        check("path-empty")
    }

    @Test
    fun end() {
        show {
            EndScreen(SolvedSummary(128, 128, 5_025_000, 12, 30), onContinue = {}, onExit = {}, onExport = {})
        }
        check("end")
        val title = if (spanish) "Nivel 128 resuelto" else "Level 128 solved"
        compose.onNodeWithText(title).assertExists()
    }

    private fun game(board: Board): GameUiState.Playing {
        val game = GameState.start(Deal(board))
        return GameUiState.Playing(game, canUndo = true, canRedo = true, undoAllowed = true)
    }

    private val actions = GameActions({}, {}, {}, {}, {}, {})

    /** The tiles of the board are smaller than a touch target; it has zoom instead (R-UI-5). */
    private fun checkGame(picture: String) {
        compose.savePicture("a11y-$picture-$window-$scale")
        compose.assertTextsWhole()
    }

    @Test
    fun gameControls() {
        val state = game(row(Face.B1, Face.D1, Face.D1, Face.B1))
        show { GameScreen(state, actions) }
        checkGame("game")
        val controls = if (spanish) {
            listOf("Salir", "Exportar", "Reiniciar", "Deshacer", "Pista", "Rehacer")
        } else {
            listOf("Exit", "Export", "Restart", "Undo", "Hint", "Redo")
        }
        val minimum = with(compose.density) { 48 * density } - 1.5f
        controls.forEach { name ->
            val node = compose.onNode(hasText(name)).fetchSemanticsNode()
            val seen = node.boundsInRoot
            assertTrue("$name cut", seen.width >= node.size.width - 1.5f && seen.height >= node.size.height - 1.5f)
            val target = node.touchBoundsInRoot
            assertTrue("$name is ${target.size}", target.width >= minimum && target.height >= minimum)
        }
    }

    @Test
    fun restartDialog() {
        val state = game(row(Face.B1, Face.D1, Face.D1, Face.B1))
        show { GameScreen(state, actions) }
        click("Restart", "Reiniciar")
        checkGame("restart")
        compose.onNodeWithText(if (spanish) "Empezar de nuevo" else "Start again").assertExists()
    }

    @Test
    fun stuckDialog() {
        // The two ends do not match and the rest is blocked.
        val state = game(row(Face.B1, Face.C1, Face.D1, Face.C1))
        show { GameScreen(state, actions) }
        checkGame("stuck")
        val title = if (spanish) "No quedan parejas" else "No pairs left"
        // Screen readers announce the dialog by this name.
        val named = SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, title)
        assertEquals(1, compose.onAllNodes(named).fetchSemanticsNodes().size)
    }
}
