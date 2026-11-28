// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.format

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

/** Writes level and pack files. Reading goes through [com.qtekfun.ultimatemahjong.engine.format.validation]. */
object LevelJson {
    private val json = Json {
        explicitNulls = false
        encodeDefaults = true
    }

    fun encode(level: LevelDocument): String {
        val fields = json.encodeToJsonElement(LevelDocument.serializer(), level).jsonObject
        return fields.entries.joinToString(",\n", "{\n", "\n}\n") { (key, value) -> "  \"$key\": $value" }
    }

    /** One level per line. */
    fun encode(pack: PackDocument): String {
        val fields = json.encodeToJsonElement(PackDocument.serializer(), pack).jsonObject
        return fields.entries.joinToString(",\n", "{\n", "\n}\n") { (key, value) ->
            val text = if (key == "levels") {
                value.jsonArray.joinToString(",\n", "[\n", "\n  ]") { "    $it" }
            } else {
                value.toString()
            }
            "  \"$key\": $text"
        }
    }
}
