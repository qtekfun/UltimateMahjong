// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.qtekfun.ultimatemahjong.data.AppSettings
import com.qtekfun.ultimatemahjong.data.ThemeMode
import com.qtekfun.ultimatemahjong.data.UndoMode
import com.qtekfun.ultimatemahjong.ui.board.TileTheme
import com.qtekfun.ultimatemahjong.ui.theme.UltimateMahjongTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// covers R-HELP-3 R-AA-4 R-UI-1 R-UI-2 R-UI-3 R-UI-4 R-MODE-7
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w400dp-h800dp-xhdpi")
class SettingsScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private var settings by mutableStateOf(AppSettings())
    private var language by mutableStateOf(AppLanguage.System)
    private var back = 0
    private var about = 0

    private fun show(initial: AppSettings = AppSettings()) {
        settings = initial
        compose.setContent {
            UltimateMahjongTheme {
                SettingsScreen(
                    settings = settings,
                    onChange = { settings = it(settings) },
                    language = LanguageChoice(language) { language = it },
                    onBack = { back++ },
                    onAbout = { about++ }
                )
            }
        }
    }

    private fun node(text: String) = compose.onNodeWithText(text)

    private fun click(text: String) = node(text).performScrollTo().performClick()

    @Test
    fun theDefaultsAreShown() {
        show()

        node("Unlimited").assertIsOn()
        node("Classic").assertIsOn()
        node("Undos per game").assertDoesNotExist()
        listOf("Large boards", "Index labels", "Dim blocked tiles", "Wallpaper colours", "Tile sound").forEach {
            node(it).assertIsOff()
        }
        node("Vibration").assertIsOn()
        // Theme and language both follow the system.
        compose.onAllNodesWithText("System").apply {
            get(0).assertIsOn()
            get(1).assertIsOn()
        }
    }

    @Test
    fun theUndoLimitIsOfferedOnlyForLimitedUndo() {
        show()

        click("Limited")
        click("5")

        assertEquals(UndoMode.Limited, settings.undoMode)
        assertEquals(5, settings.undoLimit)

        click("Off")

        assertEquals(UndoMode.Off, settings.undoMode)
        node("Undos per game").assertDoesNotExist()
    }

    @Test
    fun everySwitchChangesItsSetting() {
        show()

        listOf("Large boards", "Index labels", "Dim blocked tiles", "Wallpaper colours", "Tile sound", "Vibration")
            .forEach(::click)

        assertEquals(
            AppSettings(
                largeBoards = true,
                indexLabels = true,
                dimBlocked = true,
                dynamicColor = true,
                tileSound = true,
                haptics = false
            ),
            settings
        )
    }

    @Test
    fun theThemesCanBeChosen() {
        show()

        // "Dark" names a tile theme first and the app theme second.
        compose.onAllNodesWithText("Dark").onFirst().performScrollTo().performClick()
        assertEquals(TileTheme.Dark, settings.tileTheme)

        compose.onAllNodesWithText("Dark").onLast().performScrollTo().performClick()
        assertEquals(ThemeMode.Dark, settings.themeMode)

        click("Light")
        assertEquals(ThemeMode.Light, settings.themeMode)
    }

    @Test
    fun highContrastForcesIndexLabelsAndKeepsTheStoredChoice() {
        show()

        click("High contrast")

        node("Index labels").assertIsOn().assertIsNotEnabled()
        node("Always on with high contrast tiles.").assertExists()
        assertEquals(false, settings.indexLabels)
        click("Classic")
        node("Index labels").assertIsOff()
    }

    @Test
    fun theLanguageIsChosenApart() {
        show()

        click("Español")

        assertEquals(AppLanguage.Spanish, language)
        assertEquals(AppSettings(), settings)
    }

    @Test
    fun aboutIsReachedFromHere() {
        show()

        click("About UltimateMahjong")

        assertEquals(1, about)
    }

    @Test
    fun theArrowGoesBack() {
        show()

        compose.onNodeWithText("Back").performClick()

        assertEquals(1, back)
    }

    @Test
    @Config(qualifiers = "es-w800dp-h360dp-land-xhdpi")
    fun everythingCanBeReachedInLandscapeInSpanish() {
        show()

        click("Limitado")
        click("Alto contraste")
        click("Claro")
        click("Vibración")

        assertEquals(
            AppSettings(
                undoMode = UndoMode.Limited,
                tileTheme = TileTheme.HighContrast,
                themeMode = ThemeMode.Light,
                haptics = false
            ),
            settings
        )
    }

    @Test
    fun languageTagsAreRead() {
        assertEquals(AppLanguage.System, AppLanguage.of(""))
        assertEquals(AppLanguage.Spanish, AppLanguage.of("es-ES,en"))
        assertEquals(AppLanguage.English, AppLanguage.of("en"))
        assertEquals(AppLanguage.System, AppLanguage.of("fr-FR"))
    }
}
