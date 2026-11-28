// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.rules

import com.qtekfun.ultimatemahjong.engine.model.Board
import com.qtekfun.ultimatemahjong.engine.model.TileSet

/** The undo setting (R-HELP-3). */
sealed interface UndoPolicy {
    data object Off : UndoPolicy

    /** At most [limit] undos per game. */
    data class Limited(val limit: Int) : UndoPolicy

    data object Unlimited : UndoPolicy
}

enum class GameStatus { Playing, Won, Stuck }

sealed interface GameAction {
    /** The player taps the tile at [index]. */
    data class Tap(val index: Int) : GameAction

    /** The player asked for a hint and [pair] is the answer. */
    data class Hint(val pair: TilePair) : GameAction

    data object Undo : GameAction

    data object Redo : GameAction

    data object Restart : GameAction
}

/** A deal with its precomputed topology; the same for the whole game. */
class Deal(val board: Board) {
    val topology = Topology(board.layout)
}

/**
 * One moment of a game. States are values: [present] must never be modified; [reduce] returns new states.
 */
data class GameState internal constructor(
    val deal: Deal,
    val present: TileSet,
    val selected: Int?,
    val hint: TilePair?,
    /** Removed pairs, oldest first. */
    val history: List<TilePair>,
    /** Undone pairs; the last one is redone first. */
    val redo: List<TilePair>,
    val hintsUsed: Int,
    val undosUsed: Int,
    val status: GameStatus
) {
    fun isFree(index: Int): Boolean = deal.topology.isFree(index, present)

    fun matchablePairs(): List<TilePair> = deal.topology.matchablePairs(deal.board.faces, present)

    fun canUndo(policy: UndoPolicy): Boolean = status != GameStatus.Won &&
        history.isNotEmpty() &&
        when (policy) {
            UndoPolicy.Off -> false
            is UndoPolicy.Limited -> undosUsed < policy.limit
            UndoPolicy.Unlimited -> true
        }

    fun canRedo(policy: UndoPolicy): Boolean = policy != UndoPolicy.Off && redo.isNotEmpty()

    companion object {
        fun start(deal: Deal): GameState {
            val present = TileSet.full(deal.board.size)
            return GameState(
                deal = deal,
                present = present,
                selected = null,
                hint = null,
                history = emptyList(),
                redo = emptyList(),
                hintsUsed = 0,
                undosUsed = 0,
                status = statusOf(deal, present)
            )
        }
    }
}

internal fun statusOf(deal: Deal, present: TileSet): GameStatus = when {
    present.isEmpty() -> GameStatus.Won
    deal.topology.matchablePairs(deal.board.faces, present).isEmpty() -> GameStatus.Stuck
    else -> GameStatus.Playing
}
