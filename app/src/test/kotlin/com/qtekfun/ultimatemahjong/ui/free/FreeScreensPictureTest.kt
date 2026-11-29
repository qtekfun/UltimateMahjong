// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.free

import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.qtekfun.ultimatemahjong.PHONE
import com.qtekfun.ultimatemahjong.PHONE_DARK
import com.qtekfun.ultimatemahjong.PHONE_LAND
import com.qtekfun.ultimatemahjong.data.ClassicLayouts
import com.qtekfun.ultimatemahjong.savePicture
import com.qtekfun.ultimatemahjong.ui.theme.UltimateMahjongTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val SUGGESTED = 5

/** Saves pictures of the free mode screens, to be looked at. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = PHONE)
class FreeScreensPictureTest {
    @get:Rule
    val compose = createComposeRule()

    private val layouts = ClassicLayouts(RuntimeEnvironment.getApplication().assets)
    private val actions = FreeSetupActions({}, {}, {}, {})

    private fun setup(name: String, setup: FreeSetup = FreeSetup(layoutId = "turtle")) {
        val layout = setup.layoutId?.let(layouts::read)
        compose.setContent {
            UltimateMahjongTheme { FreeSetupScreen(setup, layout, actions, suggested = SUGGESTED) }
        }
        compose.savePicture("free-$name")
    }

    private fun picker(name: String) {
        val all = layouts.all
        compose.setContent { UltimateMahjongTheme { LayoutPickerScreen(all, "4_winds", {}, {}) } }
        compose.savePicture("layouts-$name")
    }

    @Test
    fun setupPortrait() = setup("portrait-light")

    @Test
    fun setupWithErrors() = setup("portrait-errors", FreeSetup("", randomSeed = false, seedText = "abc"))

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun setupDark() = setup("portrait-dark", FreeSetup())

    @Test
    @Config(qualifiers = PHONE_LAND)
    fun setupLandscape() = setup("landscape-light")

    @Test
    @Config(qualifiers = "es-$PHONE")
    fun setupSpanish() = setup("portrait-es", FreeSetup(layoutId = "turtle", randomSeed = false))

    @Test
    fun pickerPortrait() = picker("portrait-light")

    @Test
    @Config(qualifiers = PHONE_LAND)
    fun pickerLandscape() = picker("landscape-light")

    @Test
    @Config(qualifiers = "es-$PHONE_DARK")
    fun pickerSpanishDark() = picker("portrait-es-dark")

    @Test
    fun theListIsAwaited() {
        compose.mainClock.autoAdvance = false
        compose.setContent { UltimateMahjongTheme { LayoutPickerScreen(null, null, {}, {}) } }
    }
}
