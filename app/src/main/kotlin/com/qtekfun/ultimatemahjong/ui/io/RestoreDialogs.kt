// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.io

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.qtekfun.ultimatemahjong.R
import com.qtekfun.ultimatemahjong.engine.format.validation.Backup

/** What restoring a backup shows. */
@Composable
fun RestoreDialogs(state: RestoreState, confirm: () -> Unit, dismiss: () -> Unit) {
    when (state) {
        RestoreState.Idle -> Unit

        RestoreState.Reading -> ProgressDialog(stringResource(R.string.import_reading), 0, 0, dismiss)

        is RestoreState.Failed -> MessageDialog(LocalResources.current.message(state.failure), dismiss)

        is RestoreState.Confirm -> ConfirmRestore(state.backup, confirm, dismiss)

        RestoreState.Restoring -> AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.restore_working)) },
            text = { LinearProgressIndicator() },
            confirmButton = {}
        )

        RestoreState.Done -> MessageDialog(stringResource(R.string.restore_done), dismiss)
    }
}

/** Says what is in the backup and what replacing means (R-EXP-6). */
@Composable
private fun ConfirmRestore(backup: Backup, confirm: () -> Unit, cancel: () -> Unit) {
    AlertDialog(
        onDismissRequest = cancel,
        title = { Text(stringResource(R.string.restore_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.restore_warning))
                Text(stringResource(R.string.restore_path_level, backup.path.currentLevel))
                Text(stringResource(R.string.restore_games, backup.games.size))
                Text(stringResource(R.string.restore_levels, backup.levels.size))
                Text(stringResource(R.string.restore_layouts, backup.layouts.size))
            }
        },
        confirmButton = { TextButton(onClick = confirm) { Text(stringResource(R.string.restore_replace)) } },
        dismissButton = { TextButton(onClick = cancel) { Text(stringResource(R.string.game_cancel)) } }
    )
}
