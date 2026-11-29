// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.io

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.qtekfun.ultimatemahjong.R
import com.qtekfun.ultimatemahjong.ui.theme.DialogText

/** What importing shows: progress, the question about duplicates, and how it ended. */
@Composable
fun ImportDialogs(state: ImportState, duplicates: (replace: Boolean) -> Unit, dismiss: () -> Unit) {
    when (state) {
        ImportState.Idle -> Unit

        is ImportState.Working ->
            ProgressDialog(stringResource(R.string.import_reading), state.done, state.total, dismiss)

        is ImportState.Failed -> MessageDialog(LocalResources.current.message(state.failure), dismiss)

        is ImportState.Duplicates -> DuplicatesDialog(state.duplicates, duplicates, dismiss)

        is ImportState.Done -> MessageDialog(summary(state), dismiss)

        is ImportState.LayoutAdded -> MessageDialog(stringResource(R.string.import_layout_added), dismiss)
    }
}

@Composable
private fun summary(done: ImportState.Done): String {
    val lines = listOf(
        pluralStringResource(R.plurals.import_added, done.added, done.added),
        if (done.skipped > 0) pluralStringResource(R.plurals.import_skipped, done.skipped, done.skipped) else null,
        if (done.unverified > 0) {
            pluralStringResource(R.plurals.import_unverified, done.unverified, done.unverified)
        } else {
            null
        }
    )
    return lines.filterNotNull().joinToString("\n")
}

@Composable
private fun DuplicatesDialog(count: Int, choose: (replace: Boolean) -> Unit, cancel: () -> Unit) {
    AlertDialog(
        onDismissRequest = cancel,
        text = { DialogText(pluralStringResource(R.plurals.import_duplicates, count, count)) },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End) {
                TextButton(onClick = { choose(false) }) { Text(stringResource(R.string.import_duplicates_skip)) }
                TextButton(onClick = { choose(true) }) { Text(stringResource(R.string.import_duplicates_replace)) }
                TextButton(onClick = cancel) { Text(stringResource(R.string.game_cancel)) }
            }
        }
    )
}
