// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.io

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qtekfun.ultimatemahjong.R
import com.qtekfun.ultimatemahjong.ui.theme.DialogText
import java.io.File

/**
 * What exporting shows, over whichever screen started it. It must stay composed while the file picker is open, so it
 * sits above the navigation.
 */
@Composable
fun ExportDialogs(model: ExportViewModel) {
    val state by model.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(EXPORT_MIME_TYPE),
        model::save
    )
    val start = { open: () -> Unit ->
        try {
            open()
        } catch (_: ActivityNotFoundException) {
            model.failed()
        }
    }
    when (val current = state) {
        ExportState.Idle -> Unit

        is ExportState.Working -> ProgressDialog(
            stringResource(R.string.export_preparing),
            current.done,
            current.total,
            model::dismiss
        )

        is ExportState.Ready -> Destination(
            file = current.file,
            onSave = {
                model.chooseDocument(current.file)
                start { picker.launch(current.file.name) }
            },
            onShare = {
                model.dismiss()
                start { context.startActivity(shareIntent(context, current.file)) }
            },
            onCancel = model::dismiss
        )

        ExportState.Failed -> MessageDialog(stringResource(R.string.export_failed), model::dismiss)
    }
}

@Composable
private fun Destination(file: File, onSave: () -> Unit, onShare: () -> Unit, onCancel: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.export_title)) },
        text = { DialogText(file.name) },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End) {
                TextButton(onClick = onSave) { Text(stringResource(R.string.export_save)) }
                TextButton(onClick = onShare) { Text(stringResource(R.string.export_share)) }
                TextButton(onClick = onCancel) { Text(stringResource(R.string.game_cancel)) }
            }
        }
    )
}
