// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.game

import android.media.AudioAttributes
import android.media.SoundPool
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import com.qtekfun.ultimatemahjong.R

private const val VOLUME = 0.6f

/** What a tap did that can be heard and felt. A blocked tile only shakes (R-GAME-1), so it has no cue. */
enum class TileCue { Select, Match }

/** The cue of a tap that took the game from [before] to [after], or null if nothing happened to the tiles. */
fun tileCue(before: GameUiState, after: GameUiState): TileCue? {
    val old = (before as? GameUiState.Playing)?.game
    val new = (after as? GameUiState.Playing)?.game
    return when {
        old == null || new == null -> null
        new.history.size > old.history.size -> TileCue.Match
        new.selected != null && new.selected != old.selected -> TileCue.Select
        else -> null
    }
}

/** The same actions, with [feedback] after each tap that does something. Only taps do: nothing sounds by itself. */
fun GameActions.withFeedback(state: () -> GameUiState, feedback: (TileCue) -> Unit): GameActions = copy(
    tap = { index ->
        val before = state()
        tap(index)
        tileCue(before, state())?.let(feedback)
    }
)

/** The click of the tiles and a light touch of the vibrator, each only if its setting is on (R-AA-4). */
internal class TileFeedback(private val view: View, private val sounds: SoundPool?, private val haptics: Boolean) {
    private val click = sounds?.load(view.context, R.raw.tile_click, 1)

    fun play(cue: TileCue) {
        if (click != null) sounds?.play(click, VOLUME, VOLUME, 0, 0, 1f)
        if (haptics) {
            // Both follow the system setting for touch feedback and need no permission.
            view.performHapticFeedback(
                when (cue) {
                    TileCue.Select -> HapticFeedbackConstants.CLOCK_TICK
                    TileCue.Match -> HapticFeedbackConstants.CONTEXT_CLICK
                }
            )
        }
    }

    fun release() {
        sounds?.release()
    }
}

private fun tileSounds(): SoundPool = SoundPool.Builder()
    .setAudioAttributes(
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
    )
    .build()

/** With [sound] off, no audio resource is opened at all. */
@Composable
fun rememberTileFeedback(sound: Boolean, haptics: Boolean): (TileCue) -> Unit {
    val view = LocalView.current
    val feedback = remember(view, sound, haptics) {
        TileFeedback(view, if (sound) tileSounds() else null, haptics)
    }
    DisposableEffect(feedback) { onDispose { feedback.release() } }
    return remember(feedback) { feedback::play }
}
