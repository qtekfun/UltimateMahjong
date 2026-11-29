// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.stats

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalConfiguration
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.qtekfun.ultimatemahjong.data.ClassicLayouts
import com.qtekfun.ultimatemahjong.data.GameMode
import com.qtekfun.ultimatemahjong.data.GameRecord
import com.qtekfun.ultimatemahjong.data.NewGame
import com.qtekfun.ultimatemahjong.data.Statistics
import com.qtekfun.ultimatemahjong.data.keptLevel
import com.qtekfun.ultimatemahjong.di.AppContainer
import com.qtekfun.ultimatemahjong.ui.GameModels
import com.qtekfun.ultimatemahjong.ui.Routes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val CLASSIC_PREFIX = "classic:"

/** The statistics screen in the app. A history entry can be played again or exported (R-STAT-3). */
internal fun NavGraphBuilder.statistics(nav: NavHostController, models: GameModels, container: AppContainer) =
    composable(Routes.STATS) {
        val (game, export) = models
        val history by container.history.collectAsStateWithLifecycle(null)
        val data by produceState<StatisticsData?>(null, history) {
            val records = history ?: return@produceState
            value = withContext(Dispatchers.Default) { StatisticsData(Statistics.of(records), records) }
        }
        val names by layoutNames(container.classicLayouts, data?.history.orEmpty())
        val scope = rememberCoroutineScope()
        StatisticsScreen(
            data = data,
            layoutNames = names,
            actions = StatisticsActions(
                back = { nav.popBackStack(Routes.HOME, inclusive = false) },
                replay = { record ->
                    val pathLevel = record.pathLevel.takeIf { record.mode == GameMode.Path }
                    if (pathLevel != null) {
                        game.newGame(NewGame.path(pathLevel))
                    } else {
                        scope.launch {
                            val kept = withContext(Dispatchers.Default) { record.keptLevel() }
                            kept?.let { (board, origin) -> game.play(board, origin) }
                        }
                    }
                },
                export = export::record
            )
        )
    }

/** The names of the classic layouts in [history], by layout id as records keep it. */
@Composable
private fun layoutNames(layouts: ClassicLayouts, history: List<GameRecord>) =
    LocalConfiguration.current.locales[0].language.let { language ->
        val ids = history.mapNotNull { it.layoutId?.takeIf { id -> id.startsWith(CLASSIC_PREFIX) } }.toSet()
        produceState(emptyMap<String, String>(), ids, language) {
            value = withContext(Dispatchers.IO) {
                ids.mapNotNull { id ->
                    // A layout that a later version no longer bundles simply has no name.
                    runCatching { id to layouts.read(id.removePrefix(CLASSIC_PREFIX)).name(language) }.getOrNull()
                }.toMap()
            }
        }
    }
