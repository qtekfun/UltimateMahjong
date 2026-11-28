// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.rules

/**
 * The only way a game changes (design §3.5). An action that is not possible returns the same state, so the caller can
 * tell that nothing happened.
 */
fun reduce(state: GameState, action: GameAction, undoPolicy: UndoPolicy): GameState = when (action) {
    is GameAction.Tap -> tap(state, action.index)

    is GameAction.Hint -> hint(state, action.pair)

    GameAction.Undo -> if (state.canUndo(undoPolicy)) undo(state) else state

    GameAction.Redo -> if (state.canRedo(undoPolicy)) redo(state) else state

    // A restart begins a new game, so the per-game counters start again.
    GameAction.Restart -> GameState.start(state.deal)
}

private fun tap(state: GameState, index: Int): GameState {
    if (!state.isFree(index)) return state
    val selected = state.selected
    val faces = state.deal.board.faces
    return when {
        selected == index -> state.copy(selected = null, hint = null)

        selected == null || !faces[selected].matches(faces[index]) -> state.copy(selected = index, hint = null)

        // A new move discards what could have been redone (R-HELP-3).
        else -> remove(state, TilePair.of(selected, index)).copy(redo = emptyList())
    }
}

private fun hint(state: GameState, pair: TilePair): GameState {
    val faces = state.deal.board.faces
    val valid = state.isFree(pair.first) && state.isFree(pair.second) && faces[pair.first].matches(faces[pair.second])
    return if (valid) state.copy(hint = pair, hintsUsed = state.hintsUsed + 1) else state
}

private fun remove(state: GameState, pair: TilePair): GameState {
    val present = state.present.copy().apply {
        remove(pair.first)
        remove(pair.second)
    }
    return state.copy(
        present = present,
        selected = null,
        hint = null,
        history = state.history + pair,
        status = statusOf(state.deal, present)
    )
}

private fun undo(state: GameState): GameState {
    val pair = state.history.last()
    val present = state.present.copy().apply {
        add(pair.first)
        add(pair.second)
    }
    return state.copy(
        present = present,
        selected = null,
        hint = null,
        history = state.history.dropLast(1),
        redo = state.redo + pair,
        undosUsed = state.undosUsed + 1,
        status = statusOf(state.deal, present)
    )
}

private fun redo(state: GameState): GameState = remove(state, state.redo.last()).copy(redo = state.redo.dropLast(1))
