// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.game

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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

/** The board and its controls. No timer, score or counter is shown while playing (R-AA-3). */
@Composable
fun GameScreen(state: GameUiState, actions: GameActions, modifier: Modifier = Modifier) {
    BackHandler(onBack = actions.exit)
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
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = actions.exit) { Text(stringResource(R.string.game_exit)) }
            TextButton(onClick = { confirmRestart = true }) { Text(stringResource(R.string.game_restart)) }
        }
        val game = state.game
        BoardView(
            BoardContent(game.deal.board, game.present, BoardMarks(game.selected, game.hint, state.shake)),
            onTap = actions.tap,
            modifier = Modifier.fillMaxWidth().weight(1f).background(FELT)
        )
        Controls(state, actions)
    }
    GameDialogs(state, actions, confirmRestart) { confirmRestart = false }
}

@Composable
private fun Controls(state: GameUiState.Playing, actions: GameActions) {
    Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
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
