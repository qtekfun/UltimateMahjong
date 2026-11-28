// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.game

import android.view.WindowInsets
import android.view.WindowInsetsController
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect

/**
 * Hides the system bars for as long as the caller is on screen, to give the board their room. A swipe from an edge
 * shows them for a moment.
 */
@Composable
internal fun ImmersiveMode() {
    val window = LocalActivity.current?.window ?: return
    DisposableEffect(window) {
        val controller = window.insetsController
        val previous = controller?.systemBarsBehavior
        controller?.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsets.Type.systemBars())
        onDispose {
            controller?.show(WindowInsets.Type.systemBars())
            if (previous != null) controller.systemBarsBehavior = previous
        }
    }
}
