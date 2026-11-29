// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.format

import com.qtekfun.ultimatemahjong.engine.format.validation.LevelImport
import com.qtekfun.ultimatemahjong.engine.format.validation.LevelImportResult
import com.qtekfun.ultimatemahjong.engine.model.Board
import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.engine.model.Layout
import com.qtekfun.ultimatemahjong.engine.model.Position
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import org.junit.jupiter.api.Test

private val BOARD = Board(
    Layout(listOf(Position(0, 0, 0), Position(2, 0, 0), Position(4, 0, 0), Position(0, 0, 1))),
    listOf(Face.B3, Face.B3, Face.WE, Face.WE)
)
private val APP = AppInfo("UltimateMahjong", "1.2.3")
private const val DATE = "2026-11-29T10:00:00Z"

private val GENERATED = LevelOrigin(
    type = "generator",
    generatorVersion = 3,
    seed = formatSeed(-2),
    difficulty = 42,
    mode = "path",
    pathLevel = 42,
    layout = "procedural"
)

// covers R-EXP-1 R-EXP-3
class LevelExportTest {
    private fun export(origin: LevelOrigin?) = exportedLevel(BOARD, origin, "A level", DATE, APP)

    @Test
    fun `an exported level holds the board, the generator and its metrics`() {
        val level = export(GENERATED)

        level.origin shouldBe GENERATED
        level.metrics shouldBe LevelMetrics(tileCount = 4, layers = 2)
        level.id shouldBe levelId(BOARD)
        level.app shouldBe APP

        val read = LevelImport().read(LevelJson.encode(level)).shouldBeInstanceOf<LevelImportResult.Success>()
        read.levels.single().board shouldBe BOARD
        read.levels.single().document shouldBe level
    }

    @Test
    fun `a level that was not generated says nothing about a generator`() {
        val imported = LevelOrigin(type = "imported", difficulty = 7, mode = "imported", layout = "procedural")

        export(imported).origin shouldBe LevelOrigin(type = "imported", layout = "procedural")
        export(null).origin shouldBe null
    }

    @Test
    fun `the file name tells mode, difficulty and seed`() {
        levelFileName(export(GENERATED)) shouldBe "ultimatemahjong-path-d42-0xfffffffffffffffe.json"
        levelFileName(export(null)) shouldBe "ultimatemahjong-level-${levelId(BOARD)}.json"
    }

    @Test
    fun `a file name never takes path characters from a level`() {
        val hostile = LevelOrigin(type = "generator", seed = "../../x", difficulty = 1, mode = "../..")

        levelFileName(export(hostile)) shouldBe "ultimatemahjong-level-${levelId(BOARD)}.json"
        levelFileName(export(hostile.copy(seed = "0x1"))) shouldBe "ultimatemahjong-x-d1-0x0000000000000001.json"
        levelFileName(export(null).copy(id = "/etc/passwd")) shouldBe "ultimatemahjong-level-etcpasswd.json"
    }
}
