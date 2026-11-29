// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.game

import android.os.SystemClock
import com.qtekfun.ultimatemahjong.data.ActiveTime
import com.qtekfun.ultimatemahjong.data.GameAutosave
import com.qtekfun.ultimatemahjong.data.GameRecord
import com.qtekfun.ultimatemahjong.data.GameResult
import com.qtekfun.ultimatemahjong.data.PlayTime
import com.qtekfun.ultimatemahjong.data.SavedGame
import com.qtekfun.ultimatemahjong.data.abandonedAs
import com.qtekfun.ultimatemahjong.engine.format.LevelOrigin
import com.qtekfun.ultimatemahjong.engine.rules.GameState

/** [elapsed] is monotonic and measures durations; [wall] is the date, for the history. Both in milliseconds. */
data class GameClock(
    val elapsed: () -> Long = SystemClock::elapsedRealtime,
    val wall: () -> Long = System::currentTimeMillis
)

/**
 * What is kept about the open or saved game besides its moves, and the writing of both: the saved game after every
 * change, and one record in the history when a game ends for good (R-STAT-1).
 */
internal class GameSession(private val autosave: GameAutosave?, private val clock: GameClock) {
    val time = ActiveTime(clock.elapsed)

    var origin: LevelOrigin? = null
        private set
    private var typedSeed = false
    private var startedAt = 0L

    /** Adds to [state] what is known about the game it shows. */
    fun describe(state: GameUiState.Playing) = state.copy(origin = origin, typedSeed = typedSeed)

    fun start(from: LevelOrigin?, typed: Boolean) {
        origin = from
        typedSeed = typed
        restart()
    }

    /** The same deal from the beginning. */
    fun restart() {
        startedAt = clock.wall()
        time.reset()
    }

    fun restore(saved: SavedGame, from: LevelOrigin?) {
        origin = from
        typedSeed = saved.typedSeed
        // Games saved by the first version do not say when they started.
        startedAt = saved.startedAt.takeIf { it > 0 } ?: clock.wall()
        time.reset(saved.activeMs.coerceAtLeast(0))
    }

    fun save(game: GameState, open: Boolean) {
        autosave?.save(
            SavedGame.of(game, origin, open, time.millis).copy(startedAt = startedAt, typedSeed = typedSeed)
        )
    }

    /** A solved game goes to the history and is not kept to be resumed (R-GAME-7). */
    fun solved(game: GameState) {
        record(game, GameResult.Won)
        autosave?.clear()
    }

    /** [game] will not be played any further. */
    fun abandon(game: GameState) {
        game.abandonedAs()?.let { record(game, it) }
    }

    /** Gives [game] up and keeps nothing of it to be resumed. */
    fun discard(game: GameState) {
        abandon(game)
        autosave?.clear()
    }

    private fun record(game: GameState, result: GameResult) {
        val played = PlayTime(startedAt, clock.wall(), time.millis)
        autosave?.record(GameRecord.of(game, origin, played, result))
    }
}
