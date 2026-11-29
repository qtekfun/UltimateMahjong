// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.end

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.qtekfun.ultimatemahjong.PHONE
import com.qtekfun.ultimatemahjong.PHONE_DARK
import com.qtekfun.ultimatemahjong.PHONE_LAND
import com.qtekfun.ultimatemahjong.PHONE_LAND_DARK
import com.qtekfun.ultimatemahjong.savePicture
import com.qtekfun.ultimatemahjong.ui.theme.UltimateMahjongTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// covers R-END-1 R-END-2 R-END-4
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = PHONE)
class EndScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val chosen = mutableListOf<String>()

    private fun show(pathLevel: Int? = 12, difficulty: Int? = 12, export: Boolean = false) {
        val onExport: () -> Unit = { chosen += "export" }
        compose.setContent {
            UltimateMahjongTheme {
                EndScreen(
                    SolvedSummary(pathLevel, difficulty, activeMs = 754_999, hints = 2, undos = 3),
                    onContinue = { chosen += "continue" },
                    onExit = { chosen += "exit" },
                    onExport = onExport.takeIf { export }
                )
            }
        }
    }

    private fun node(text: String) = compose.onNodeWithText(text)

    /** Both choices have the same size and neither has the focus. */
    private fun assertEqualChoices(continueText: String, exitText: String) {
        val on = node(continueText).assertIsNotFocused().fetchSemanticsNode()
        val out = node(exitText).assertIsNotFocused().fetchSemanticsNode()
        assertEquals(on.size, out.size)
    }

    @Test
    fun itSaysHowTheGameWent() {
        show()

        node("Level 12 solved").assertIsDisplayed()
        // Name and value are read as one.
        node("Difficulty").assertIsDisplayed()
        node("12:34").assertIsDisplayed()
        node("Hints used").assertIsDisplayed()
        node("2").assertIsDisplayed()
        node("3").assertIsDisplayed()
        assertEqualChoices("Continue", "Exit")
        compose.savePicture("end-portrait-light")
    }

    @Test
    fun theChoicesAndTheExportDoWhatTheySay() {
        show(pathLevel = null, difficulty = null, export = true)

        node("Level solved").assertIsDisplayed()
        node("Difficulty").assertDoesNotExist()
        node("Continue").performClick()
        node("Exit").performClick()
        node("Export level").assertIsEnabled().performClick()

        assertEquals(listOf("continue", "exit", "export"), chosen)
    }

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun dark() {
        show()
        compose.savePicture("end-portrait-dark")
    }

    @Test
    @Config(qualifiers = PHONE_LAND)
    fun everythingFitsInLandscape() {
        show()

        node("Level 12 solved").assertIsDisplayed()
        node("Undos used").assertIsDisplayed()
        node("Export level").assertIsDisplayed()
        assertEqualChoices("Continue", "Exit")
        compose.savePicture("end-landscape-light")
    }

    @Test
    @Config(qualifiers = PHONE_LAND_DARK)
    fun darkLandscape() {
        show()
        compose.savePicture("end-landscape-dark")
    }

    @Test
    @Config(qualifiers = "es-w320dp-h480dp-xhdpi")
    fun theChoicesStayEqualOnASmallScreenInSpanish() {
        show()

        node("Continuar").performScrollTo()
        assertEqualChoices("Continuar", "Salir")
        compose.savePicture("end-small-es")
    }
}
