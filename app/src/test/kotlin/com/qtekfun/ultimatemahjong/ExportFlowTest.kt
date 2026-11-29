// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong

import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// covers R-EXP-1
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = PHONE)
class ExportFlowTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app by lazy { AppDriver(compose, ActivityScenario.launch(MainActivity::class.java)) }

    @After
    fun close() = app.scenario.close()

    private fun startGame() {
        app.waitFor("Continue path (level 1)")
        compose.onNodeWithText("Continue path (level 1)").performClick()
        app.waitForBoard()
    }

    /** Taps [choice] in the export dialog and returns the intent it started. */
    private fun choose(choice: String): Intent {
        app.waitFor("Save to a file")
        compose.onNodeWithText(choice).performClick()
        compose.waitForIdle()
        var started: Intent? = null
        app.scenario.onActivity { started = shadowOf(it).nextStartedActivityForResult?.intent }
        return started!!
    }

    @Test
    fun theGameMenuSavesTheLevelWithTheSystemPicker() {
        startGame()
        compose.onNodeWithText("Export").performClick()

        val picker = choose("Save to a file")

        assertEquals(Intent.ACTION_CREATE_DOCUMENT, picker.action)
        assertEquals("application/json", picker.type)
        val name = picker.getStringExtra(Intent.EXTRA_TITLE)!!
        assertTrue(name, name.startsWith("ultimatemahjong-path-d1-0x"))
    }

    @Test
    fun theEndScreenSharesTheLevel() {
        startGame()
        app.solve()
        app.waitFor("Export level")
        compose.waitForIdle()
        compose.onNodeWithText("Export level").performScrollTo().assertIsDisplayed().performClick()

        val chooser = choose("Share")

        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        // The end screen stays as it was.
        compose.onNodeWithText("Level 1 solved").assertIsDisplayed()
    }
}
