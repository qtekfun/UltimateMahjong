// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import com.qtekfun.ultimatemahjong.data.NewGame
import com.qtekfun.ultimatemahjong.data.origin
import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.engine.rules.GameStatus
import com.qtekfun.ultimatemahjong.ui.game.rowOf
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// covers R-MODE-1 R-MODE-2 R-MODE-3 R-AA-5
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w400dp-h800dp-xhdpi")
class PathModeTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app by lazy { AppDriver(compose, ActivityScenario.launch(MainActivity::class.java)) }

    @After
    fun close() = app.scenario.close()

    @Test
    fun solvingTheLevelMovesThePathOnAndItCanBeReplayed() {
        app.waitFor("Continue path (level 1)")
        compose.onNodeWithText("Solved levels").assertDoesNotExist()

        compose.onNodeWithText("Continue path (level 1)").performClick()
        app.waitForBoard()
        assertEquals(1, app.playing().origin?.pathLevel)
        app.solve()
        app.leaveSolvedGame()

        app.waitFor("Continue path (level 2)")
        compose.onNodeWithText("Solved levels").performScrollTo().performClick()
        app.waitFor("Level 1")
        compose.onNodeWithText("Level 1").performClick()
        app.waitForBoard()
        assertEquals(1, app.playing().origin?.pathLevel)
        app.solve()
        app.leaveSolvedGame()

        // Replaying changes nothing.
        app.waitFor("Continue path (level 2)")
    }

    @Test
    fun losingDoesNotAdvance() {
        app.waitFor("Continue path (level 1)")
        // After the two ends are matched, no pair is left.
        val trap = rowOf(Face.B1, Face.C1, Face.D1, Face.C1, Face.D1, Face.B1)
        app.scenario.onActivity {
            it.game.play(trap, NewGame.path(1).origin())
            it.game.tap(0)
            it.game.tap(5)
        }
        app.waitFor("No pairs left")
        assertEquals(GameStatus.Stuck, app.playing().game.status)

        compose.onNodeWithText("Restart level").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Exit").performClick()

        app.waitFor("Continue path (level 1)")
        compose.onNodeWithText("Solved levels").assertDoesNotExist()
    }

    @Test
    fun theLevelThatWasLeftIsContinuedByThePathButtonAlone() {
        app.waitFor("Continue path (level 1)")
        compose.onNodeWithText("Continue path (level 1)").performClick()
        app.waitForBoard()
        app.playOnePair()
        val before = app.playing().game
        compose.onNodeWithText("Exit").performClick()

        app.waitFor("Continue path (level 1)")
        compose.onNodeWithText("Continue game").assertDoesNotExist()
        compose.onNodeWithText("Continue path (level 1)").performClick()
        app.waitForBoard()

        assertEquals(before.history, app.playing().game.history)
        compose.onNodeWithText("Hint").assertIsDisplayed()
    }

    @Test
    fun anotherGameThatWasLeftHasItsOwnButton() {
        app.waitFor("Free mode")
        compose.onNodeWithText("Free mode").performScrollTo().performClick()
        app.waitFor("Play")
        compose.onNodeWithText("Play").performScrollTo().performClick()
        app.waitForBoard()
        app.playOnePair()
        compose.onNodeWithText("Exit").performClick()

        app.waitFor("Continue game")
        compose.onNodeWithText("Continue path (level 1)").assertIsDisplayed()
    }
}
