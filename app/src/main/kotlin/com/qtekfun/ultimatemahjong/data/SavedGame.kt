// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.data

import com.qtekfun.ultimatemahjong.engine.format.BoardData
import com.qtekfun.ultimatemahjong.engine.format.LevelDocument
import com.qtekfun.ultimatemahjong.engine.format.LevelJson
import com.qtekfun.ultimatemahjong.engine.format.LevelOrigin
import com.qtekfun.ultimatemahjong.engine.format.formatSeed
import com.qtekfun.ultimatemahjong.engine.format.levelId
import com.qtekfun.ultimatemahjong.engine.format.validation.LevelImport
import com.qtekfun.ultimatemahjong.engine.format.validation.LevelImportResult
import com.qtekfun.ultimatemahjong.engine.generate.GENERATOR_VERSION
import com.qtekfun.ultimatemahjong.engine.model.Board
import com.qtekfun.ultimatemahjong.engine.rules.Deal
import com.qtekfun.ultimatemahjong.engine.rules.GameState
import com.qtekfun.ultimatemahjong.engine.rules.TilePair
import com.qtekfun.ultimatemahjong.engine.rules.restoreGame

/** Where the deal of a game came from. */
fun NewGame.origin() = LevelOrigin(
    type = "generator",
    generatorVersion = GENERATOR_VERSION,
    seed = formatSeed(seed),
    difficulty = difficulty,
    mode = if (pathLevel == null) "free" else "path",
    pathLevel = pathLevel,
    // A custom layout already says what it is.
    layout = layoutId?.let { if (it.startsWith(CUSTOM_PREFIX)) it else "classic:$it" } ?: "procedural"
)

/**
 * The game in progress (design §9.1). [open] says whether the player was on the game screen, so that the app goes back
 * there. [level] is a level file; moves are stored as "first-second" pairs.
 */
data class SavedGame(
    val level: String,
    val history: String,
    val redo: String,
    val hintsUsed: Int,
    val undosUsed: Int,
    val activeMs: Long,
    val open: Boolean,
    /** Wall clock time, or 0 if unknown. */
    val startedAt: Long = 0,
    /** Whether the player typed the seed of a free game, so that the setup can offer it again. */
    val typedSeed: Boolean = false
) {
    /** The game as it was and its origin, or null if the record is damaged. */
    fun restore(): Pair<GameState, LevelOrigin?>? {
        // Only the form of the level matters here, so the solver gets no budget.
        val imported = (LevelImport(solverBudget = 0).read(level) as? LevelImportResult.Success)?.levels?.single()
        val moves = decodeMoves(history)
        val undone = decodeMoves(redo)
        if (imported == null || moves == null || undone == null) return null
        return restoreGame(Deal(imported.board), moves, undone, hintsUsed, undosUsed)
            ?.let { it to imported.document.origin }
    }

    companion object {
        fun of(game: GameState, origin: LevelOrigin?, open: Boolean, activeMs: Long) = SavedGame(
            level = levelFile(game.deal.board, origin),
            history = encodeMoves(game.history),
            redo = encodeMoves(game.redo),
            hintsUsed = game.hintsUsed,
            undosUsed = game.undosUsed,
            activeMs = activeMs,
            open = open
        )

        private fun encodeMoves(moves: List<TilePair>) = moves.joinToString(",") { "${it.first}-${it.second}" }

        private fun decodeMoves(text: String): List<TilePair>? {
            if (text.isEmpty()) return emptyList()
            val moves = text.split(",").map { move ->
                val tiles = move.split("-").mapNotNull { it.toIntOrNull() }
                tiles.takeIf { it.size == 2 && it[0] < it[1] }?.let { TilePair(it[0], it[1]) }
            }
            return moves.filterNotNull().takeIf { it.size == moves.size }
        }
    }
}

/** [board] as a level file, with where it came from. */
internal fun levelFile(board: Board, origin: LevelOrigin?) = LevelJson.encode(
    LevelDocument(
        format = LevelDocument.FORMAT,
        formatVersion = LevelDocument.VERSION,
        id = levelId(board),
        origin = origin,
        board = BoardData.of(board)
    )
)

/** Keeps the one game in progress. */
interface SavedGameStore {
    suspend fun load(): SavedGame?

    suspend fun save(game: SavedGame)

    suspend fun clear()
}
