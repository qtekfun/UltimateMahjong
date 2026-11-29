// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.stats

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.qtekfun.ultimatemahjong.R
import com.qtekfun.ultimatemahjong.data.GameMode
import com.qtekfun.ultimatemahjong.data.GameRecord
import com.qtekfun.ultimatemahjong.data.GameResult
import com.qtekfun.ultimatemahjong.data.canReplay
import com.qtekfun.ultimatemahjong.ui.theme.contentWidth
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

internal const val HISTORY_TAG = "history"
private const val MILLIS_PER_SECOND = 1000

/** Every game of the history, with its level to play again or export (R-STAT-3). */
@Composable
internal fun History(history: List<GameRecord>, layoutNames: Map<String, String>, actions: StatisticsActions) {
    val locale = LocalConfiguration.current.locales[0]
    val dates = remember(locale) {
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
            .withLocale(locale)
            .withZone(ZoneId.systemDefault())
    }
    LazyColumn(
        Modifier.fillMaxSize().testTag(HISTORY_TAG),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        items(history, key = { it.id }) { record ->
            Entry(record, layoutNames, dates.format(Instant.ofEpochMilli(record.endedAt)), actions)
        }
    }
}

@Composable
private fun Entry(record: GameRecord, layoutNames: Map<String, String>, date: String, actions: StatisticsActions) {
    val title = title(record)
    Card(
        Modifier.contentWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        // The buttons bring their own room below.
        val below = if (record.canReplay) 4.dp else 12.dp
        Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = below)) {
            Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                // A path level is its own difficulty.
                val difficulty = record.difficulty?.takeIf { record.mode != GameMode.Path }
                    ?.let { stringResource(R.string.history_difficulty, it) }
                val facts = listOfNotNull(difficulty, layoutName(record.layoutId, layoutNames))
                if (facts.isNotEmpty()) Detail(facts.joinToString(" · "))
                Detail("${stringResource(result(record.result))} · $date")
                Detail(
                    stringResource(
                        R.string.history_details,
                        DateUtils.formatElapsedTime(record.activeMs / MILLIS_PER_SECOND),
                        record.hints,
                        record.undos
                    )
                )
            }
            if (record.canReplay) Buttons(record, title, date, actions)
        }
    }
}

/** What can be done with the level of an entry. */
@Composable
private fun Buttons(record: GameRecord, title: String, date: String, actions: StatisticsActions) {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
        actions.export?.let { export ->
            EntryButton(
                stringResource(R.string.history_export),
                stringResource(R.string.history_export_of, title, date)
            ) { export(record) }
        }
        EntryButton(
            stringResource(R.string.history_replay),
            stringResource(R.string.history_replay_of, title, date)
        ) { actions.replay(record) }
    }
}

/** A button of one entry. Screen readers hear [description], which says of which game it is. */
@Composable
private fun EntryButton(text: String, description: String, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = description }
    ) {
        Text(text)
    }
}

@Composable
private fun Detail(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun title(record: GameRecord) = when (record.mode) {
    GameMode.Path -> stringResource(R.string.path_level, record.pathLevel ?: 0)
    GameMode.Free -> stringResource(R.string.history_free)
    GameMode.Imported -> stringResource(R.string.history_imported)
}

@Composable
private fun layoutName(id: String?, names: Map<String, String>) = when {
    id == null -> null
    id == "procedural" -> stringResource(R.string.free_layout_procedural)
    id.startsWith("custom:") -> stringResource(R.string.history_custom_layout)
    else -> names[id]
}

private fun result(result: GameResult) = when (result) {
    GameResult.Won -> R.string.history_won
    GameResult.NoPairs -> R.string.history_no_pairs
    GameResult.Exited -> R.string.history_exited
}
