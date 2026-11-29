// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ActivityScenario
import com.qtekfun.ultimatemahjong.engine.rules.GameStatus
import com.qtekfun.ultimatemahjong.ui.game.GameUiState
import java.time.Duration
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowSystemClock

// covers R-END-1 R-END-2 R-END-3 R-END-4 R-MODE-2 R-AA-1
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = PHONE)
class EndScreenFlowTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app by lazy { AppDriver(compose, ActivityScenario.launch(MainActivity::class.java)) }

    @After
    fun close() = app.scenario.close()

    private fun node(text: String) = compose.onNodeWithText(text)

    private fun field(description: String) = compose.onNode(hasSetTextAction() and hasContentDescription(description))

    private fun finishLevelOne() {
        app.waitFor("Continue path (level 1)")
        node("Continue path (level 1)").performClick()
        app.waitForBoard()
        app.solve()
        app.waitFor("Level 1 solved")
        compose.waitForIdle()
    }

    private fun assertTwoEqualChoicesWithNoDefault() {
        val on = node("Continue").assertIsDisplayed().assertIsNotFocused().fetchSemanticsNode()
        val out = node("Exit").assertIsDisplayed().assertIsNotFocused().fetchSemanticsNode()
        assertEquals(on.size, out.size)
        assertEquals(on.boundsInRoot.top, out.boundsInRoot.top)
    }

    @Test
    fun finishingAPathLevelShowsTheEndScreenAndContinueStartsTheNext() {
        finishLevelOne()

        assertTwoEqualChoicesWithNoDefault()
        node("Export level").assertIsNotEnabled()
        node("Hints used").assertIsDisplayed()
        // Nothing starts by itself, however long the player waits.
        ShadowSystemClock.advanceBy(Duration.ofMinutes(10))
        compose.mainClock.advanceTimeBy(Duration.ofMinutes(10).toMillis())
        assertEquals(GameStatus.Won, app.playing().game.status)

        node("Continue").performClick()
        compose.waitUntil(timeoutMillis = 60_000) {
            (app.state() as? GameUiState.Playing)?.origin?.pathLevel == 2
        }
        app.waitForBoard()

        assertEquals(2, app.playing().origin?.pathLevel)
        assertNotEquals(GameStatus.Won, app.playing().game.status)
    }

    @Test
    fun exitGoesHomeWithThePathMovedOn() {
        finishLevelOne()

        node("Exit").performClick()

        app.waitFor("Continue path (level 2)")
        node("Continue game").assertDoesNotExist()
        node("Level 1 solved").assertDoesNotExist()
    }

    @Test
    fun afterAFreeGameContinueGoesBackToTheSetupWithTheSameChoices() {
        app.waitFor("Free mode")
        node("Free mode").performScrollTo().performClick()
        app.waitFor("Play")
        field("Difficulty").performScrollTo().performTextReplacement("2")
        node("Typed").performScrollTo().performClick()
        field("Seed").performScrollTo().performTextReplacement("77")
        node("Play").performScrollTo().performClick()
        app.waitForBoard()
        app.solve()
        app.waitFor("Level solved")
        compose.waitForIdle()
        assertTwoEqualChoicesWithNoDefault()

        node("Continue").performClick()

        app.waitFor("Play")
        compose.waitForIdle()
        field("Difficulty").assert(hasText("2"))
        field("Seed").performScrollTo().assert(hasText("77"))
        node("Level solved").assertDoesNotExist()
    }
}
