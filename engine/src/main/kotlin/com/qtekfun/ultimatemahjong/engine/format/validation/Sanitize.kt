// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.format.validation

import com.qtekfun.ultimatemahjong.engine.format.LevelOrigin
import com.qtekfun.ultimatemahjong.engine.format.formatSeed
import com.qtekfun.ultimatemahjong.engine.format.parseSeed

/*
 * The free text of an imported file is cut down before the app keeps or shows it.
 */

private const val NAME_LIMIT = 80
private val ORIGIN_TYPES = setOf("generator", "imported", "custom")
private val MODES = setOf("path", "free", "imported")
private val LAYOUT = Regex("procedural|(classic|custom):[A-Za-z0-9_-]{1,64}")

/** A name that is safe to show: one line, no invisible formatting characters, not too long. */
fun cleanName(text: String?): String {
    val visible = text.orEmpty()
        .filterNot { it.isISOControl() || it.category == CharCategory.FORMAT }
        .trim()
        .take(NAME_LIMIT)
    // Cutting must not leave half of a character.
    return visible.dropLastWhile { it.isHighSurrogate() }
}

/** [origin] with only the values the app understands. */
fun cleanOrigin(origin: LevelOrigin?): LevelOrigin? = origin?.let {
    LevelOrigin(
        type = it.type.takeIf(ORIGIN_TYPES::contains) ?: "custom",
        generatorVersion = it.generatorVersion?.takeIf { version -> version >= 1 },
        seed = it.seed?.let(::parseSeed)?.let(::formatSeed),
        difficulty = it.difficulty?.takeIf { difficulty -> difficulty >= 1 },
        mode = it.mode?.takeIf(MODES::contains),
        pathLevel = it.pathLevel?.takeIf { level -> level >= 1 },
        layout = it.layout?.takeIf(LAYOUT::matches)
    )
}
