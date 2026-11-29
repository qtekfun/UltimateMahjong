// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.game

import android.graphics.Insets
import android.view.WindowInsets
import android.view.WindowInsetsController
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import com.qtekfun.ultimatemahjong.data.NewGame
import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.ui.board.BOARD_TAG
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val PORTRAIT = "w400dp-h800dp-port-xhdpi"
private const val LANDSCAPE = "w800dp-h400dp-land-xhdpi"
private const val CUTOUT_PX = 100

private val MENU = listOf("Exit", "Export", "Restart")
private val MOVES = listOf("Undo", "Hint", "Redo")

// covers R-GAME-6 R-UI-5
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class GameScreenLayoutTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var onGameScreen by mutableStateOf(true)

    private fun show() {
        val board = rowOf(Face.B1, Face.D1, Face.D1, Face.B1)
        val model = GameViewModel({ _: NewGame -> board })
        model.play(board)
        val actions = GameActions(model::tap, model::hint, {}, {}, {}, {})
        val state = model.state.value
        compose.setContent {
            if (onGameScreen) GameScreen(state, actions)
        }
        compose.waitForIdle()
    }

    private val screen: Rect get() = compose.onRoot().fetchSemanticsNode().boundsInRoot

    private val board: Rect get() = compose.onNodeWithTag(BOARD_TAG).fetchSemanticsNode().boundsInRoot

    private fun button(text: String) = compose.onNodeWithText(text).fetchSemanticsNode()

    private fun assertTouchTargets() {
        val minimum = with(compose.density) { 48 * density }
        for (text in MENU + MOVES) {
            val target = button(text).touchBoundsInRoot
            assertTrue("$text is ${target.size}", target.width >= minimum && target.height >= minimum)
        }
    }

    @Test
    @Config(qualifiers = PORTRAIT)
    fun inPortraitTheBoardTakesTheWholeWidthBetweenTwoRows() {
        show()

        assertEquals(screen.left, board.left)
        assertEquals(screen.right, board.right)
        MENU.forEach { assertTrue(it, button(it).boundsInRoot.bottom <= board.top) }
        MOVES.forEach { assertTrue(it, button(it).boundsInRoot.top >= board.bottom) }
        assertTouchTargets()
    }

    @Test
    @Config(qualifiers = LANDSCAPE)
    fun inLandscapeTheBoardTakesTheWholeHeightBetweenTwoColumns() {
        show()

        assertEquals(screen.top, board.top)
        assertEquals(screen.bottom, board.bottom)
        MENU.forEach { assertTrue(it, button(it).boundsInRoot.right <= board.left) }
        MOVES.forEach { assertTrue(it, button(it).boundsInRoot.left >= board.right) }
        assertTrue(board.width > screen.width * 0.6f)
        assertTouchTargets()
    }

    @Test
    @Config(qualifiers = LANDSCAPE)
    fun theBoardAndTheControlsStayClearOfADisplayCutout() {
        show()
        val before = board

        compose.runOnUiThread {
            val insets = WindowInsets.Builder()
                .setInsets(WindowInsets.Type.displayCutout(), Insets.of(CUTOUT_PX, 0, 0, 0))
                .build()
            compose.activity.window.decorView.dispatchApplyWindowInsets(insets)
        }
        compose.waitForIdle()

        MENU.forEach { assertTrue(it, button(it).boundsInRoot.left >= CUTOUT_PX) }
        assertEquals(before.left + CUTOUT_PX, board.left)
    }

    @Test
    @Config(qualifiers = PORTRAIT)
    fun theSystemBarsAreHiddenOnlyWhileTheGameScreenIsShown() {
        show()
        val window = compose.activity.window
        fun visible(type: Int) = window.decorView.rootWindowInsets.isVisible(type)

        assertFalse(visible(WindowInsets.Type.statusBars()))
        assertFalse(visible(WindowInsets.Type.navigationBars()))
        assertEquals(
            WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE,
            window.insetsController?.systemBarsBehavior
        )

        onGameScreen = false
        compose.waitForIdle()

        assertTrue(visible(WindowInsets.Type.statusBars()))
        assertTrue(visible(WindowInsets.Type.navigationBars()))
    }
}
