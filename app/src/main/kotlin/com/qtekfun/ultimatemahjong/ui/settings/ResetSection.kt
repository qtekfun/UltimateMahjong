// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.qtekfun.ultimatemahjong.R
import com.qtekfun.ultimatemahjong.ui.theme.DialogText
import com.qtekfun.ultimatemahjong.ui.theme.SectionCard

private enum class Reset(val button: Int, val question: Int, val consequences: Int) {
    Statistics(R.string.reset_statistics, R.string.reset_statistics_question, R.string.reset_statistics_consequences),
    Path(R.string.reset_path, R.string.reset_path_question, R.string.reset_path_consequences)
}

/** The two separate resets (R-STAT-5), each asking first. */
@Composable
internal fun ResetSection(resets: Resets) {
    var asked by rememberSaveable { mutableStateOf<Reset?>(null) }
    SectionCard(stringResource(R.string.reset_title)) {
        ResetButton(Reset.Statistics, enabled = resets.statistics != null) { asked = it }
        ResetButton(Reset.Path, enabled = resets.path != null) { asked = it }
    }
    asked?.let { reset ->
        val erase = if (reset == Reset.Statistics) resets.statistics else resets.path
        AlertDialog(
            onDismissRequest = { asked = null },
            title = { Text(stringResource(reset.question)) },
            text = { DialogText(stringResource(reset.consequences)) },
            confirmButton = {
                TextButton(onClick = {
                    asked = null
                    erase?.invoke()
                }) { Text(stringResource(R.string.reset_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { asked = null }) { Text(stringResource(R.string.game_cancel)) }
            }
        )
    }
}

@Composable
private fun ResetButton(reset: Reset, enabled: Boolean, ask: (Reset) -> Unit) {
    OutlinedButton(
        onClick = { ask(reset) },
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        enabled = enabled
    ) {
        Text(stringResource(reset.button), textAlign = TextAlign.Center)
    }
}
