// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.stats

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.qtekfun.ultimatemahjong.R
import com.qtekfun.ultimatemahjong.data.BandAverages
import com.qtekfun.ultimatemahjong.data.GameRecord
import com.qtekfun.ultimatemahjong.data.Statistics
import com.qtekfun.ultimatemahjong.ui.theme.ChoiceGroup
import com.qtekfun.ultimatemahjong.ui.theme.ScreenColumn
import com.qtekfun.ultimatemahjong.ui.theme.ScreenHeader
import com.qtekfun.ultimatemahjong.ui.theme.SectionCard
import com.qtekfun.ultimatemahjong.ui.theme.contentWidth

private const val MILLIS_PER_SECOND = 1000

/** The history, the latest game first, and what it sums up to. */
data class StatisticsData(val statistics: Statistics, val history: List<GameRecord>)

/**
 * What the statistics screen can lead to. [replay] and [export] are asked only for entries whose level can be made
 * again (R-STAT-3). While [export] is null the history offers no export.
 */
data class StatisticsActions(
    val back: () -> Unit,
    val replay: (GameRecord) -> Unit,
    val export: ((GameRecord) -> Unit)? = null
)

private enum class StatisticsTab(val title: Int) {
    Overview(R.string.stats_tab_overview),
    History(R.string.stats_tab_history)
}

/**
 * Statistics (R-STAT-2): a screen of its own, plain figures with no goals, ranks or comparisons. [data] is null while
 * it is being read. [layoutNames] gives the names of classic layouts by the layout id of the records.
 */
@Composable
fun StatisticsScreen(
    data: StatisticsData?,
    layoutNames: Map<String, String>,
    actions: StatisticsActions,
    modifier: Modifier = Modifier
) {
    var tab by rememberSaveable { mutableStateOf(StatisticsTab.Overview) }
    Surface(modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.safeDrawingPadding()) {
            val landscape = maxWidth > maxHeight
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                ScreenHeader(stringResource(R.string.stats_title), actions.back, wide = landscape)
                when {
                    data == null -> Unit

                    data.history.isEmpty() -> Empty()

                    else -> {
                        ChoiceGroup(
                            options = StatisticsTab.entries,
                            selected = tab,
                            onSelect = { tab = it },
                            label = { stringResource(it.title) },
                            modifier = Modifier.padding(horizontal = 24.dp).contentWidth()
                        )
                        when (tab) {
                            StatisticsTab.Overview -> Overview(data.statistics, landscape)
                            StatisticsTab.History -> History(data.history, layoutNames, actions)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Empty() {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(stringResource(R.string.stats_empty), textAlign = TextAlign.Center)
    }
}

@Composable
private fun Overview(statistics: Statistics, landscape: Boolean) {
    // Landscape puts the chart beside the figures.
    if (landscape) {
        Row {
            ScreenColumn(Modifier.weight(1f)) {
                Totals(statistics)
                Averages(statistics.bands)
            }
            ScreenColumn(Modifier.weight(1f)) { Trend(statistics) }
        }
    } else {
        ScreenColumn(Modifier.fillMaxWidth()) {
            Totals(statistics)
            Trend(statistics)
            Averages(statistics.bands)
        }
    }
}

@Composable
private fun Totals(statistics: Statistics) {
    SectionCard(stringResource(R.string.stats_games)) {
        Figure(stringResource(R.string.stats_played), "${statistics.played}")
        Figure(stringResource(R.string.stats_solved), "${statistics.solved}")
    }
}

@Composable
private fun Trend(statistics: Statistics) {
    SectionCard(stringResource(R.string.stats_chart_title)) {
        if (statistics.trend.isEmpty()) {
            Text(stringResource(R.string.stats_chart_empty), Modifier.padding(horizontal = 4.dp))
        } else {
            DifficultyChart(statistics.trend)
        }
    }
}

@Composable
private fun Averages(bands: List<BandAverages>) {
    if (bands.isEmpty()) return
    val locale = LocalConfiguration.current.locales[0]
    SectionCard(stringResource(R.string.stats_averages)) {
        bands.forEachIndexed { index, averages ->
            if (index > 0) HorizontalDivider()
            Column(
                Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val band = averages.band
                Text(
                    band.last?.let { stringResource(R.string.stats_band, band.first, it) }
                        ?: stringResource(R.string.stats_band_open, band.first),
                    Modifier.padding(horizontal = 4.dp),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    pluralStringResource(R.plurals.stats_band_count, averages.solved, averages.solved),
                    Modifier.padding(horizontal = 4.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Figure(
                    stringResource(R.string.stats_average_time),
                    DateUtils.formatElapsedTime(averages.activeMs / MILLIS_PER_SECOND)
                )
                Figure(stringResource(R.string.stats_average_hints), "%.1f".format(locale, averages.hints))
                Figure(stringResource(R.string.stats_average_undos), "%.1f".format(locale, averages.undos))
            }
        }
    }
}

/** A name and its value, read together by screen readers. */
@Composable
private fun Figure(name: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 4.dp).semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(name, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium)
    }
}
