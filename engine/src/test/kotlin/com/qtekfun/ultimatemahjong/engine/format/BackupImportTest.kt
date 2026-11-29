// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.format

import com.qtekfun.ultimatemahjong.engine.format.validation.BackupImport
import com.qtekfun.ultimatemahjong.engine.format.validation.BackupImportResult
import com.qtekfun.ultimatemahjong.engine.format.validation.BackupSection
import com.qtekfun.ultimatemahjong.engine.format.validation.ImportProblem
import com.qtekfun.ultimatemahjong.engine.model.Board
import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.engine.model.Layout
import com.qtekfun.ultimatemahjong.engine.model.Position
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import org.junit.jupiter.api.Test

private val ROW = (0..1).map { Position(it * 2, 0, 0) }
private val BOARD = Board(Layout(ROW), listOf(Face.B3, Face.B3))
private val APP = AppInfo("UltimateMahjong", "1.2.3")

private val LEVEL = exportedLevel(BOARD, LevelOrigin(type = "custom"), "Mine", "2026-11-29T10:00:00Z", APP)
    .copy(verified = true)

private val GAME = BackupGame(
    mode = "free",
    difficulty = 3,
    generatorVersion = 3,
    seed = formatSeed(7),
    layoutId = "classic:turtle",
    tileCount = 2,
    startedAt = 1,
    endedAt = 2,
    activeMs = 1,
    hints = 0,
    undos = 0,
    result = "won",
    level = LevelJson.encode(LEVEL)
)

private val LAYOUT = LayoutDocument(
    format = LayoutDocument.FORMAT,
    formatVersion = LayoutDocument.VERSION,
    id = "x",
    name = mapOf("en" to "Row"),
    source = "test",
    license = "",
    attribution = "",
    positions = ROW.toTriples()
)

private val BACKUP = BackupDocument(
    format = BackupDocument.FORMAT,
    formatVersion = BackupDocument.VERSION,
    createdAt = "2026-11-29T10:00:00Z",
    app = APP,
    settings = mapOf("haptics" to "false"),
    path = BackupPath(3, 2, listOf(BackupSolved(1, 10), BackupSolved(2, 20))),
    games = listOf(GAME, GAME.copy(mode = "path", pathLevel = 2, level = null, result = "noPairs")),
    imported = listOf(LEVEL),
    customLayouts = listOf(LAYOUT)
)

// covers R-EXP-6
class BackupImportTest {
    private fun read(backup: BackupDocument) = BackupImport.read(BackupJson.encode(backup))

    private fun problem(backup: BackupDocument) = read(backup).shouldBeInstanceOf<BackupImportResult.Rejected>().problem

    private fun inSection(backup: BackupDocument) = problem(backup).shouldBeInstanceOf<ImportProblem.InBackup>()

    @Test
    fun `a backup reads back as it was written`() {
        val backup = read(BACKUP).shouldBeInstanceOf<BackupImportResult.Success>().backup

        backup.settings shouldBe BACKUP.settings
        backup.path shouldBe BACKUP.path
        backup.games.map { it.game } shouldBe BACKUP.games
        backup.games.map { it.board } shouldBe listOf(BOARD, null)
        backup.levels.single().board shouldBe BOARD
        backup.levels.single().name shouldBe "Mine"
        backup.levels.single().verified shouldBe true
        backup.levels.single().importedAt shouldBe "2026-11-29T10:00:00Z"
        backup.layouts.single().name shouldBe "Row"
        backup.layouts.single().layout shouldBe Layout(ROW)
    }

    @Test
    fun `an empty backup is valid and repeated entries are kept once`() {
        val empty = BackupDocument(BackupDocument.FORMAT, 1)
        read(empty).shouldBeInstanceOf<BackupImportResult.Success>().backup.games shouldBe emptyList()

        val twice = BACKUP.copy(imported = listOf(LEVEL, LEVEL), customLayouts = listOf(LAYOUT, LAYOUT))
        val backup = read(twice).shouldBeInstanceOf<BackupImportResult.Success>().backup

        backup.levels.size shouldBe 1
        backup.layouts.size shouldBe 1
    }

    @Test
    fun `other files are refused`() {
        BackupImport.read("nonsense") shouldBe BackupImportResult.Rejected(ImportProblem.NotJson)
        BackupImport.read(LevelJson.encode(LEVEL)) shouldBe
            BackupImportResult.Rejected(ImportProblem.UnknownFormat)
        problem(BACKUP.copy(formatVersion = 2)) shouldBe ImportProblem.NewerVersion(2)
        BackupImport.read("{\"format\":\"ultimatemahjong-backup\",\"formatVersion\":1,\"games\":3}") shouldBe
            BackupImportResult.Rejected(ImportProblem.Malformed)
        BackupImport.fits(BackupJson.encode(BACKUP)) shouldBe true
        BackupImport.fits("{\"a\":[" + "1,".repeat(3_000_001) + "1]}") shouldBe false
    }

    @Test
    fun `a wrong path is refused`() {
        val wrong = listOf(
            BackupPath(currentLevel = 0),
            BackupPath(highestSolved = -1),
            BackupPath(currentLevel = Int.MAX_VALUE),
            BackupPath(solved = listOf(BackupSolved(0, 1))),
            BackupPath(solved = listOf(BackupSolved(1, -1)))
        )
        for (path in wrong) {
            inSection(BACKUP.copy(path = path)).section shouldBe BackupSection.Path
        }
        val repeated = BackupPath(solved = listOf(BackupSolved(1, 1), BackupSolved(1, 2)))
        inSection(BACKUP.copy(path = repeated)).index shouldBe 1
    }

    @Test
    fun `one wrong game refuses the whole backup`() {
        val wrong = listOf(
            GAME.copy(mode = "arcade"),
            GAME.copy(result = "lost"),
            GAME.copy(tileCount = 0),
            GAME.copy(activeMs = -1),
            GAME.copy(hints = -1),
            GAME.copy(difficulty = 0),
            GAME.copy(pathLevel = Int.MAX_VALUE),
            GAME.copy(seed = "seven"),
            GAME.copy(layoutId = "../x"),
            GAME.copy(level = "{")
        )
        for (game in wrong) {
            inSection(BACKUP.copy(games = listOf(GAME, game))) shouldBe
                ImportProblem.InBackup(BackupSection.Games, 1, ImportProblem.Malformed)
        }
        val unpaired = LevelJson.encode(LEVEL.copy(board = BoardData(ROW.toTriples(), listOf("B1", "B2"))))
        inSection(BACKUP.copy(games = listOf(GAME.copy(level = unpaired)))).problem
            .shouldBeInstanceOf<ImportProblem.UnpairedFace>()
    }

    @Test
    fun `wrong imported levels and layouts are refused`() {
        val level = BACKUP.copy(imported = listOf(LEVEL.copy(format = "other")))
        inSection(level) shouldBe ImportProblem.InBackup(BackupSection.Levels, 0, ImportProblem.UnknownFormat)
        inSection(BACKUP.copy(imported = listOf(LEVEL.copy(formatVersion = 4)))).problem shouldBe
            ImportProblem.NewerVersion(4)
        inSection(BACKUP.copy(imported = listOf(LEVEL.copy(board = BoardData(ROW.toTriples(), listOf("B1"))))))
            .problem shouldBe ImportProblem.SizeMismatch(2, 1)

        val outside = LAYOUT.copy(positions = listOf(listOf(0, 0), listOf(2, 0, 0)))
        inSection(BACKUP.copy(customLayouts = listOf(outside))) shouldBe
            ImportProblem.InBackup(BackupSection.Layouts, 0, ImportProblem.BadPosition(0))
        // A tile on top of the other can never be cleared.
        val stacked = LAYOUT.copy(positions = listOf(listOf(0, 0, 0), listOf(0, 0, 1)))
        inSection(BACKUP.copy(customLayouts = listOf(stacked))).problem shouldBe ImportProblem.Unsolvable
    }

    @Test
    fun `a list that is too long is refused`() {
        val many = BACKUP.copy(customLayouts = List(1_001) { LAYOUT })

        inSection(many) shouldBe ImportProblem.InBackup(BackupSection.Layouts, 1_000, ImportProblem.TooLarge)
    }
}
