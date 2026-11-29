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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.qtekfun.ultimatemahjong.data.NewGame
import com.qtekfun.ultimatemahjong.di.AppContainer
import com.qtekfun.ultimatemahjong.engine.rules.GameAction
import com.qtekfun.ultimatemahjong.ui.free.FreeSetup
import com.qtekfun.ultimatemahjong.ui.free.freeMode
import com.qtekfun.ultimatemahjong.ui.game.GameActions
import com.qtekfun.ultimatemahjong.ui.game.GameScreen
import com.qtekfun.ultimatemahjong.ui.game.GameUiState
import com.qtekfun.ultimatemahjong.ui.game.GameViewModel
import com.qtekfun.ultimatemahjong.ui.home.HomeScreen
import com.qtekfun.ultimatemahjong.ui.home.PathEntry
import com.qtekfun.ultimatemahjong.ui.path.PathListScreen

private const val FADE_MILLIS = 220

/**
 * The screens and the ways between them. Whether the game screen is shown follows the game itself: it opens when a game
 * does, also one restored when the app starts, and closes when the game is left.
 */
@Composable
fun AppNavigation(game: GameViewModel, container: AppContainer, nav: NavHostController = rememberNavController()) {
    val state = game.state.collectAsStateWithLifecycle()
    val currentLevel = container.path.currentLevel.collectAsStateWithLifecycle(null)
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
        freeMode(nav, setup, container.classicLayouts) { choices ->
            choices.toGame(container::newSeed)?.let(game::newGame)
        }
        composable(Routes.GAME) { Game(game, state.value) }
    }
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

@Composable
private fun Game(game: GameViewModel, state: GameUiState) {
    // Resumed only while this screen is the one in front, so time does not count under another screen (design §9.4).
    LifecycleResumeEffect(game) {
        game.setScreenResumed(true)
        onPauseOrDispose { game.setScreenResumed(false) }
    }
    val actions = remember(game) {
        GameActions(
            tap = game::tap,
            hint = game::hint,
            undo = { game.act(GameAction.Undo) },
            redo = { game.act(GameAction.Redo) },
            restart = { game.act(GameAction.Restart) },
            exit = game::exit
        )
    }
    // A game that was just left stays as it was while the screen fades out.
    val shown = rememberLast(state.takeUnless { it is GameUiState.Idle })
    GameScreen(shown ?: GameUiState.Preparing, actions)
}

/** The latest value that was not null. */
@Composable
private fun <T : Any> rememberLast(value: T?): T? {
    val last = remember { mutableStateOf(value) }
    if (value != null) last.value = value
    return last.value
}
