// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.rules

/**
 * Rebuilds a saved game by replaying its moves, so that only reachable states can come back. [redo] is in the order of
 * [GameState.redo]. Returns null if the moves do not fit the deal.
 */
fun restoreGame(deal: Deal, history: List<TilePair>, redo: List<TilePair>, hintsUsed: Int, undosUsed: Int): GameState? {
    if (hintsUsed < 0 || undosUsed < 0) return null
    val current = history.fold<TilePair, GameState?>(GameState.start(deal)) { state, pair ->
        state?.let { play(it, pair) }
    }
    // The undone moves must be playable again, the last one first.
    val redoable = redo.asReversed().fold(current) { state, pair -> state?.let { play(it, pair) } }
    return if (redoable == null) null else current?.copy(redo = redo, hintsUsed = hintsUsed, undosUsed = undosUsed)
}

private fun play(state: GameState, pair: TilePair): GameState? {
    val tiles = state.deal.board.size
    if (pair.first !in 0 until tiles || pair.second !in 0 until tiles) return null
    val selected = reduce(state.copy(selected = null), GameAction.Tap(pair.first), UndoPolicy.Off)
    val next = reduce(selected, GameAction.Tap(pair.second), UndoPolicy.Off)
    return next.takeIf { it.history.size == state.history.size + 1 && it.history.last() == pair }
}
