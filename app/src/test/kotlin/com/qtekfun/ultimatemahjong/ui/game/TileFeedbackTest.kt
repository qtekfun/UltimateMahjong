// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.game

import android.media.SoundPool
import android.view.HapticFeedbackConstants
import android.view.View
import com.qtekfun.ultimatemahjong.R
import com.qtekfun.ultimatemahjong.data.NewGame
import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.engine.rules.GameAction
import com.qtekfun.ultimatemahjong.engine.rules.UndoPolicy
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

// covers R-AA-4 R-GAME-1 R-HELP-3
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TileFeedbackTest {
    private val board = rowOf(Face.D1, Face.B1, Face.B1, Face.D1)
    private val model = GameViewModel({ _: NewGame -> board }, background = Dispatchers.Unconfined)
    private val cues = mutableListOf<TileCue>()
    private val actions = GameActions(model::tap, model::hint, {}, {}, {}, model::exit)
        .withFeedback({ model.state.value }) { cues += it }

    private val playing get() = model.state.value as GameUiState.Playing

    @Test
    fun pickingAndRemovingHaveACueAndNothingElseDoes() {
        model.play(board)

        actions.tap(0)
        assertEquals(listOf(TileCue.Select), cues)

        // Blocked, then the same tile again to deselect it.
        actions.tap(1)
        actions.tap(0)
        assertEquals(listOf(TileCue.Select), cues)

        actions.tap(0)
        actions.tap(3)
        assertEquals(listOf(TileCue.Select, TileCue.Select, TileCue.Match), cues)
    }

    @Test
    fun noTapOutsideAGameHasACue() {
        actions.tap(0)

        assertTrue(cues.isEmpty())
    }

    @Test
    fun aChangeOfTheUndoSettingReachesTheOpenGame() {
        model.play(board)
        model.tap(0)
        model.tap(3)
        assertTrue(playing.canUndo)

        model.undoPolicy = UndoPolicy.Off
        assertFalse(playing.canUndo)
        assertFalse(playing.undoAllowed)

        model.undoPolicy = UndoPolicy.Limited(1)
        model.act(GameAction.Undo)
        model.tap(0)
        model.tap(3)
        // The one undo of this game is used.
        assertFalse(playing.canUndo)
    }

    private fun feedback(view: View, sound: Boolean, haptics: Boolean): Pair<TileFeedback, SoundPool?> {
        val sounds = if (sound) SoundPool.Builder().build() else null
        return TileFeedback(view, sounds, haptics) to sounds
    }

    @Test
    fun soundAndVibrationFollowTheirSettings() {
        val view = View(RuntimeEnvironment.getApplication())

        val (silent, _) = feedback(view, sound = false, haptics = false)
        silent.play(TileCue.Select)
        assertEquals(-1, shadowOf(view).lastHapticFeedbackPerformed())

        val (both, sounds) = feedback(view, sound = true, haptics = true)
        both.play(TileCue.Select)
        assertEquals(HapticFeedbackConstants.CLOCK_TICK, shadowOf(view).lastHapticFeedbackPerformed())
        both.play(TileCue.Match)
        assertEquals(HapticFeedbackConstants.CONTEXT_CLICK, shadowOf(view).lastHapticFeedbackPerformed())
        assertTrue(shadowOf(sounds!!).wasResourcePlayed(R.raw.tile_click))
        both.release()
        silent.release()
    }
}
