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

/** A file with more values than this would need more memory to parse than a phone can spare. */
private const val MAX_VALUES = 3_000_000

/** Step 1 of design §7.3, shared by every file format: valid JSON, known format, supported version. */
internal object DocumentReader {
    private val json = Json { ignoreUnknownKeys = true }

    class Header(val format: String, val body: JsonObject)

    /** Reads the format name and version. [versions] gives the newest supported version of each accepted format. */
    fun header(text: String, versions: Map<String, Int>): Checked<Header> {
        val shape = shape(text)
        val fits = shape.values <= MAX_VALUES
        val body = (if (fits) parse(text, shape) else null)
            ?: return Checked.Failed(if (fits) ImportProblem.NotJson else ImportProblem.TooLarge)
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

    private fun parse(text: String, shape: Shape): JsonObject? = if (shape.depth > MAX_NESTING) {
        null
    } else {
        try {
            json.parseToJsonElement(text.removePrefix("﻿")) as? JsonObject
        } catch (_: SerializationException) {
            null
        }
    }

    /** How [depth] deep a file nests, and roughly how many [values] it holds. */
    private class Shape(val depth: Int, val values: Int)

    /** One pass over the text, before any of it is built into objects. */
    private fun shape(text: String): Shape {
        var depth = 0
        var deepest = 0
        var separators = 0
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

                char == '{' || char == '[' -> deepest = maxOf(deepest, ++depth)

                char == '}' || char == ']' -> depth--

                char == ',' -> separators++
            }
        }
        return Shape(deepest, separators)
    }
}

/** A value, or the first problem found. */
sealed interface Checked<out T> {
    data class Passed<T>(val value: T) : Checked<T>

    data class Failed(val problem: ImportProblem) : Checked<Nothing>
}
