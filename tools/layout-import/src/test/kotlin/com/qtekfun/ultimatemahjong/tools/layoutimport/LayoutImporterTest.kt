// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.tools.layoutimport

import com.qtekfun.ultimatemahjong.engine.format.KmahjonggLayoutParser
import com.qtekfun.ultimatemahjong.engine.format.KmahjonggParseResult
import com.qtekfun.ultimatemahjong.engine.format.LayoutDocument
import com.qtekfun.ultimatemahjong.engine.format.toTriples
import com.qtekfun.ultimatemahjong.engine.model.Layout
import com.qtekfun.ultimatemahjong.engine.model.Position
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import java.io.File
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class LayoutImporterTest {
    private val root = File(System.getProperty("repository.root"))

    private val pair = listOf("kmahjongg-layout-v1.1", "w4", "h2", "d1", "1212", "4343").joinToString("\n")

    private fun desktop(name: String, author: String = "alchark") =
        "[KMahjonggLayout]\nName=$name\nName[es]=$name ES\nAuthor=$author\nAuthorEmail=someone\n"

    @Test
    fun `imports pairs of files, skips the rest and writes the notice`(@TempDir temp: File) {
        val source = File(temp, "layouts").apply { mkdirs() }
        File(source, "default.layout").writeText(pair)
        File(source, "default.desktop").writeText(desktop("Default"))
        File(source, "Up&Down.layout").writeText(pair)
        File(source, "Up&Down.desktop").writeText(desktop("Up and down", "KDE Games team"))
        File(source, "lonely.layout").writeText(pair)
        File(source, "broken.layout").writeText("nonsense")
        File(source, "broken.desktop").writeText(desktop("Broken"))
        val out = File(temp, "out").apply { mkdirs() }
        File(out, "stale.json").writeText("{}")

        val report = importLayouts(source)
        writeAssets(report, "abc123", out)

        report.imported.map { it.document.id } shouldBe listOf("turtle", "up-down")
        report.skipped.keys.toList() shouldBe listOf("broken.layout", "lonely.layout")
        out.list()!!.sorted() shouldBe listOf("NOTICE.md", "turtle.json", "up-down.json")
        report.imported.first().document.name shouldBe mapOf("en" to "Turtle", "es" to "Tortuga")
        val notice = File(out, "NOTICE.md").readText()
        notice shouldContain "| `turtle` | `default.layout` | Alexey Charkov | GPL-2.0-or-later |"
        notice shouldContain "abc123"
        notice shouldNotContain "someone"
    }

    @Test
    fun `a layout that can never be cleared is not dealt`() {
        canBeDealt(Layout(listOf(Position(0, 0, 0), Position(0, 0, 1))), "tower") shouldBe false
        canBeDealt(Layout(listOf(Position(0, 0, 0), Position(4, 0, 0))), "pair") shouldBe true
    }

    @Test
    fun `refuses a correction whose typo is gone`() {
        shouldThrow<IllegalStateException> {
            correct("x", "abcd", listOf(Correction("x", line = 1, column = 1, wrong = "zz", right = "yy")))
        }
        correct("x", "abcd", listOf(Correction("x", line = 1, column = 2, wrong = "bc", right = "BC"))) shouldBe "aBCd"
    }

    @Test
    fun `committed assets match the upstream layouts`() {
        val assets = File(root, "app/src/main/assets/layouts/classic")
            .listFiles { file -> file.extension == "json" }!!
        val fixtures = File(root, "engine/src/test/resources/kmahjongg")

        assets.toList() shouldHaveSize 72
        assets.forEach { asset ->
            val document = Json.decodeFromString(LayoutDocument.serializer(), asset.readText())
            val stem = document.source.removePrefix("KMahjongg ").removeSuffix(".layout")
            val parsed = KmahjonggLayoutParser.parse(correct(stem, File(fixtures, "$stem.layout").readText()))

            document.id shouldBe asset.nameWithoutExtension
            document.positions shouldBe
                (parsed as KmahjonggParseResult.Success).positions.toTriples()
        }
    }
}
