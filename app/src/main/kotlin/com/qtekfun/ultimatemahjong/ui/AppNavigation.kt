// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.qtekfun.ultimatemahjong.data.AppSettings
import com.qtekfun.ultimatemahjong.data.NewGame
import com.qtekfun.ultimatemahjong.di.AppContainer
import com.qtekfun.ultimatemahjong.ui.free.FreeSetup
import com.qtekfun.ultimatemahjong.ui.free.freeMode
import com.qtekfun.ultimatemahjong.ui.game.GameUiState
import com.qtekfun.ultimatemahjong.ui.game.GameViewModel
import com.qtekfun.ultimatemahjong.ui.home.HomeEntries
import com.qtekfun.ultimatemahjong.ui.home.HomeScreen
import com.qtekfun.ultimatemahjong.ui.home.PathEntry
import com.qtekfun.ultimatemahjong.ui.io.ExportDialogs
import com.qtekfun.ultimatemahjong.ui.io.exportViewModel
import com.qtekfun.ultimatemahjong.ui.io.files
import com.qtekfun.ultimatemahjong.ui.path.PathListScreen
import com.qtekfun.ultimatemahjong.ui.settings.SettingsFlow
import com.qtekfun.ultimatemahjong.ui.settings.appResets
import com.qtekfun.ultimatemahjong.ui.stats.statistics

private const val FADE_MILLIS = 220

/**
 * The screens and the ways between them. Whether the game screen is shown follows the game itself: it opens when a game
 * does, also one restored when the app starts, and closes when the game is left.
 */
@Composable
fun AppNavigation(
    game: GameViewModel,
    container: AppContainer,
    settings: AppSettings,
    nav: NavHostController = rememberNavController()
) {
    // The destinations are built once, so they read the settings through a state.
    val current = rememberUpdatedState(settings)
    val state = game.state.collectAsStateWithLifecycle()
    val currentLevel = container.path.currentLevel.collectAsStateWithLifecycle(null)
    val export = exportViewModel(container)
    val setup = rememberSaveable(stateSaver = FreeSetup.Saver) { mutableStateOf(FreeSetup()) }
    NavHost(
        nav,
        startDestination = Routes.HOME,
        // A short, plain fade: nothing slides or bounces.
        enterTransition = { fadeIn(tween(FADE_MILLIS)) },
        exitTransition = { fadeOut(tween(FADE_MILLIS)) }
    ) {
        home(nav, game, state, currentLevel)
        pathList(nav, game, container)
        statistics(nav, GameModels(game, export), container)
        freeMode(nav, setup, container) { choices ->
            choices.toGame(container::newSeed, current.value.largeBoards)?.let(game::newGame)
        }
        composable(Routes.SETTINGS) {
            SettingsFlow(current.value, container.settings, appResets(game, container)) {
                nav.popBackStack(Routes.HOME, inclusive = false)
            }
        }
        files(nav, game, container, export)
        composable(Routes.GAME) {
            GameDestination(nav, GameModels(game, export), state.value, setup, current.value)
        }
    }
    ExportDialogs(export)
    val open = state.value !is GameUiState.Idle
    LaunchedEffect(open) {
        val onGame = nav.currentDestination?.route == Routes.GAME
        if (open && !onGame) {
            nav.navigate(Routes.GAME) { popUpTo(Routes.HOME) }
        } else if (!open && onGame) {
            nav.popBackStack(Routes.HOME, inclusive = false)
        }
    }
}

private fun NavGraphBuilder.home(
    nav: NavHostController,
    game: GameViewModel,
    state: State<GameUiState>,
    currentLevel: State<Int?>
) = composable(Routes.HOME) {
    // While this screen fades out, the game is already being prepared.
    val idle = rememberLast(state.value as? GameUiState.Idle)
    if (idle == null) {
        Surface(Modifier.fillMaxSize()) {}
        return@composable
    }
    val level = currentLevel.value
    // The path button already goes back to the saved game if that is the level it is at.
    val otherGame = idle.canContinue && (level == null || idle.pathLevel != level)
    HomeScreen(
        onFreeMode = { nav.navigate(Routes.FREE) { launchSingleTop = true } },
        onContinue = game::resume.takeIf { otherGame },
        entries = HomeEntries(
            onImport = { nav.navigate(Routes.FILES) { launchSingleTop = true } },
            onSettings = { nav.navigate(Routes.SETTINGS) { launchSingleTop = true } },
            onStatistics = { nav.navigate(Routes.STATS) { launchSingleTop = true } }
        ),
        path = level?.let {
            PathEntry(
                level = it,
                onContinue = { game.newGame(NewGame.path(it)) },
                onList = if (it > 1) {
                    { nav.navigate(Routes.PATH) { launchSingleTop = true } }
                } else {
                    null
                }
            )
        }
    )
}

private fun NavGraphBuilder.pathList(nav: NavHostController, game: GameViewModel, container: AppContainer) =
    composable(Routes.PATH) {
        val solved by container.path.solved.collectAsStateWithLifecycle(null)
        PathListScreen(
            solved = solved,
            onPlay = { game.newGame(NewGame.path(it)) },
            onBack = { nav.popBackStack(Routes.HOME, inclusive = false) }
        )
    }
