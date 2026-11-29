// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.game

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qtekfun.ultimatemahjong.BuildConfig
import com.qtekfun.ultimatemahjong.data.GameAutosave
import com.qtekfun.ultimatemahjong.data.LevelSource
import com.qtekfun.ultimatemahjong.data.NewGame
import com.qtekfun.ultimatemahjong.data.origin
import com.qtekfun.ultimatemahjong.engine.format.LevelOrigin
import com.qtekfun.ultimatemahjong.engine.model.Board
import com.qtekfun.ultimatemahjong.engine.rules.Deal
import com.qtekfun.ultimatemahjong.engine.rules.GameAction
import com.qtekfun.ultimatemahjong.engine.rules.GameState
import com.qtekfun.ultimatemahjong.engine.rules.GameStatus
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
    /**
     * No game open. [canContinue] says whether there is one to go back to, and [pathLevel] which path level that one
     * is, if it is one.
     */
    data class Idle(val canContinue: Boolean = false, val pathLevel: Int? = null) : GameUiState

    /** The level is being generated. */
    data object Preparing : GameUiState

    data class Playing(
        val game: GameState,
        val canUndo: Boolean,
        val canRedo: Boolean,
        val undoAllowed: Boolean,
        val shake: Shake? = null,
        /** Which level this is, if it is known. */
        val origin: LevelOrigin? = null,
        /** Whether the player typed the seed of this free game. */
        val typedSeed: Boolean = false,
        /** Set only once the game is solved, so that no time can be shown during play (R-AA-3). */
        val activeMs: Long? = null
    ) : GameUiState
}

/** The game screen on top of the engine's reducer. All rules live in the engine. */
// One short function for each thing that can be done with a game; splitting them would only share the same state.
@Suppress("TooManyFunctions")
class GameViewModel(
    private val levels: LevelSource,
    undoPolicy: UndoPolicy = UndoPolicy.Unlimited,
    private val background: CoroutineDispatcher = Dispatchers.Default,
    private val autosave: GameAutosave? = null,
    clock: GameClock = GameClock()
) : ViewModel() {
    private val mutableState = MutableStateFlow<GameUiState>(
        if (autosave == null) GameUiState.Idle() else GameUiState.Preparing
    )
    val state: StateFlow<GameUiState> = mutableState.asStateFlow()

    /** Follows the undo setting, also for a game already on screen. Undos already used count against a new limit. */
    var undoPolicy: UndoPolicy = undoPolicy
        set(value) {
            field = value
            val current = mutableState.value as? GameUiState.Playing ?: return
            mutableState.value = playing(current.game, value, current.activeMs).copy(shake = current.shake)
        }

    private var preparing: Job? = null
    private var hinting: Job? = null
    private var shakes = 0

    private val session = GameSession(autosave, clock)

    /** The saved game the player has left. */
    private var left: GameState? = null

    init {
        if (autosave != null) {
            preparing = viewModelScope.launch { restore(autosave) }
        }
    }

    /** Goes back to the saved game: at once if the player was in it, otherwise it is offered. */
    private suspend fun restore(autosave: GameAutosave) {
        val saved = autosave.load()
        val restored = saved?.let { withContext(background) { it.restore() } }
        val game = restored?.first
        if (game != null) session.restore(saved, restored.second)
        if (game != null && saved.open) {
            session.time.inPlay = true
            mutableState.value = session.describe(playing(game, undoPolicy))
        } else {
            left = game
            mutableState.value = idle(left, session.origin)
        }
    }

    /** Generates and opens a game. Asking for the path level that was left goes back to it instead. */
    fun newGame(choice: NewGame) {
        exit()
        if (choice.pathLevel != null && choice.pathLevel == (state.value as GameUiState.Idle).pathLevel) {
            resume()
            return
        }
        mutableState.value = GameUiState.Preparing
        preparing = viewModelScope.launch {
            val level = withContext(background) { generate(levels, choice) }
            if (level == null) {
                mutableState.value = idle(left, session.origin)
            } else {
                play(level.first, level.second, choice.typedSeed)
            }
        }
    }

    /** Opens [board] as a game from the start. The game that was open or left is given up. */
    fun play(board: Board, from: LevelOrigin? = null, typedSeed: Boolean = false) {
        ((mutableState.value as? GameUiState.Playing)?.game ?: left)?.let(session::abandon)
        left = null
        session.start(from, typedSeed)
        show(GameState.start(Deal(board)))
    }

    /** Goes back to the game that was left. */
    fun resume() {
        val game = left ?: return
        left = null
        show(game)
    }

    /**
     * Gives up a path game that was left, and forgets it. For resetting the path, which that game would otherwise
     * outlive.
     */
    fun giveUpPathGame() {
        val game = left?.takeIf { session.origin?.pathLevel != null } ?: return
        session.discard(game)
        left = null
        mutableState.value = idle(left, session.origin)
    }

    fun exit() {
        preparing?.cancel()
        hinting?.cancel()
        val game = (mutableState.value as? GameUiState.Playing)?.game
        if (game != null && game.status != GameStatus.Won) {
            left = game
            session.save(game, open = false)
        }
        session.time.inPlay = false
        mutableState.value = idle(left, session.origin)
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

    /** Applies a move such as undo, redo or restart; taps go through [tap]. */
    fun act(action: GameAction) {
        val current = mutableState.value as? GameUiState.Playing ?: return
        val next = reduce(current.game, action, undoPolicy)
        // A restart gives the game up and begins a new one, so its time starts again, as its counters do.
        if (action == GameAction.Restart) {
            session.abandon(current.game)
            session.restart()
        }
        if (next !== current.game) show(next)
    }

    /**
     * Follows the activity: time only counts while it is resumed (design §9.4), and pausing saves it, since the system
     * may close the app without another move.
     */
    fun setScreenResumed(resumed: Boolean) {
        session.time.screenResumed = resumed
        val game = (mutableState.value as? GameUiState.Playing)?.game
        if (!resumed && game != null && game.status != GameStatus.Won) session.save(game, open = true)
    }

    /** Shows [game] and writes it down. */
    private fun show(game: GameState) {
        val won = game.status == GameStatus.Won
        session.time.inPlay = !won
        val activeMs = session.time.millis.takeIf { won }
        mutableState.value = session.describe(playing(game, undoPolicy, activeMs))
        if (won) session.solved(game) else session.save(game, open = true)
    }
}

/** The deal of [choice], or null if it cannot be made, as with a custom layout that has been deleted. */
private fun generate(levels: LevelSource, choice: NewGame): Pair<Board, LevelOrigin>? = try {
    val resolved = levels.resolve(choice)
    levels.board(resolved) to resolved.origin()
} catch (failure: IllegalStateException) {
    Log.w(TAG, "no level for this choice", failure)
    null
}

/** No game open; [left] is the one that can be continued, with the [origin] it came from. */
private fun idle(left: GameState?, origin: LevelOrigin?) =
    GameUiState.Idle(canContinue = left != null, pathLevel = origin?.pathLevel.takeIf { left != null })

private fun playing(game: GameState, undoPolicy: UndoPolicy, activeMs: Long? = null) = GameUiState.Playing(
    game = game,
    canUndo = game.canUndo(undoPolicy),
    canRedo = game.canRedo(undoPolicy),
    undoAllowed = undoPolicy != UndoPolicy.Off,
    activeMs = activeMs
)
