// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.isNotEnabled
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What the statistics screen and the suggestion say. */
private val STATISTICS_WORDS = listOf(
    "Statistics", "Played", "Solved", "Games", "History", "Overview", "Average", "Difficulty", "Suggested", "Time"
)

// covers R-STAT-2 R-STAT-3 R-AA-3 R-AA-5
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = PHONE)
class StatisticsFlowTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app by lazy { AppDriver(compose, ActivityScenario.launch(MainActivity::class.java)) }

    @After
    fun close() = app.scenario.close()

    private fun click(text: String) = compose.onNodeWithText(text).performScrollTo().performClick()

    private fun solveLevelOne() {
        app.waitFor("Continue path (level 1)")
        click("Continue path (level 1)")
        app.waitForBoard()
        app.solve()
        app.leaveSolvedGame()
        app.waitFor("Continue path (level 2)")
    }

    private fun openHistory() {
        click("Statistics")
        app.waitFor("History")
        compose.onNodeWithText("History").performClick()
        app.waitFor("Play again")
    }

    private fun assertNoStatisticIsShown() {
        STATISTICS_WORDS.forEach {
            compose.onNodeWithText(it, substring = true, ignoreCase = true).assertDoesNotExist()
        }
        // No running time either.
        val clock = Regex("""\d+:\d\d""")
        val time = SemanticsMatcher("shows a time") { it.config.toString().contains(clock) }
        compose.onNode(time).assertDoesNotExist()
    }

    @Test
    fun noStatisticAppearsOnTheGameScreenThoughThereIsAHistory() {
        solveLevelOne()

        click("Continue path (level 2)")
        app.waitForBoard()

        compose.onNodeWithText("Hint").assertIsDisplayed()
        assertNoStatisticIsShown()
        app.playOnePair()
        assertNoStatisticIsShown()
    }

    @Test
    fun aPathGameOfTheHistoryCanBePlayedAgain() {
        solveLevelOne()
        openHistory()

        compose.onNodeWithText("Play again").performClick()
        app.waitForBoard()

        assertEquals(1, app.playing().origin?.pathLevel)
    }

    private fun reset(button: String) {
        // Disabled until the data it would erase has been read: a click before that does nothing.
        compose.waitUntil(timeoutMillis = 30_000) {
            compose.onAllNodes(hasText(button) and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
        click(button)
        compose.waitUntil(timeoutMillis = 30_000) {
            compose.onAllNodes(hasText("Reset")).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Reset").performClick()
        compose.waitUntil(timeoutMillis = 30_000) {
            compose.onAllNodes(hasText(button) and isNotEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
    }

    // covers R-STAT-5
    @Test
    fun theStatisticsAndThePathAreResetSeparatelyInSettings() {
        solveLevelOne()
        click("Continue path (level 2)")
        app.waitForBoard()
        app.playOnePair()
        compose.onNodeWithText("Exit").performClick()
        app.waitFor("Settings")
        click("Settings")
        app.waitFor("Reset path progress")

        reset("Reset path progress")
        compose.onNodeWithText("Back").performClick()
        app.waitFor("Continue path (level 1)")
        compose.onNodeWithText("Continue game").assertDoesNotExist()
        compose.onNodeWithText("Solved levels").assertDoesNotExist()
        // The history is kept, and the level in progress went into it.
        click("Statistics")
        app.waitFor("History")
        compose.onNodeWithText("History").performClick()
        app.waitFor("Level 2")
        compose.onNodeWithText("Back").performClick()

        app.waitFor("Settings")
        click("Settings")
        app.waitFor("Reset statistics")
        reset("Reset statistics")
        compose.onNodeWithText("Back").performClick()
        app.waitFor("Statistics")
        click("Statistics")
        app.waitFor("The games you solve or give up will be listed here.")
    }

    // covers R-EXP-1
    @Test
    fun aPathGameOfTheHistoryCanBeExported() {
        solveLevelOne()
        openHistory()

        compose.onNodeWithText("Export").performClick()

        // The level is generated again before the file is offered.
        app.waitFor("Save to a file")
        compose.onNodeWithText("ultimatemahjong-path-d1-0x", substring = true).assertIsDisplayed()
    }

    @Test
    fun aFreeGameIsPlayedAgainOnTheSameBoard() {
        app.waitFor("Free mode")
        click("Free mode")
        app.waitFor("Play")
        click("Play")
        app.waitForBoard()
        val board = app.playing().game.deal.board
        val origin = app.playing().origin
        app.solve()
        app.leaveSolvedGame()
        app.waitFor("Statistics")
        openHistory()

        compose.onNodeWithText("Play again").performClick()
        app.waitForBoard()

        assertEquals(board, app.playing().game.deal.board)
        assertEquals(origin, app.playing().origin)
    }
}
