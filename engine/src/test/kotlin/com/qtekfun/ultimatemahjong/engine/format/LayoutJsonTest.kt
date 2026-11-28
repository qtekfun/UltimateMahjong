// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.format

import com.qtekfun.ultimatemahjong.engine.model.Position
import io.kotest.matchers.shouldBe
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Test

class LayoutJsonTest {
    private val document = LayoutDocument(
        format = LayoutDocument.FORMAT,
        formatVersion = LayoutDocument.VERSION,
        id = "pair",
        name = mapOf("en" to "A \"pair\"", "es" to "Pareja"),
        source = "test",
        license = "GPL-3.0-or-later",
        attribution = "nobody",
        positions = listOf(Position(0, 0, 0), Position(2, 0, 0)).toTriples()
    )

    @Test
    fun `writes one field per line`() {
        val lines = LayoutJson.encode(document).lines()

        lines[1] shouldBe "  \"format\": \"ultimatemahjong-layout\","
        lines[2] shouldBe "  \"formatVersion\": 1,"
        lines[8] shouldBe "  \"positions\": [[0,0,0],[2,0,0]]"
    }

    @Test
    fun `can be read back`() {
        Json.decodeFromString(LayoutDocument.serializer(), LayoutJson.encode(document)) shouldBe document
    }
}
