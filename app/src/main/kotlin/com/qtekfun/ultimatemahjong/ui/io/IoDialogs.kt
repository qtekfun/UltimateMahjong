// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.io

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.qtekfun.ultimatemahjong.R
import com.qtekfun.ultimatemahjong.ui.theme.DialogText

/** Slow work that can be stopped. [total] is 0 while there is nothing to count. */
@Composable
internal fun ProgressDialog(title: String, done: Int, total: Int, cancel: () -> Unit) {
    AlertDialog(
        onDismissRequest = {},
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (total > 0) {
                    LinearProgressIndicator(progress = { done.toFloat() / total })
                    Text(stringResource(R.string.io_progress, done, total))
                } else {
                    LinearProgressIndicator()
                }
            }
        },
        confirmButton = { TextButton(onClick = cancel) { Text(stringResource(R.string.game_cancel)) } }
    )
}

@Composable
internal fun MessageDialog(message: String, dismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = dismiss,
        text = { DialogText(message) },
        confirmButton = { TextButton(onClick = dismiss) { Text(stringResource(R.string.io_ok)) } }
    )
}
