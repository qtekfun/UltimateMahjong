// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong

import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import com.qtekfun.ultimatemahjong.engine.rules.GameStatus
import com.qtekfun.ultimatemahjong.engine.solve.ExactSolver
import com.qtekfun.ultimatemahjong.engine.solve.NodeBudget
import com.qtekfun.ultimatemahjong.ui.board.BOARD_TAG
import com.qtekfun.ultimatemahjong.ui.game.GameUiState

private const val WAIT_MILLIS = 60_000L

/** Plays the whole app in a test. */
internal class AppDriver(private val compose: ComposeTestRule, val scenario: ActivityScenario<MainActivity>) {
    fun waitFor(text: String) = compose.waitUntil(timeoutMillis = WAIT_MILLIS) {
        compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
    }

    fun waitForBoard() {
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) {
            state() is GameUiState.Playing && compose.onAllNodesWithTag(BOARD_TAG).fetchSemanticsNodes().isNotEmpty()
        }
        compose.waitForIdle()
    }

    fun state(): GameUiState {
        var state: GameUiState? = null
        scenario.onActivity { state = it.game.state.value }
        return state!!
    }

    fun playing() = state() as GameUiState.Playing

    /** Removes one pair, as the player would. */
    fun playOnePair() {
        val game = playing().game
        val pair = game.matchablePairs().first()
        scenario.onActivity {
            it.game.tap(pair.first)
            it.game.tap(pair.second)
        }
        compose.waitForIdle()
    }

    /** Clears the board, following the solver. */
    fun solve() {
        val game = playing().game
        val solver = ExactSolver(game.deal.board, game.deal.topology)
        while (playing().game.status != GameStatus.Won) {
            val pair = solver.hint(playing().game.present, NodeBudget.HINT)!!
            scenario.onActivity {
                it.game.tap(pair.first)
                it.game.tap(pair.second)
            }
        }
        compose.waitForIdle()
    }

    fun leaveSolvedGame() {
        // The solved notice and the control bar both have an exit button; the notice's is the last one.
        compose.onAllNodesWithText("Exit").onLast().performClick()
        compose.waitForIdle()
    }
}
