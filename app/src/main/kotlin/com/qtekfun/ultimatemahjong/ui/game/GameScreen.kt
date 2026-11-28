// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.game

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.qtekfun.ultimatemahjong.R
import com.qtekfun.ultimatemahjong.engine.rules.GameStatus
import com.qtekfun.ultimatemahjong.ui.board.BoardContent
import com.qtekfun.ultimatemahjong.ui.board.BoardMarks
import com.qtekfun.ultimatemahjong.ui.board.BoardView

/** The felt behind the tiles. */
@Suppress("MagicNumber")
private val FELT = Color(0xFF1F5C46)

/** What the player can do on the game screen. */
data class GameActions(
    val tap: (Int) -> Unit,
    val hint: () -> Unit,
    val undo: () -> Unit,
    val redo: () -> Unit,
    val restart: () -> Unit,
    val exit: () -> Unit
)

/**
 * The board and its controls, with the system bars hidden. No timer, score or counter is shown while playing (R-AA-3).
 */
@Composable
fun GameScreen(state: GameUiState, actions: GameActions, modifier: Modifier = Modifier) {
    BackHandler(onBack = actions.exit)
    ImmersiveMode()
    Surface(modifier.fillMaxSize()) {
        when (state) {
            is GameUiState.Playing -> Playing(state, actions)

            else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Text(stringResource(R.string.game_preparing), Modifier.padding(16.dp))
                }
            }
        }
    }
}

@Composable
private fun Playing(state: GameUiState.Playing, actions: GameActions) {
    var confirmRestart by rememberSaveable { mutableStateOf(false) }
    // With the system bars hidden, what is left to keep clear of is the display cutout.
    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
        val landscape = maxWidth > maxHeight
        GameLayout(
            landscape = landscape,
            before = { MenuBar(landscape, actions.exit) { confirmRestart = true } },
            after = { MoveBar(landscape, state, actions) }
        ) {
            val game = state.game
            BoardView(
                BoardContent(game.deal.board, game.present, BoardMarks(game.selected, game.hint, state.shake)),
                onTap = actions.tap,
                modifier = Modifier.fillMaxSize().background(FELT)
            )
        }
    }
    GameDialogs(state, actions, confirmRestart) { confirmRestart = false }
}

/** Exit and restart: a row above the board, or a column at its start with the two far apart. */
@Composable
private fun MenuBar(landscape: Boolean, exit: () -> Unit, restart: () -> Unit) {
    val buttons = @Composable {
        TextButton(onClick = exit) { Text(stringResource(R.string.game_exit)) }
        TextButton(onClick = restart) { Text(stringResource(R.string.game_restart)) }
    }
    if (landscape) {
        Column(
            Modifier.padding(4.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) { buttons() }
    } else {
        Row(Modifier.padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) { buttons() }
    }
}

/** Undo, hint and redo: a row below the board, or a column at its end. */
@Composable
private fun MoveBar(landscape: Boolean, state: GameUiState.Playing, actions: GameActions) {
    val buttons = @Composable {
        if (state.undoAllowed) {
            FilledTonalButton(onClick = actions.undo, enabled = state.canUndo) {
                Text(stringResource(R.string.game_undo))
            }
        }
        FilledTonalButton(onClick = actions.hint, enabled = state.game.status == GameStatus.Playing) {
            Text(stringResource(R.string.game_hint))
        }
        if (state.undoAllowed) {
            FilledTonalButton(onClick = actions.redo, enabled = state.canRedo) {
                Text(stringResource(R.string.game_redo))
            }
        }
    }
    if (landscape) {
        Column(
            Modifier.padding(4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) { buttons() }
    } else {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            buttons()
        }
    }
}

@Composable
private fun GameDialogs(
    state: GameUiState.Playing,
    actions: GameActions,
    confirmRestart: Boolean,
    dismissRestart: () -> Unit
) {
    when {
        state.game.status == GameStatus.Stuck -> StuckDialog(state.canUndo, actions)

        state.game.status == GameStatus.Won -> SolvedDialog(actions.exit)

        confirmRestart -> AlertDialog(
            onDismissRequest = dismissRestart,
            text = { Text(stringResource(R.string.game_restart_question)) },
            confirmButton = {
                TextButton(onClick = {
                    dismissRestart()
                    actions.restart()
                }) { Text(stringResource(R.string.game_restart_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = dismissRestart) { Text(stringResource(R.string.game_cancel)) }
            }
        )
    }
}

/** The only message the game shows by itself, and only with no matchable pair left (R-GAME-4). */
@Composable
private fun StuckDialog(canUndo: Boolean, actions: GameActions) {
    AlertDialog(
        // Dismissing would leave a board with nothing to do, so a choice is needed.
        onDismissRequest = {},
        title = { Text(stringResource(R.string.stuck_title)) },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End) {
                if (canUndo) TextButton(onClick = actions.undo) { Text(stringResource(R.string.stuck_undo)) }
                TextButton(onClick = actions.restart) { Text(stringResource(R.string.stuck_restart)) }
                TextButton(onClick = actions.exit) { Text(stringResource(R.string.stuck_exit)) }
            }
        }
    )
}

/** A plain notice until the end screen of Phase 6. Nothing advances by itself. */
@Composable
private fun SolvedDialog(exit: () -> Unit) {
    AlertDialog(
        onDismissRequest = {},
        title = { Text(stringResource(R.string.solved_title)) },
        confirmButton = { TextButton(onClick = exit) { Text(stringResource(R.string.game_exit)) } }
    )
}
