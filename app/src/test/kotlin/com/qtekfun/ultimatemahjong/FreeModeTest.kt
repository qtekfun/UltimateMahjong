// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ActivityScenario
import com.qtekfun.ultimatemahjong.engine.format.formatSeed
import com.qtekfun.ultimatemahjong.ui.free.LAYOUT_GRID_TAG
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// covers R-MODE-4 R-MODE-5
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = PHONE)
class FreeModeTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app by lazy { AppDriver(compose, ActivityScenario.launch(MainActivity::class.java)) }

    @After
    fun close() = app.scenario.close()

    private fun openSetup() {
        compose.waitForIdle()
        app.waitFor("Free mode")
        compose.onNodeWithText("Free mode").performScrollTo().performClick()
        app.waitFor("Play")
    }

    private fun click(text: String) = compose.onNodeWithText(text).performScrollTo().performClick()

    private fun field(description: String) = compose.onNode(hasSetTextAction() and hasContentDescription(description))

    private fun chooseTurtle() {
        click("Classic")
        app.waitFor("Classic layouts")
        compose.waitUntil(timeoutMillis = 30_000) {
            compose.onAllNodes(hasTestTag(LAYOUT_GRID_TAG)).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag(LAYOUT_GRID_TAG).performScrollToNode(hasText("Turtle"))
        compose.onNodeWithText("Turtle").performClick()
        app.waitFor("Change")
    }

    @Test
    fun aClassicLayoutADifficultyAndASeedMakeTheGame() {
        openSetup()
        field("Difficulty").performScrollTo().performTextReplacement("7")
        chooseTurtle()
        compose.onNodeWithText("144 tiles").assertIsDisplayed()
        click("Typed")
        compose.onNodeWithText("Play").performScrollTo().assertIsNotEnabled()
        field("Seed").performScrollTo().performTextReplacement("1234")

        compose.onNodeWithText("Play").performScrollTo().assertIsEnabled().performClick()
        app.waitForBoard()

        val playing = app.playing()
        assertEquals(7, playing.origin?.difficulty)
        assertEquals("classic:turtle", playing.origin?.layout)
        assertEquals(formatSeed(1234), playing.origin?.seed)
        assertEquals("free", playing.origin?.mode)
        assertEquals(true, playing.typedSeed)
        assertEquals(144, playing.game.deal.board.size)
    }

    @Test
    fun theSliderSetsTheFieldAndTheFieldTakesMore() {
        openSetup()
        val slider = compose.onNode(
            SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress)
        )

        slider.performSemanticsAction(SemanticsActions.SetProgress) { it(40f) }
        field("Difficulty").assert(hasText("40"))
        field("Difficulty").performTextReplacement("a250b")
        field("Difficulty").assert(hasText("250"))
        field("Difficulty").performTextReplacement("")
        compose.onNodeWithText("Play").performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun theSuggestionIsPreselectedAndNeverForced() {
        openSetup()
        app.waitFor("Suggested: 5")
        field("Difficulty").assert(hasText("5"))
        compose.onNodeWithText("Suggested: 5").assertIsSelected()

        field("Difficulty").performScrollTo().performTextReplacement("30")
        compose.onNodeWithText("Suggested: 5").assertIsNotSelected()
        compose.onNodeWithText("Back").performClick()
        openSetup()
        field("Difficulty").assert(hasText("30"))

        click("Suggested: 5")
        field("Difficulty").assert(hasText("5"))
        compose.onNodeWithText("Suggested: 5").assertIsSelected()
    }

    @Test
    fun aSolvedGameRaisesTheNextSuggestion() {
        openSetup()
        app.waitFor("Suggested: 5")
        click("Play")
        app.waitForBoard()
        app.solve()
        app.leaveSolvedGame()

        openSetup()

        app.waitFor("Suggested: 6")
        field("Difficulty").assert(hasText("6"))
    }

    @Test
    fun theChoicesAreKeptWhileTheAppIsOpen() {
        openSetup()
        chooseTurtle()
        compose.onNodeWithText("Back").performClick()
        openSetup()

        app.waitFor("Turtle")
        compose.onNodeWithText("Classic").assertIsOn()
        // The list opens at the chosen layout, which is marked.
        click("Change")
        app.waitFor("Turtle")
        compose.onNodeWithText("Turtle").assertIsSelected()
        compose.onNodeWithText("Back").performClick()
        app.waitFor("Play")
        click("Random shape")
        compose.onNodeWithText("Change").assertDoesNotExist()
    }
}
