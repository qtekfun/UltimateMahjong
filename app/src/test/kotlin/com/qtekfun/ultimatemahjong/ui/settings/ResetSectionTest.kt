// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.qtekfun.ultimatemahjong.PHONE
import com.qtekfun.ultimatemahjong.data.AppSettings
import com.qtekfun.ultimatemahjong.savePicture
import com.qtekfun.ultimatemahjong.ui.theme.UltimateMahjongTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// covers R-STAT-5 R-UI-4
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = PHONE)
class ResetSectionTest {
    @get:Rule
    val compose = createComposeRule()

    private val erased = mutableListOf<String>()
    private val both = Resets({ erased += "statistics" }, { erased += "path" })

    private fun show(resets: Resets) = compose.setContent {
        UltimateMahjongTheme {
            SettingsScreen(
                settings = AppSettings(),
                onChange = {},
                language = LanguageChoice(AppLanguage.System) {},
                onBack = {},
                onAbout = {},
                resets = resets
            )
        }
    }

    private fun click(text: String) = compose.onNodeWithText(text).performClick()

    private fun scrollAndClick(text: String) = compose.onNodeWithText(text).performScrollTo().performClick()

    @Test
    fun eachResetAsksFirstAndTheyAreSeparate() {
        show(both)

        scrollAndClick("Reset statistics")
        compose.onNodeWithText("Your place on the path is kept", substring = true).assertIsDisplayed()
        click("Cancel")
        assertEquals(emptyList<String>(), erased)

        scrollAndClick("Reset statistics")
        click("Reset")
        assertEquals(listOf("statistics"), erased)

        scrollAndClick("Reset path progress")
        compose.onNodeWithText("The history of games is kept", substring = true).assertIsDisplayed()
        click("Reset")
        compose.onNodeWithText("Reset path progress?").assertDoesNotExist()
        compose.savePicture("settings-reset")

        assertEquals(listOf("statistics", "path"), erased)
    }

    @Test
    fun aResetWithNothingToEraseIsDisabled() {
        show(Resets(path = {}))

        compose.onNodeWithText("Reset statistics").assertIsNotEnabled()
        compose.onNodeWithText("Reset path progress").assertIsEnabled()
    }

    @Test
    @Config(qualifiers = "es-$PHONE")
    fun spanish() {
        show(both)

        scrollAndClick("Reiniciar el camino")

        compose.onNodeWithText("¿Reiniciar el camino?").assertIsDisplayed()
        click("Cancelar")
        compose.onNodeWithText("Borrar las estadísticas").performScrollTo()
        compose.savePicture("settings-reset-es")
    }
}
