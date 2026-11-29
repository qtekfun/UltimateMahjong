// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.home

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.qtekfun.ultimatemahjong.ui.theme.UltimateMahjongTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// covers R-AA-1 R-AA-5
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w400dp-h800dp-xhdpi")
class HomeScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val started = mutableListOf<Pair<Int, String?>>()
    private var continued = 0

    private fun show(canContinue: Boolean = false) {
        val onContinue: () -> Unit = { continued++ }
        compose.setContent {
            UltimateMahjongTheme {
                HomeScreen(
                    onStart = { difficulty, layout -> started += difficulty to layout },
                    onContinue = onContinue.takeIf { canContinue }
                )
            }
        }
    }

    private fun node(text: String) = compose.onNodeWithText(text)

    private fun click(text: String) = node(text).performScrollTo().performClick()

    @Test
    fun withoutASavedGameThereIsNothingToContinue() {
        show()

        node("Continue game").assertDoesNotExist()
        node("Free mode").assertIsDisplayed()
        node("Play").assertIsDisplayed()
        // Destinations that do not exist yet are not offered.
        listOf("Statistics", "Import", "Settings").forEach { node(it).assertDoesNotExist() }
    }

    @Test
    fun aSavedGameCanBeContinued() {
        show(canContinue = true)

        click("Continue game")

        assertEquals(1, continued)
        assertEquals(emptyList<Pair<Int, String?>>(), started)
    }

    @Test
    fun playStartsWithTheDefaultsAndThenWithTheChoices() {
        show()

        click("Play")
        click("40")
        click("Turtle")
        click("Play")
        click("Random shape")
        click("Play")

        assertEquals(listOf(5 to null, 40 to "turtle", 40 to null), started)
    }

    @Test
    fun exactlyOneOptionOfEachChoiceIsOn() {
        show()
        node("5").assertIsOn()
        node("Random shape").assertIsOn()

        click("20")
        // Choosing it again does not turn it off.
        click("20")

        node("20").assertIsOn()
        node("5").assertIsOff()
        node("Turtle").assertIsOff()
    }

    @Test
    fun theChoicesSurviveARecreation() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent { HomeScreen(onStart = { difficulty, layout -> started += difficulty to layout }) }
        click("80")
        click("Turtle")

        restoration.emulateSavedInstanceStateRestore()

        node("80").assertIsOn()
        node("Turtle").assertIsOn()
        click("Play")
        assertEquals(listOf(80 to "turtle"), started)
    }

    @Test
    @Config(qualifiers = "w800dp-h360dp-land-xhdpi")
    fun everythingCanBeReachedInLandscape() {
        show(canContinue = true)

        node("Continue game").assertIsDisplayed()
        click("150")
        click("Play")

        assertEquals(listOf(150 to null), started)
    }

    @Test
    @Config(qualifiers = "es-w320dp-h480dp-xhdpi")
    fun aSmallScreenScrollsToPlayInSpanish() {
        show(canContinue = true)

        click("Continuar la partida")
        click("Tortuga")
        click("Jugar")

        assertEquals(1, continued)
        assertEquals(listOf(5 to "turtle"), started)
    }
}
