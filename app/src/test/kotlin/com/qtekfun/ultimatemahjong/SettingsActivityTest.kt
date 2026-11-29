// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ActivityScenario
import com.qtekfun.ultimatemahjong.data.UndoMode
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// covers R-AA-5 R-HELP-3 R-MODE-7 R-UI-4 R-UI-6
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = PHONE)
class SettingsActivityTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app by lazy { AppDriver(compose, ActivityScenario.launch(MainActivity::class.java)) }

    private val container get() = (RuntimeEnvironment.getApplication() as UltimateMahjongApp).container

    @After
    fun close() = app.scenario.close()

    private fun click(text: String) = compose.onNodeWithText(text).performScrollTo().performClick()

    private fun openSettings() {
        app.waitFor("Settings")
        click("Settings")
        app.waitFor("Large boards")
    }

    private fun leaveSettings() {
        compose.onNodeWithText("Back").performClick()
        app.waitFor("Free mode")
    }

    private fun playFree(difficulty: Int) {
        click("Free mode")
        app.waitFor("Play")
        compose.onNode(hasSetTextAction() and hasContentDescription("Difficulty"))
            .performScrollTo()
            .performTextReplacement("$difficulty")
        click("Play")
        app.waitForBoard()
    }

    @Test
    fun theSettingsAreReachedFromHomeAndApplyToTheNextGame() {
        openSettings()
        click("Off")
        click("Large boards")
        compose.waitUntil(timeoutMillis = 30_000) {
            container.settings.settings.value.let { it?.undoMode == UndoMode.Off && it.largeBoards }
        }
        compose.onNodeWithText("Off").assertIsOn()

        // The settings stay open when the activity is recreated.
        app.scenario.recreate()
        app.waitFor("Large boards")
        leaveSettings()

        playFree(difficulty = 32)

        compose.onNodeWithText("Undo").assertDoesNotExist()
        compose.onNodeWithText("Redo").assertDoesNotExist()
        assertTrue(app.playing().game.deal.board.size > 144)
    }

    private fun pressBack() = app.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }

    @Test
    fun aboutAndItsLicencesAreReachedAndLeftStepByStep() {
        openSettings()
        click("About UltimateMahjong")
        app.waitFor("Read the licence")

        click("Read the licence")
        app.waitFor("GPL-3.0-or-later")
        // Only the licence has this header now: the list of About is gone.
        compose.onNodeWithText("Source code").assertDoesNotExist()
        compose.onNodeWithText("Back").performClick()
        app.waitFor("Source code")
        pressBack()
        app.waitFor("Large boards")
        pressBack()
        app.waitFor("Free mode")
    }

    @Test
    fun theLanguageOfTheAppCanBeChosen() {
        openSettings()

        click("Español")
        compose.waitForIdle()

        assertEquals("es", AppCompatDelegate.getApplicationLocales().toLanguageTags())
    }
}
