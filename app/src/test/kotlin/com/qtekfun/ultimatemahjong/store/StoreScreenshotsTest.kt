// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.store

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.qtekfun.ultimatemahjong.data.AppSettings
import com.qtekfun.ultimatemahjong.data.ClassicLayouts
import com.qtekfun.ultimatemahjong.data.GeneratedLevels
import com.qtekfun.ultimatemahjong.data.NewGame
import com.qtekfun.ultimatemahjong.data.origin
import com.qtekfun.ultimatemahjong.savePicture
import com.qtekfun.ultimatemahjong.ui.board.BoardStyle
import com.qtekfun.ultimatemahjong.ui.board.TileTheme
import com.qtekfun.ultimatemahjong.ui.free.FreeSetup
import com.qtekfun.ultimatemahjong.ui.free.FreeSetupActions
import com.qtekfun.ultimatemahjong.ui.free.FreeSetupScreen
import com.qtekfun.ultimatemahjong.ui.free.LayoutPickerScreen
import com.qtekfun.ultimatemahjong.ui.game.GameActions
import com.qtekfun.ultimatemahjong.ui.game.GameScreen
import com.qtekfun.ultimatemahjong.ui.game.GameViewModel
import com.qtekfun.ultimatemahjong.ui.home.HomeEntries
import com.qtekfun.ultimatemahjong.ui.home.HomeScreen
import com.qtekfun.ultimatemahjong.ui.home.PathEntry
import com.qtekfun.ultimatemahjong.ui.settings.AppLanguage
import com.qtekfun.ultimatemahjong.ui.settings.LanguageChoice
import com.qtekfun.ultimatemahjong.ui.settings.SettingsScreen
import com.qtekfun.ultimatemahjong.ui.theme.UltimateMahjongTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 1080 × 2160 pixels, the tallest shape the stores take. */
private const val STORE_PHONE = "w360dp-h720dp-port-xxhdpi"

/**
 * Draws the screens shown in the store listing: the real screens of the app, with real levels and default settings
 * unless the picture is about a setting. No system bars and nothing of any player. `scripts/store-images.sh` copies
 * the pictures into the store metadata.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
abstract class StoreScreenshots(private val locale: String) {
    @get:Rule
    val compose = createComposeRule()

    private val layouts by lazy { ClassicLayouts(RuntimeEnvironment.getApplication().assets) }

    private fun picture(name: String, screen: @Composable () -> Unit) {
        compose.setContent { UltimateMahjongTheme { screen() } }
        compose.waitForIdle()
        compose.savePicture("store/$locale/$name")
    }

    /** A new level with one of its free pairs' tiles picked, as after a first tap. */
    private fun board(name: String, choice: NewGame, style: BoardStyle = BoardStyle()) {
        val levels = GeneratedLevels(layouts)
        val model = GameViewModel(levels)
        model.play(levels.board(choice), choice.origin())
        model.tap(
            (model.state.value as com.qtekfun.ultimatemahjong.ui.game.GameUiState.Playing)
                .game.matchablePairs().first().first
        )
        val actions = GameActions(model::tap, model::hint, {}, {}, {}, {})
        picture(name) {
            val state by model.state.collectAsState()
            GameScreen(state, actions, style = style)
        }
    }

    @Test
    fun game() = board("1_game", NewGame(difficulty = 12, seed = 2026L, layoutId = "turtle"))

    @Test
    fun home() = picture("2_home") {
        HomeScreen(
            onFreeMode = {},
            entries = HomeEntries(onImport = {}, onStatistics = {}),
            path = PathEntry(level = 12, onContinue = {}, onList = {})
        )
    }

    @Test
    fun freeMode() = picture("3_free_mode") {
        val setup = FreeSetup()
        FreeSetupScreen(setup, null, FreeSetupActions({}, {}, {}, {}), suggested = setup.difficulty)
    }

    @Test
    fun classicLayouts() {
        val all = layouts.all
        picture("4_layouts") { LayoutPickerScreen(all, "4_winds", {}, {}) }
    }

    @Test
    fun highContrast() = board(
        "5_high_contrast",
        NewGame(difficulty = 5, seed = 7L),
        BoardStyle(TileTheme.HighContrast, indexLabels = true)
    )

    @Test
    fun settings() = picture("6_settings") {
        SettingsScreen(AppSettings(), {}, LanguageChoice(AppLanguage.System) {}, onBack = {}, onAbout = {})
    }
}

@Config(qualifiers = "en-rUS-$STORE_PHONE")
class StoreScreenshotsEnglishTest : StoreScreenshots("en-US")

@Config(qualifiers = "es-rES-$STORE_PHONE")
class StoreScreenshotsSpanishTest : StoreScreenshots("es-ES")
