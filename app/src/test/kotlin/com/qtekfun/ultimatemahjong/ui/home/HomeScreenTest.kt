// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.home

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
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

    private val chosen = mutableListOf<String>()

    private fun show(canContinue: Boolean = false, level: Int? = null) {
        val onContinue: () -> Unit = { chosen += "continue" }
        compose.setContent {
            UltimateMahjongTheme {
                HomeScreen(
                    onFreeMode = { chosen += "free" },
                    onContinue = onContinue.takeIf { canContinue },
                    entries = HomeEntries(onImport = { chosen += "import" }, onStatistics = { chosen += "stats" }),
                    path = level?.let {
                        PathEntry(it, { chosen += "path" }, { chosen += "list" }.takeIf { _ -> level > 1 })
                    }
                )
            }
        }
    }

    private fun node(text: String) = compose.onNodeWithText(text)

    private fun click(text: String) = node(text).performScrollTo().performClick()

    @Test
    fun withoutASavedGameThereIsNothingToContinue() {
        show(level = 1)

        node("Continue game").assertDoesNotExist()
        node("Solved levels").assertDoesNotExist()
        node("Free mode").assertIsDisplayed()
    }

    @Test
    fun theHomeScreenShowsTheseTextsAndNothingElse() {
        show(canContinue = true, level = 8)

        val shown = compose
            .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .flatMap { node -> node.config[SemanticsProperties.Text].map { it.text } }

        // No badge, counter or "new" mark anywhere: the only number is the path level of R-AA-5.
        val expected = listOf(
            "Continue game",
            "Continue path (level 8)",
            "Free mode",
            "Import",
            "Settings",
            "Solved levels",
            "Statistics",
            "UltimateMahjong"
        )
        assertEquals(expected, shown.sorted())
    }

    @Test
    fun theSettingsAreOffered() {
        var opened = 0
        compose.setContent { HomeScreen(onFreeMode = {}, entries = HomeEntries(onSettings = { opened++ })) }

        click("Settings")

        assertEquals(1, opened)
    }

    @Test
    fun everyChoiceLeadsWhereItSays() {
        show(canContinue = true, level = 8)

        click("Continue game")
        click("Continue path (level 8)")
        click("Free mode")
        click("Solved levels")
        click("Statistics")
        click("Import")

        assertEquals(listOf("continue", "path", "free", "list", "stats", "import"), chosen)
    }

    @Test
    @Config(qualifiers = "w800dp-h360dp-land-xhdpi")
    fun everythingCanBeReachedInLandscape() {
        show(canContinue = true, level = 8)

        click("Continue game")
        click("Solved levels")
        click("Statistics")

        assertEquals(listOf("continue", "list", "stats"), chosen)
    }

    @Test
    @Config(qualifiers = "es-w320dp-h480dp-xhdpi")
    fun aSmallScreenScrollsToEverythingInSpanish() {
        show(canContinue = true, level = 8)

        click("Continuar la partida")
        click("Continuar el camino (nivel 8)")
        click("Modo libre")
        click("Niveles resueltos")
        click("Estadísticas")

        assertEquals(listOf("continue", "path", "free", "list", "stats"), chosen)
    }
}
