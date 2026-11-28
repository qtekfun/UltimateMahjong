// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.format

import com.qtekfun.ultimatemahjong.engine.format.validation.ImportProblem
import com.qtekfun.ultimatemahjong.engine.format.validation.LayoutImport
import com.qtekfun.ultimatemahjong.engine.format.validation.LayoutImportResult
import com.qtekfun.ultimatemahjong.engine.format.validation.LevelImport
import com.qtekfun.ultimatemahjong.engine.format.validation.LevelImportResult
import com.qtekfun.ultimatemahjong.engine.layout.LayoutProblem
import com.qtekfun.ultimatemahjong.engine.model.Board
import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.engine.model.Layout
import com.qtekfun.ultimatemahjong.engine.model.Position
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import org.junit.jupiter.api.Test

private val BOARD = Board(
    Layout(listOf(Position(2, 2, 0), Position(0, 0, 0), Position(2, 0, 0), Position(0, 1, 1))),
    listOf(Face.WE, Face.B3, Face.B3, Face.WE)
)

// Listed in canonical order, sorted by z, then y, then x.
private val CANONICAL_BOARD = Board(
    Layout(listOf(Position(0, 0, 0), Position(2, 0, 0), Position(0, 1, 1), Position(2, 1, 1))),
    listOf(Face.B3, Face.B3, Face.WE, Face.WE)
)

// covers R-EXP-1 R-EXP-3 R-EXP-4
class LevelJsonTest {
    private val level = LevelDocument(
        format = LevelDocument.FORMAT,
        formatVersion = 1,
        id = levelId(BOARD),
        name = "Test",
        createdAt = "2026-11-28T10:00:00Z",
        app = AppInfo("UltimateMahjong", "0.3.0"),
        origin = LevelOrigin(type = "generator", generatorVersion = 1, seed = formatSeed(-1), difficulty = 4),
        metrics = LevelMetrics(tileCount = 4, layers = 2),
        board = BoardData.of(BOARD)
    )

    private fun read(text: String, existing: Set<String> = emptySet()) = LevelImport().read(text, existing)

    private fun problemOf(text: String) = read(text).shouldBeInstanceOf<LevelImportResult.Rejected>().problem

    private fun levelWith(positions: String, tiles: String) = "{\"format\":\"ultimatemahjong-level\"," +
        "\"formatVersion\":1,\"board\":{\"positions\":$positions,\"tiles\":$tiles}}"

    @Test
    fun `the id is the hash of the canonical form`() {
        levelId(CANONICAL_BOARD) shouldBe "c44e0b45e537b84a"
        val shuffled = Board(
            Layout(CANONICAL_BOARD.layout.positions.reversed()),
            CANONICAL_BOARD.faces.reversed()
        )
        levelId(shuffled) shouldBe levelId(CANONICAL_BOARD)
        LevelImport().read(LevelJson.encode(level)).shouldBeInstanceOf<LevelImportResult.Success>()
        levelId(BOARD) shouldBe levelId(BOARD.copy())
    }

    @Test
    fun `seeds survive the round trip`() {
        formatSeed(-1) shouldBe "0xffffffffffffffff"
        formatSeed(10) shouldBe "0x000000000000000a"
        listOf(0L, 1L, -1L, Long.MIN_VALUE, Long.MAX_VALUE).forEach { parseSeed(formatSeed(it)) shouldBe it }
        listOf("12", "0x", "0xg", "0x-1", "0x00000000000000000").forEach { parseSeed(it) shouldBe null }
    }

    @Test
    fun `a level survives export and import`() {
        val result = read(LevelJson.encode(level)).shouldBeInstanceOf<LevelImportResult.Success>()

        result.packName shouldBe null
        val imported = result.levels.single()
        imported.board shouldBe BOARD
        imported.document shouldBe level
        imported.id shouldBe level.id
        imported.alreadyImported shouldBe false
    }

    @Test
    fun `missing optional fields stay out of the file and unknown fields are ignored`() {
        val plain = LevelDocument(format = LevelDocument.FORMAT, formatVersion = 1, board = BoardData.of(BOARD))

        LevelJson.encode(plain).contains("null") shouldBe false
        val extended = LevelJson.encode(plain).replaceFirst("{", "{\"future\": [1, \"{[\\\"\"],")
        read(extended).shouldBeInstanceOf<LevelImportResult.Success>().levels.single().board shouldBe BOARD
        read("\uFEFF" + LevelJson.encode(plain)).shouldBeInstanceOf<LevelImportResult.Success>()
    }

    @Test
    fun `a pack survives export and import and marks duplicates`() {
        val other = level.copy(board = BoardData.of(CANONICAL_BOARD))
        val pack = PackDocument(PackDocument.FORMAT, 1, name = "Pack", levels = listOf(level, other, level))
        val text = LevelJson.encode(pack)

        text shouldContain "\n    {"
        val result = read(text, existing = setOf(levelId(CANONICAL_BOARD)))
            .shouldBeInstanceOf<LevelImportResult.Success>()

        result.packName shouldBe "Pack"
        result.levels.map { it.alreadyImported } shouldBe listOf(false, true, true)
        result.levels[1].board shouldBe CANONICAL_BOARD
    }

    @Test
    fun `step 1 rejects what is not one of our files`() {
        listOf("", "nonsense", "[1]", "{", "[".repeat(100_000), "{\"a\":".repeat(40) + "1" + "}".repeat(40))
            .forEach { problemOf(it) shouldBe ImportProblem.NotJson }
        listOf("{}", "{\"format\":\"other\"}", "{\"format\":7}", "{\"format\":{}}")
            .forEach { problemOf(it) shouldBe ImportProblem.UnknownFormat }
        val header = "{\"format\":\"ultimatemahjong-level\""
        listOf("}", ",\"formatVersion\":0}", ",\"formatVersion\":\"1\"}", ",\"formatVersion\":[]}")
            .forEach { problemOf(header + it) shouldBe ImportProblem.Malformed }
        problemOf("$header,\"formatVersion\":2}") shouldBe ImportProblem.NewerVersion(2)
        problemOf("$header,\"formatVersion\":1}") shouldBe ImportProblem.Malformed
        problemOf("$header,\"formatVersion\":1,\"board\":3}") shouldBe ImportProblem.Malformed
        problemOf("{\"format\":\"ultimatemahjong-pack\",\"formatVersion\":1}") shouldBe ImportProblem.Malformed
    }

    @Test
    fun `step 2 checks the sizes`() {
        problemOf(levelWith("[[0,0,0],[2,0,0]]", "[\"WE\"]")) shouldBe ImportProblem.SizeMismatch(2, 1)
        problemOf(levelWith("[]", "[]")) shouldBe ImportProblem.BadLayout(LayoutProblem.BadTileCount(0))
        problemOf(levelWith("[[0,0,0]]", "[\"WE\"]")) shouldBe
            ImportProblem.BadLayout(LayoutProblem.BadTileCount(1))
        val many = List(578) { "[0,0,0]" }.toString()
        val tiles = List(578) { "\"WE\"" }.toString()
        problemOf(levelWith(many, tiles)) shouldBe ImportProblem.BadLayout(LayoutProblem.BadTileCount(578))
    }

    @Test
    fun `step 3 checks the positions`() {
        val pair = "[\"WE\",\"WE\"]"
        problemOf(levelWith("[[0,0,0],[2,0]]", pair)) shouldBe ImportProblem.BadPosition(1)
        problemOf(levelWith("[[0,0,0],[300,0,0]]", pair)) shouldBe
            ImportProblem.BadLayout(LayoutProblem.OutOfRange(1))
        problemOf(levelWith("[[0,0,0],[0,0,0]]", pair)) shouldBe
            ImportProblem.BadLayout(LayoutProblem.DuplicatePosition(0, 1))
        problemOf(levelWith("[[0,0,0],[1,0,0]]", pair)) shouldBe
            ImportProblem.BadLayout(LayoutProblem.SameLayerOverlap(0, 1))
        // Floating tiles are accepted.
        read(levelWith("[[0,0,0],[8,0,3]]", pair)).shouldBeInstanceOf<LevelImportResult.Success>()
    }

    @Test
    fun `step 4 checks the faces`() {
        val two = "[[0,0,0],[2,0,0]]"
        problemOf(levelWith(two, "[\"WE\",\"XX\"]")) shouldBe ImportProblem.UnknownFace(1, "XX")
        problemOf(levelWith(two, "[\"WE\",\"WS\"]")) shouldBe ImportProblem.UnpairedFace(Face.WE)
        problemOf(levelWith(two, "[\"F1\",\"S1\"]")) shouldBe ImportProblem.UnpairedFlowers
        val four = "[[0,0,0],[2,0,0],[4,0,0],[6,0,0]]"
        problemOf(levelWith(four, "[\"F1\",\"F2\",\"S1\",\"WE\"]")) shouldBe ImportProblem.UnpairedFace(Face.WE)
        problemOf(levelWith(two, "[\"S1\",\"WE\"]")) shouldBe ImportProblem.UnpairedFace(Face.WE)
        read(levelWith(two, "[\"S1\",\"S4\"]")).shouldBeInstanceOf<LevelImportResult.Success>()
    }

    @Test
    fun `step 5 rejects unsolvable levels and marks unchecked ones`() {
        val row = "[[0,0,0],[2,0,0],[4,0,0],[6,0,0]]"
        problemOf(levelWith(row, "[\"WE\",\"WS\",\"WE\",\"WS\"]")) shouldBe ImportProblem.Unsolvable

        val solved = read(LevelJson.encode(level)).shouldBeInstanceOf<LevelImportResult.Success>()
        solved.levels.single().verified shouldBe true
        val unchecked = LevelImport(solverBudget = 0).read(LevelJson.encode(level))
        unchecked.shouldBeInstanceOf<LevelImportResult.Success>().levels.single().verified shouldBe false
    }

    @Test
    fun `packs are limited and report the first bad level`() {
        fun pack(levels: List<LevelDocument>) = LevelJson.encode(PackDocument(PackDocument.FORMAT, 1, levels = levels))
        val bad = level.copy(board = BoardData(listOf(listOf(0, 0, 0)), listOf("WE")))

        problemOf(pack(emptyList())) shouldBe ImportProblem.BadLevelCount(0)
        problemOf(pack(List(2001) { level })) shouldBe ImportProblem.BadLevelCount(2001)
        problemOf(pack(listOf(level, bad))) shouldBe
            ImportProblem.InPack(1, ImportProblem.BadLayout(LayoutProblem.BadTileCount(1)))
        problemOf(pack(listOf(level.copy(format = "x")))) shouldBe
            ImportProblem.InPack(0, ImportProblem.UnknownFormat)
        problemOf(pack(listOf(level.copy(formatVersion = 9)))) shouldBe
            ImportProblem.InPack(0, ImportProblem.NewerVersion(9))
    }

    @Test
    fun `layout files are read and validated`() {
        val document = LayoutDocument(
            LayoutDocument.FORMAT,
            1,
            "pair",
            mapOf("en" to "Pair"),
            "test",
            "GPL-3.0-or-later",
            "nobody",
            listOf(listOf(0, 0, 0), listOf(2, 0, 0))
        )
        val ok = LayoutImport.read(LayoutJson.encode(document)).shouldBeInstanceOf<LayoutImportResult.Success>()
        ok.layout.size shouldBe 2
        ok.document shouldBe document

        fun rejected(text: String) = LayoutImport.read(text).shouldBeInstanceOf<LayoutImportResult.Rejected>().problem
        rejected("x") shouldBe ImportProblem.NotJson
        rejected("{\"format\":\"ultimatemahjong-layout\",\"formatVersion\":1}") shouldBe ImportProblem.Malformed
        rejected(LayoutJson.encode(document.copy(positions = listOf(listOf(0, 0, 0))))) shouldBe
            ImportProblem.BadLayout(LayoutProblem.BadTileCount(1))
    }
}
