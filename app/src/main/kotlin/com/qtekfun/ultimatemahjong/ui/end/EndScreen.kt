// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.end

import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.qtekfun.ultimatemahjong.R
import com.qtekfun.ultimatemahjong.ui.theme.LargeButton
import com.qtekfun.ultimatemahjong.ui.theme.ScreenColumn
import com.qtekfun.ultimatemahjong.ui.theme.SectionCard
import com.qtekfun.ultimatemahjong.ui.theme.contentWidth

private const val MILLIS_PER_SECOND = 1000

/** What a solved level was like. [pathLevel] is null outside the path, [difficulty] where it is not known. */
data class SolvedSummary(val pathLevel: Int?, val difficulty: Int?, val activeMs: Long, val hints: Int, val undos: Int)

/**
 * The screen after solving a level (R-END). It says what happened and waits: nothing is celebrated, counted down or
 * started by itself, and the two ways on weigh exactly the same, with neither of them focused. [onExport] is the
 * secondary action of R-END-4; without it the button is disabled.
 */
@Composable
fun EndScreen(
    summary: SolvedSummary,
    onContinue: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    onExport: (() -> Unit)? = null
) {
    BackHandler(onBack = onExit)
    val choices = @Composable {
        Row(Modifier.contentWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LargeButton(stringResource(R.string.end_continue), onContinue, Modifier.weight(1f), prominent = false)
            LargeButton(stringResource(R.string.end_exit), onExit, Modifier.weight(1f), prominent = false)
        }
        TextButton(onClick = { onExport?.invoke() }, enabled = onExport != null) {
            Text(stringResource(R.string.end_export))
        }
    }
    Surface(modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.safeDrawingPadding()) {
            if (maxWidth > maxHeight) {
                Row {
                    ScreenColumn(Modifier.weight(1f)) { Summary(summary) }
                    ScreenColumn(Modifier.weight(1f)) { choices() }
                }
            } else {
                ScreenColumn(Modifier.fillMaxWidth()) {
                    Summary(summary)
                    choices()
                }
            }
        }
    }
}

@Composable
private fun Summary(summary: SolvedSummary) {
    val title = summary.pathLevel?.let { stringResource(R.string.end_title_path, "$it") }
        ?: stringResource(R.string.end_title)
    Text(
        title,
        Modifier.semantics { heading() },
        style = MaterialTheme.typography.headlineMedium,
        textAlign = TextAlign.Center
    )
    SectionCard(stringResource(R.string.end_details)) {
        summary.difficulty?.let { Fact(stringResource(R.string.free_difficulty), "$it") }
        Fact(stringResource(R.string.end_time), DateUtils.formatElapsedTime(summary.activeMs / MILLIS_PER_SECOND))
        Fact(stringResource(R.string.end_hints), "${summary.hints}")
        Fact(stringResource(R.string.end_undos), "${summary.undos}")
    }
}

/** A name and its value, read together by screen readers. */
@Composable
private fun Fact(name: String, value: String) {
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(name, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium)
    }
}
