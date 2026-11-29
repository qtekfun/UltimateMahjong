// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation.NavHostController
import com.qtekfun.ultimatemahjong.data.AppSettings
import com.qtekfun.ultimatemahjong.data.IMPORTED_MODE
import com.qtekfun.ultimatemahjong.data.NewGame
import com.qtekfun.ultimatemahjong.engine.rules.GameAction
import com.qtekfun.ultimatemahjong.engine.rules.GameStatus
import com.qtekfun.ultimatemahjong.ui.end.EndScreen
import com.qtekfun.ultimatemahjong.ui.end.LocalEndStyle
import com.qtekfun.ultimatemahjong.ui.end.SolvedSummary
import com.qtekfun.ultimatemahjong.ui.free.FreeSetup
import com.qtekfun.ultimatemahjong.ui.game.GameActions
import com.qtekfun.ultimatemahjong.ui.game.GameScreen
import com.qtekfun.ultimatemahjong.ui.game.GameUiState
import com.qtekfun.ultimatemahjong.ui.game.GameViewModel
import com.qtekfun.ultimatemahjong.ui.game.rememberTileFeedback
import com.qtekfun.ultimatemahjong.ui.game.withFeedback
import com.qtekfun.ultimatemahjong.ui.io.ExportViewModel

private const val END_FADE_MILLIS = 300

/** What the game screen works with: the game itself and the export it can start. */
internal data class GameModels(val game: GameViewModel, val export: ExportViewModel)

/** The game and, once it is solved, its end screen (design §9.2). */
@Composable
internal fun GameDestination(
    nav: NavHostController,
    models: GameModels,
    state: GameUiState,
    setup: MutableState<FreeSetup>,
    settings: AppSettings
) {
    val (game, export) = models
    // Resumed only while this screen is the one in front, so time does not count under another screen (design §9.4).
    LifecycleResumeEffect(game) {
        game.setScreenResumed(true)
        onPauseOrDispose { game.setScreenResumed(false) }
    }
    val actions = remember(game, export) {
        GameActions(
            tap = game::tap,
            hint = game::hint,
            undo = { game.act(GameAction.Undo) },
            redo = { game.act(GameAction.Redo) },
            restart = { game.act(GameAction.Restart) },
            exit = game::exit,
            export = { (game.state.value as? GameUiState.Playing)?.let { export.level(it.game.deal.board, it.origin) } }
        )
    }
    // A game that was just left stays as it was while the screen fades out.
    val shown = rememberLast(state.takeUnless { it is GameUiState.Idle }) ?: GameUiState.Preparing
    // Held here, so that one sound pool lasts for the whole game.
    val feedback = rememberTileFeedback(settings.tileSound, settings.haptics)
    val playing = actions.withFeedback({ game.state.value }, feedback)
    AnimatedContent(
        targetState = shown,
        transitionSpec = { fadeIn(tween(END_FADE_MILLIS)) togetherWith fadeOut(tween(END_FADE_MILLIS)) },
        contentKey = { it.solved() != null },
        label = "end"
    ) { current ->
        val solved = current.solved()
        if (solved == null) {
            GameScreen(current, playing, style = settings.boardStyle)
        } else {
            CompositionLocalProvider(LocalEndStyle provides settings.boardStyle) {
                End(nav, game, solved, setup) { export.level(solved.game.deal.board, solved.origin) }
            }
        }
    }
}

private fun GameUiState.solved() = (this as? GameUiState.Playing)?.takeIf { it.game.status == GameStatus.Won }

@Composable
private fun End(
    nav: NavHostController,
    game: GameViewModel,
    solved: GameUiState.Playing,
    setup: MutableState<FreeSetup>,
    onExport: () -> Unit
) {
    val origin = solved.origin
    val pathLevel = origin?.pathLevel
    EndScreen(
        summary = SolvedSummary(
            pathLevel = pathLevel,
            difficulty = origin?.difficulty,
            activeMs = solved.activeMs ?: 0,
            hints = solved.game.hintsUsed,
            undos = solved.game.undosUsed
        ),
        onContinue = {
            when {
                // The next level of the path (R-MODE-2).
                pathLevel != null -> game.newGame(NewGame.path(pathLevel + 1))

                // Back to the free mode setup with the same choices (R-END-3).
                origin?.mode == "free" -> {
                    setup.value = FreeSetup.of(origin, solved.typedSeed)
                    nav.navigate(Routes.FREE) { popUpTo(Routes.HOME) }
                    game.exit()
                }

                // Back to the list the level came from.
                origin?.mode == IMPORTED_MODE -> {
                    nav.navigate(Routes.FILES) { popUpTo(Routes.HOME) }
                    game.exit()
                }

                else -> game.exit()
            }
        },
        onExit = game::exit,
        onExport = onExport
    )
}

/** The latest value that was not null. */
@Composable
internal fun <T : Any> rememberLast(value: T?): T? {
    val last = remember { mutableStateOf(value) }
    if (value != null) last.value = value
    return last.value
}
