// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qtekfun.ultimatemahjong.di.AppContainer
import com.qtekfun.ultimatemahjong.ui.game.GameViewModel
import kotlinx.coroutines.launch

/** What can be erased and how (R-STAT-5). A null action means there is nothing of it to erase. */
data class Resets(val statistics: (() -> Unit)? = null, val path: (() -> Unit)? = null)

/** The resets of the app, as far as there is something to erase. */
@Composable
internal fun appResets(game: GameViewModel, container: AppContainer): Resets {
    val scope = rememberCoroutineScope()
    val history by container.history.collectAsStateWithLifecycle(emptyList())
    val pathLevel by container.path.currentLevel.collectAsStateWithLifecycle(1)
    val statistics: () -> Unit = { scope.launch { container.resetStatistics() } }
    val path: () -> Unit = {
        // A path game left half way would otherwise bring the path back when solved.
        game.giveUpPathGame()
        scope.launch { container.resetPath() }
    }
    return Resets(statistics.takeIf { history.isNotEmpty() }, path.takeIf { pathLevel > 1 })
}
