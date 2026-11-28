// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.generate

import com.qtekfun.ultimatemahjong.engine.classicLayouts
import com.qtekfun.ultimatemahjong.engine.format.formatSeed
import com.qtekfun.ultimatemahjong.engine.format.levelId
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import java.io.File
import org.junit.jupiter.api.Test

private const val UPDATE_HELP =
    "Generator output changed. If that is intended, raise GENERATOR_VERSION and replace " +
        "src/test/resources/golden.json with build/golden-actual.json."

/** Pins the generator's output (design §11): the same seed must give the same level on every build and device. */
class GoldenTest {
    private data class Case(val request: LevelRequest, val layout: String)

    private val cases: List<Case> = buildList {
        for (n in 1..30) {
            val level = PathLevels.level(n, classicLayouts)
            add(Case(level.request, level.classicLayoutId?.let { "classic:$it" } ?: "procedural"))
        }
        // Free mode: classic layouts, one of them not a multiple of four, and one large board.
        listOf("turtle" to 1, "aztec" to 12, "pyramid" to 35, "castle" to 80).forEach { (id, d) ->
            add(
                Case(
                    LevelRequest(seed = d * 1_000_003L, difficulty = d, layout = classicLayouts.getValue(id)),
                    "classic:$id"
                )
            )
        }
        add(Case(LevelRequest(seed = -1, difficulty = 100, largeBoards = true), "procedural"))
    }

    @Test
    fun `generated levels match the golden file`() {
        val generator = LevelGenerator()
        val actual = cases.joinToString(",\n", "[\n", "\n]\n") { case ->
            val request = case.request
            val id = levelId(generator.generate(request).board)
            "  {\"generatorVersion\": $GENERATOR_VERSION, \"seed\": \"${formatSeed(request.seed)}\", " +
                "\"difficulty\": ${request.difficulty}, \"largeBoards\": ${request.largeBoards}, " +
                "\"layout\": \"${case.layout}\", \"id\": \"$id\"}"
        }
        File("build/golden-actual.json").writeText(actual)

        val expected = javaClass.getResource("/golden.json")?.readText().orEmpty()

        withClue(UPDATE_HELP) { actual shouldBe expected }
    }
}
