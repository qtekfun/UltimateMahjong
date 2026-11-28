// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.format.validation

import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

/** No file format of the app nests deeper than this; a deeper file could overflow the parser's stack. */
private const val MAX_NESTING = 32

/** Step 1 of design §7.3, shared by every file format: valid JSON, known format, supported version. */
internal object DocumentReader {
    private val json = Json { ignoreUnknownKeys = true }

    class Header(val format: String, val body: JsonObject)

    /** Reads the format name and version. [versions] gives the newest supported version of each accepted format. */
    fun header(text: String, versions: Map<String, Int>): Checked<Header> {
        val body = parse(text) ?: return Checked.Failed(ImportProblem.NotJson)
        val format = (body["format"] as? JsonPrimitive)?.takeIf { it.isString }?.content
        val newest = versions[format]
        val version = (body["formatVersion"] as? JsonPrimitive)?.takeUnless { it.isString }?.intOrNull
        return when {
            format == null || newest == null -> Checked.Failed(ImportProblem.UnknownFormat)
            version == null || version < 1 -> Checked.Failed(ImportProblem.Malformed)
            version > newest -> Checked.Failed(ImportProblem.NewerVersion(version))
            else -> Checked.Passed(Header(format, body))
        }
    }

    fun <T> decode(header: Header, serializer: DeserializationStrategy<T>): Checked<T> = try {
        Checked.Passed(json.decodeFromJsonElement(serializer, header.body))
    } catch (_: SerializationException) {
        Checked.Failed(ImportProblem.Malformed)
    } catch (_: IllegalArgumentException) {
        Checked.Failed(ImportProblem.Malformed)
    }

    private fun parse(text: String): JsonObject? = if (tooDeep(text)) {
        null
    } else {
        try {
            json.parseToJsonElement(text.removePrefix("\uFEFF")) as? JsonObject
        } catch (_: SerializationException) {
            null
        }
    }

    private fun tooDeep(text: String): Boolean {
        var depth = 0
        var inString = false
        var escaped = false
        for (char in text) {
            when {
                escaped -> escaped = false

                inString -> {
                    escaped = char == '\\'
                    inString = char != '"'
                }

                char == '"' -> inString = true

                char == '{' || char == '[' -> if (++depth > MAX_NESTING) return true

                char == '}' || char == ']' -> depth--
            }
        }
        return false
    }
}

/** A value, or the first problem found. */
sealed interface Checked<out T> {
    data class Passed<T>(val value: T) : Checked<T>

    data class Failed(val problem: ImportProblem) : Checked<Nothing>
}
