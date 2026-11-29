// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.qtekfun.ultimatemahjong.UltimateMahjongApp
import com.qtekfun.ultimatemahjong.data.AppSettings
import com.qtekfun.ultimatemahjong.data.NewGame
import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.ui.game.GameClock
import com.qtekfun.ultimatemahjong.ui.game.GameViewModel
import com.qtekfun.ultimatemahjong.ui.game.MemoryStore
import com.qtekfun.ultimatemahjong.ui.game.rowOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// covers R-AA-3
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w400dp-h800dp-xhdpi")
class CoveredGameTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var now = 0L
    private val store = MemoryStore()
    private val board = rowOf(Face.B1, Face.D1, Face.D1, Face.B1)

    @Test
    fun timeDoesNotCountWhileAnotherScreenCoversTheGame() {
        val container = (RuntimeEnvironment.getApplication() as UltimateMahjongApp).container
        val model = GameViewModel(
            levels = { _: NewGame -> board },
            autosave = store.autosave(),
            clock = GameClock({ now }, { now })
        )
        lateinit var nav: NavHostController
        compose.setContent {
            nav = rememberNavController()
            AppNavigation(model, container, AppSettings(), nav)
        }
        compose.waitForIdle()
        compose.runOnUiThread { model.play(board) }
        compose.waitForIdle()
        assertEquals(Routes.GAME, nav.currentDestination?.route)
        now += 100

        compose.runOnUiThread { nav.navigate(Routes.PATH) }
        compose.waitForIdle()
        assertEquals(100L, store.saved?.activeMs)
        now += 10_000
        compose.runOnUiThread { nav.popBackStack() }
        compose.waitForIdle()
        now += 20
        compose.runOnUiThread { model.tap(0) }

        assertEquals(120L, store.saved?.activeMs)
    }
}
