// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.format

import com.qtekfun.ultimatemahjong.engine.model.Position
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject

/** A layout file (design §7.5): bundled classic layouts and custom layouts. */
@Serializable
data class LayoutDocument(
    val format: String,
    val formatVersion: Int,
    val id: String,
    /** Display name by language code; "en" is always present. */
    val name: Map<String, String>,
    val source: String,
    val license: String,
    val attribution: String,
    /** One `[x, y, z]` triple per tile. */
    val positions: List<List<Int>>
) {
    companion object {
        const val FORMAT = "ultimatemahjong-layout"
        const val VERSION = 1
    }
}

/** The JSON form of positions used by layout and level files. */
fun List<Position>.toTriples(): List<List<Int>> = map { listOf(it.x, it.y, it.z) }

object LayoutJson {
    /** One top-level field per line, so that changes to a layout stay readable in a diff. */
    fun encode(document: LayoutDocument): String {
        val fields = Json.encodeToJsonElement(LayoutDocument.serializer(), document).jsonObject
        return fields.entries.joinToString(separator = ",\n", prefix = "{\n", postfix = "\n}\n") { (key, value) ->
            "  \"$key\": $value"
        }
    }
}
