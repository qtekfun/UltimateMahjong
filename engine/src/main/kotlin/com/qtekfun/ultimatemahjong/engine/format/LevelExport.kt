// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.format

import com.qtekfun.ultimatemahjong.engine.model.Board

/*
 * What a level file says when it leaves the app (design §7.1, §7.2). The origin of a level may come from a file that
 * was imported earlier, so nothing in it is trusted to be short or free of path characters.
 */

private const val FILE_PREFIX = "ultimatemahjong"
private const val PACK_MODE = "path"
private const val GENERATOR = "generator"
private const val UNSAFE_PART = 24

/**
 * [board] as a level to hand out. Only a generated level keeps the generator fields; any other origin says what kind it
 * is and which layout it has (design §7.1).
 */
fun exportedLevel(board: Board, origin: LevelOrigin?, name: String, createdAt: String, app: AppInfo): LevelDocument =
    LevelDocument(
        format = LevelDocument.FORMAT,
        formatVersion = LevelDocument.VERSION,
        id = levelId(board),
        name = name,
        createdAt = createdAt,
        app = app,
        origin = origin?.let { if (it.type == GENERATOR) it else LevelOrigin(type = it.type, layout = it.layout) },
        metrics = LevelMetrics(tileCount = board.size, layers = board.layout.positions.maxOf { it.z } + 1),
        board = BoardData.of(board)
    )

/** `ultimatemahjong-<mode>-d<difficulty>-<seed>.json` (R-EXP-1), or by the level's id if it was not generated. */
fun levelFileName(level: LevelDocument): String {
    val origin = level.origin
    val mode = origin?.mode?.let(::safe)
    val difficulty = origin?.difficulty
    val seed = origin?.seed?.let(::parseSeed)?.let(::formatSeed)
    val parts = if (mode != null && difficulty != null && seed != null) {
        listOf(mode, "d$difficulty", seed)
    } else {
        listOf("level", safe(level.id))
    }
    return parts.joinToString("-", "$FILE_PREFIX-", ".json")
}

/** A pack of levels to hand out (design §7.2). */
fun exportedPack(levels: List<LevelDocument>, name: String, createdAt: String, app: AppInfo): PackDocument =
    PackDocument(
        format = PackDocument.FORMAT,
        formatVersion = PackDocument.VERSION,
        name = name,
        createdAt = createdAt,
        app = app,
        levels = levels
    )

/** The file name of a pack of the path levels [from] to [to]. */
fun packFileName(from: Int, to: Int): String = "$FILE_PREFIX-$PACK_MODE-$from-$to.json"

/** Whether [from] to [to] is a range of path levels that can be exported as one pack (R-EXP-2). */
fun isPackRange(from: Int, to: Int): Boolean = from >= 1 && to >= from && to - from < PackDocument.MAX_EXPORT_LEVELS

/** Only characters that are safe in a file name anywhere. */
private fun safe(text: String): String =
    text.filter { it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' }.take(UNSAFE_PART).ifEmpty { "x" }
