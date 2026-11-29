// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.format

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.jsonObject

@Serializable
data class BackupSolved(val level: Int, val solvedAt: Long)

/** Where the player is on the path and which levels are solved. */
@Serializable
data class BackupPath(
    val currentLevel: Int = 1,
    val highestSolved: Int = 0,
    val solved: List<BackupSolved> = emptyList()
)

/** One game of the history (R-STAT-1). [level] is a level file as text. */
@Serializable
data class BackupGame(
    /** "path", "free" or "imported". */
    val mode: String,
    val pathLevel: Int? = null,
    val difficulty: Int? = null,
    val generatorVersion: Int? = null,
    val seed: String? = null,
    val layoutId: String? = null,
    val tileCount: Int,
    val startedAt: Long,
    val endedAt: Long,
    val activeMs: Long,
    val hints: Int,
    val undos: Int,
    /** "won", "noPairs" or "exited". */
    val result: String,
    val level: String? = null
)

/** All the data of the app in one file (design §7.4). The game in progress is not part of it. */
@Serializable
data class BackupDocument(
    val format: String,
    val formatVersion: Int,
    val createdAt: String? = null,
    val app: AppInfo? = null,
    /** The settings by the names of design §9.1, and the language, as text. */
    val settings: Map<String, String> = emptyMap(),
    val path: BackupPath = BackupPath(),
    val games: List<BackupGame> = emptyList(),
    /** Level objects; `createdAt` is when each was imported. */
    val imported: List<LevelDocument> = emptyList(),
    val customLayouts: List<LayoutDocument> = emptyList()
) {
    companion object {
        const val FORMAT = "ultimatemahjong-backup"
        const val VERSION = 1

        /** The largest backup that is written or read. */
        const val MAX_BYTES = 48 * 1024 * 1024
    }
}

object BackupJson {
    private val json = Json {
        explicitNulls = false
        encodeDefaults = true
    }

    /** One entry of each list per line. */
    fun encode(backup: BackupDocument): String {
        val fields = json.encodeToJsonElement(BackupDocument.serializer(), backup).jsonObject
        return fields.entries.joinToString(",\n", "{\n", "\n}\n") { (key, value) ->
            val text = if (value is JsonArray && value.isNotEmpty()) {
                value.joinToString(",\n", "[\n", "\n  ]") { "    $it" }
            } else {
                value.toString()
            }
            "  \"$key\": $text"
        }
    }
}
