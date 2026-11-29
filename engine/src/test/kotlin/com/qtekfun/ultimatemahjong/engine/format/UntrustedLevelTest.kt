// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.format

import com.qtekfun.ultimatemahjong.engine.format.validation.ImportProblem
import com.qtekfun.ultimatemahjong.engine.format.validation.LevelImport
import com.qtekfun.ultimatemahjong.engine.format.validation.LevelImportResult
import com.qtekfun.ultimatemahjong.engine.format.validation.cleanName
import com.qtekfun.ultimatemahjong.engine.format.validation.cleanOrigin
import com.qtekfun.ultimatemahjong.engine.model.Board
import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.engine.model.Layout
import com.qtekfun.ultimatemahjong.engine.model.Position
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import org.junit.jupiter.api.Test

private val BOARD = Board(Layout(listOf(Position(0, 0, 0), Position(2, 0, 0))), listOf(Face.B3, Face.B3))
private val APP = AppInfo("UltimateMahjong", "1.2.3")

// covers R-EXP-2 R-EXP-4
class UntrustedLevelTest {
    private val level = exportedLevel(BOARD, null, "One", "2026-11-29T10:00:00Z", APP)
    private val pack = exportedPack(listOf(level, level.copy(name = "Two")), "Both", "2026-11-29T10:00:00Z", APP)

    @Test
    fun `a pack reads back and reports its progress`() {
        val seen = mutableListOf<Pair<Int, Int>>()

        val read = LevelImport().read(LevelJson.encode(pack)) { done, total -> seen += done to total }
            .shouldBeInstanceOf<LevelImportResult.Success>()

        read.packName shouldBe "Both"
        read.levels.map { it.board } shouldBe listOf(BOARD, BOARD)
        read.levels.map { it.alreadyImported } shouldBe listOf(false, true)
        seen shouldBe listOf(0 to 2, 1 to 2)
    }

    @Test
    fun `pack names and ranges`() {
        packFileName(1, 50) shouldBe "ultimatemahjong-path-1-50.json"
        isPackRange(1, 1) shouldBe true
        isPackRange(1, 500) shouldBe true
        isPackRange(1, 501) shouldBe false
        isPackRange(0, 3) shouldBe false
        isPackRange(5, 4) shouldBe false
        isPackRange(Int.MAX_VALUE - 1, Int.MAX_VALUE) shouldBe true
    }

    @Test
    fun `a file with too many values is refused before it is parsed`() {
        val huge = "{\"format\":[" + "1,".repeat(3_000_001) + "1]}"

        LevelImport().read(huge) shouldBe LevelImportResult.Rejected(ImportProblem.TooLarge)
    }

    @Test
    fun `a stored level is read without checking it`() {
        LevelImport().document(LevelJson.encode(level)) shouldBe level
        LevelImport().document(LevelJson.encode(pack)) shouldBe null
        LevelImport().document("{\"format\":\"ultimatemahjong-level\",\"formatVersion\":1}") shouldBe null
        LevelImport().document("nonsense") shouldBe null
    }

    @Test
    fun `names are one visible line of limited length`() {
        cleanName(null) shouldBe ""
        cleanName("  A\n‮b\u0000c  ") shouldBe "Abc"
        cleanName("x".repeat(200)).length shouldBe 80
        cleanName("x".repeat(79) + "🀄") shouldBe "x".repeat(79)
    }

    @Test
    fun `only known values of an origin are kept`() {
        val good = LevelOrigin("generator", 3, "0x000000000000000a", 4, "path", 4, "classic:turtle")
        val bad = LevelOrigin("<script>", -1, "ten", 0, "../..", -4, "classic:../x")

        cleanOrigin(good) shouldBe good
        cleanOrigin(bad) shouldBe LevelOrigin("custom")
        cleanOrigin(null) shouldBe null
    }
}
