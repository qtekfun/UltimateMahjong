// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.game

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.dp
import com.qtekfun.ultimatemahjong.R
import com.qtekfun.ultimatemahjong.engine.rules.GameStatus
import com.qtekfun.ultimatemahjong.ui.board.BoardContent
import com.qtekfun.ultimatemahjong.ui.board.BoardMarks
import com.qtekfun.ultimatemahjong.ui.board.BoardStyle
import com.qtekfun.ultimatemahjong.ui.board.BoardView
import com.qtekfun.ultimatemahjong.ui.board.felt
import com.qtekfun.ultimatemahjong.ui.theme.DialogText

/**
 * The board and its controls, with the system bars hidden. No timer, score or counter is shown while playing (R-AA-3).
 * A solved game goes on to the end screen, which the caller shows.
 */
@Composable
fun GameScreen(
    state: GameUiState,
    actions: GameActions,
    modifier: Modifier = Modifier,
    style: BoardStyle = BoardStyle()
) {
    BackHandler(onBack = actions.exit)
    ImmersiveMode()
    Surface(modifier.fillMaxSize()) {
        when (state) {
            is GameUiState.Playing -> Playing(state, actions, style)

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
private fun Playing(state: GameUiState.Playing, actions: GameActions, style: BoardStyle) {
    var confirmRestart by rememberSaveable { mutableStateOf(false) }
    // The table covers the whole screen; the controls and the board lie on it.
    // With the system bars hidden, what is left to keep clear of is the display cutout.
    BoxWithConstraints(Modifier.fillMaxSize().felt(style.colors).safeDrawingPadding()) {
        val landscape = maxWidth > maxHeight
        GameLayout(
            landscape = landscape,
            // Screen readers walk the menu, then the board, then the moves, in both orientations.
            before = {
                Box(Modifier.readAt(0), propagateMinConstraints = true) {
                    MenuBar(landscape, actions) { confirmRestart = true }
                }
            },
            after = { Box(Modifier.readAt(2), propagateMinConstraints = true) { MoveBar(landscape, state, actions) } }
        ) {
            val game = state.game
            BoardView(
                BoardContent(game.deal.board, game.present, BoardMarks(game.selected, game.hint, state.shake)),
                onTap = actions.tap,
                modifier = Modifier.fillMaxSize().readAt(1),
                style = style
            )
        }
    }
    GameDialogs(state, actions, confirmRestart) { confirmRestart = false }
}

/** A part of the screen that a screen reader finishes before going on to the next [place]. */
private fun Modifier.readAt(place: Int) = semantics {
    isTraversalGroup = true
    traversalIndex = place.toFloat()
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

        confirmRestart -> AlertDialog(
            onDismissRequest = dismissRestart,
            text = { DialogText(stringResource(R.string.game_restart_question)) },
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
    val title = stringResource(R.string.stuck_title)
    AlertDialog(
        // Screen readers announce the dialog by its name.
        modifier = Modifier.semantics { paneTitle = title },
        // Dismissing would leave a board with nothing to do, so a choice is needed.
        onDismissRequest = {},
        title = { Text(title) },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End) {
                if (canUndo) TextButton(onClick = actions.undo) { Text(stringResource(R.string.stuck_undo)) }
                TextButton(onClick = actions.restart) { Text(stringResource(R.string.stuck_restart)) }
                TextButton(onClick = actions.exit) { Text(stringResource(R.string.stuck_exit)) }
            }
        }
    )
}
