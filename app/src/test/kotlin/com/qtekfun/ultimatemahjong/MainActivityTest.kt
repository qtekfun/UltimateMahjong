// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.ui.board.BOARD_TAG
import com.qtekfun.ultimatemahjong.ui.game.GameUiState
import com.qtekfun.ultimatemahjong.ui.game.rowOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// covers R-GAME-7
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w400dp-h800dp-xhdpi")
class MainActivityTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private fun waitFor(text: String) = compose.waitUntil(timeoutMillis = 30_000) {
        compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
    }

    private fun waitForBoard() = compose.waitUntil(timeoutMillis = 30_000) {
        compose.onAllNodesWithTag(BOARD_TAG).fetchSemanticsNodes().isNotEmpty()
    }

    private fun ActivityScenario<MainActivity>.playing(): GameUiState.Playing {
        var state: GameUiState? = null
        onActivity { state = it.game.state.value }
        return state as GameUiState.Playing
    }

    private fun ActivityScenario<MainActivity>.playOnePair() {
        compose.onNodeWithText("Hint").performClick()
        compose.waitUntil(timeoutMillis = 30_000) { playing().game.hint != null }
        val pair = playing().game.hint!!
        onActivity {
            it.game.tap(pair.first)
            it.game.tap(pair.second)
        }
        compose.waitForIdle()
    }

    // covers R-GAME-6
    @Test
    fun turningThePhoneKeepsTheGame() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        waitFor("Free mode")
        scenario.onActivity { it.game.play(rowOf(Face.B1, Face.D1, Face.D1, Face.B1)) }
        waitForBoard()
        scenario.onActivity { it.game.tap(0) }
        compose.waitForIdle()
        val before = scenario.playing().game

        RuntimeEnvironment.setQualifiers("+land")
        scenario.recreate()
        waitForBoard()

        // The selection too, which is not saved to disk.
        assertEquals(0, before.selected)
        assertEquals(before, scenario.playing().game)
        scenario.close()
    }

    @Test
    fun aGameSurvivesTheProcessAndCanBeLeftAndContinued() {
        val first = ActivityScenario.launch(MainActivity::class.java)
        waitFor("Free mode")
        compose.onNodeWithText("Free mode").performScrollTo().performClick()
        waitFor("Play")
        compose.onNodeWithText("Play").performScrollTo().performClick()
        waitForBoard()
        first.playOnePair()
        val before = first.playing().game
        compose.waitForIdle()
        // Closing the activity discards its view model, as process death does.
        first.close()

        val second = ActivityScenario.launch(MainActivity::class.java)
        waitForBoard()
        val after = second.playing().game
        assertEquals(before.deal.board, after.deal.board)
        assertEquals(before.history, after.history)
        assertEquals(1, after.hintsUsed)

        compose.onNodeWithText("Exit").performClick()
        compose.waitForIdle()
        second.close()

        // A game that was left is offered, not opened.
        val third = ActivityScenario.launch(MainActivity::class.java)
        waitFor("Continue game")
        compose.onNodeWithText("Continue game").performClick()
        waitForBoard()
        assertEquals(before.history, third.playing().game.history)
        compose.onNodeWithText("Hint").assertIsDisplayed()
        third.close()
    }
}
