// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.game

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qtekfun.ultimatemahjong.BuildConfig
import com.qtekfun.ultimatemahjong.data.LevelSource
import com.qtekfun.ultimatemahjong.data.NewGame
import com.qtekfun.ultimatemahjong.engine.model.Board
import com.qtekfun.ultimatemahjong.engine.rules.Deal
import com.qtekfun.ultimatemahjong.engine.rules.GameAction
import com.qtekfun.ultimatemahjong.engine.rules.GameState
import com.qtekfun.ultimatemahjong.engine.rules.UndoPolicy
import com.qtekfun.ultimatemahjong.engine.rules.reduce
import com.qtekfun.ultimatemahjong.engine.solve.ExactSolver
import com.qtekfun.ultimatemahjong.engine.solve.NodeBudget
import com.qtekfun.ultimatemahjong.ui.board.Shake
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "Game"
private const val NANOS_PER_MILLI = 1_000_000.0

sealed interface GameUiState {
    /** No game open. */
    data object Idle : GameUiState

    /** The level is being generated. */
    data object Preparing : GameUiState

    data class Playing(
        val game: GameState,
        val canUndo: Boolean,
        val canRedo: Boolean,
        val undoAllowed: Boolean,
        val shake: Shake? = null
    ) : GameUiState
}

/** The game screen on top of the engine's reducer. All rules live in the engine. */
class GameViewModel(
    private val levels: LevelSource,
    private val undoPolicy: UndoPolicy = UndoPolicy.Unlimited,
    private val background: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {
    private val mutableState = MutableStateFlow<GameUiState>(GameUiState.Idle)
    val state: StateFlow<GameUiState> = mutableState.asStateFlow()

    private var preparing: Job? = null
    private var hinting: Job? = null
    private var shakes = 0

    fun newGame(choice: NewGame) {
        exit()
        mutableState.value = GameUiState.Preparing
        preparing = viewModelScope.launch {
            play(withContext(background) { levels.board(choice) })
        }
    }

    /** Opens [board] as a game from the start. */
    fun play(board: Board) {
        mutableState.value = playing(GameState.start(Deal(board)))
    }

    fun exit() {
        preparing?.cancel()
        hinting?.cancel()
        mutableState.value = GameUiState.Idle
    }

    fun tap(index: Int) {
        val current = mutableState.value as? GameUiState.Playing ?: return
        if (current.game.isFree(index)) {
            act(GameAction.Tap(index))
        } else if (index in current.game.present) {
            // A blocked tile only shakes (R-GAME-1).
            mutableState.value = current.copy(shake = Shake(index, ++shakes))
        }
    }

    fun undo() = act(GameAction.Undo)

    fun redo() = act(GameAction.Redo)

    fun restart() = act(GameAction.Restart)

    /** Hints are computed only when asked for (R-HELP-1). */
    fun hint() {
        val game = (mutableState.value as? GameUiState.Playing)?.game ?: return
        if (hinting?.isActive == true) return
        hinting = viewModelScope.launch {
            val pair = withContext(background) {
                val solver = ExactSolver(game.deal.board, game.deal.topology)
                val start = System.nanoTime()
                solver.hint(game.present, NodeBudget.HINT).also {
                    // Timing on real devices decides the hint budget.
                    if (BuildConfig.DEBUG) {
                        val millis = (System.nanoTime() - start) / NANOS_PER_MILLI
                        Log.d(TAG, "hint: ${solver.nodes} nodes in $millis ms")
                    }
                }
            }
            // The answer is dropped if the position changed meanwhile.
            val now = (mutableState.value as? GameUiState.Playing)?.game
            if (pair != null && now?.present == game.present) act(GameAction.Hint(pair))
        }
    }

    private fun act(action: GameAction) {
        val current = mutableState.value as? GameUiState.Playing ?: return
        val next = reduce(current.game, action, undoPolicy)
        if (next !== current.game) mutableState.value = playing(next)
    }

    private fun playing(game: GameState) = GameUiState.Playing(
        game = game,
        canUndo = game.canUndo(undoPolicy),
        canRedo = game.canRedo(undoPolicy),
        undoAllowed = undoPolicy != UndoPolicy.Off
    )
}
