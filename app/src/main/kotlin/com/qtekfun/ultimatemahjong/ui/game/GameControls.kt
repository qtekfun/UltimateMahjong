// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

@file:Suppress("MagicNumber") // Colour values.

package com.qtekfun.ultimatemahjong.ui.game

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.qtekfun.ultimatemahjong.R
import com.qtekfun.ultimatemahjong.engine.rules.GameStatus

/*
 * The controls are dark glass pills with ivory writing: they read well on every felt, whatever the colour scheme of
 * the rest of the app.
 */
internal val GLASS = Color(0x73000000)
internal val IVORY = Color(0xFFFDF8EA)
private val RIM = BorderStroke(1.dp, Color(0x33FDF8EA))
private const val FADED = 0.38f

@Composable
private fun TableButton(
    @DrawableRes icon: Int,
    @StringRes label: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = GLASS,
            contentColor = IVORY,
            disabledContainerColor = GLASS.copy(alpha = GLASS.alpha * FADED),
            disabledContentColor = IVORY.copy(alpha = FADED)
        ),
        border = RIM,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Icon(painterResource(icon), contentDescription = null, Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(label))
    }
}

/** Exit, export and restart: a row above the board, or a column at its start, spread apart. */
@Composable
internal fun MenuBar(landscape: Boolean, actions: GameActions, restart: () -> Unit) {
    val buttons = @Composable {
        TableButton(R.drawable.ic_exit, R.string.game_exit, actions.exit)
        TableButton(R.drawable.ic_export, R.string.game_export, actions.export)
        TableButton(R.drawable.ic_restart, R.string.game_restart, restart)
    }
    if (landscape) {
        Column(
            Modifier.padding(8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) { buttons() }
    } else {
        // With a large font the three do not fit in one line.
        FlowRow(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), Arrangement.SpaceBetween) { buttons() }
    }
}

/** Undo, hint and redo: a row below the board, or a column at its end. */
@Composable
internal fun MoveBar(landscape: Boolean, state: GameUiState.Playing, actions: GameActions) {
    val buttons = @Composable {
        if (state.undoAllowed) {
            TableButton(R.drawable.ic_undo, R.string.game_undo, actions.undo, enabled = state.canUndo)
        }
        TableButton(
            R.drawable.ic_hint,
            R.string.game_hint,
            actions.hint,
            enabled = state.game.status == GameStatus.Playing
        )
        if (state.undoAllowed) {
            TableButton(R.drawable.ic_redo, R.string.game_redo, actions.redo, enabled = state.canRedo)
        }
    }
    if (landscape) {
        Column(
            Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) { buttons() }
    } else {
        FlowRow(Modifier.padding(horizontal = 8.dp, vertical = 8.dp), Arrangement.SpaceEvenly) { buttons() }
    }
}
