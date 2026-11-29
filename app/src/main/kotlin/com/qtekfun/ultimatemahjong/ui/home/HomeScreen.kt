// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.home

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import com.qtekfun.ultimatemahjong.ui.theme.contentWidth

private val ART_HEIGHT = 128.dp

/** The path card of the home screen. [onList] is null while no level has been solved. */
data class PathEntry(val level: Int, val onContinue: () -> Unit, val onList: (() -> Unit)? = null)

/** The other destinations. [onImport] leads to importing and exporting. */
data class HomeEntries(
    val onSettings: () -> Unit = {},
    val onImport: (() -> Unit)? = null,
    val onStatistics: (() -> Unit)? = null
)

/**
 * The home screen (R-AA-5): no badges, counters or "new" dots, and nothing moves by itself. It offers only what works.
 * [onContinue] is null when there is no game to go back to, other than through [path].
 */
@Composable
fun HomeScreen(
    onFreeMode: () -> Unit,
    modifier: Modifier = Modifier,
    onContinue: (() -> Unit)? = null,
    path: PathEntry? = null,
    entries: HomeEntries = HomeEntries()
) {
    Surface(modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.safeDrawingPadding()) {
            // Landscape puts the picture and the choices side by side.
            if (maxWidth > maxHeight) {
                Row {
                    ScreenColumn(Modifier.weight(1f)) { Welcome() }
                    ScreenColumn(Modifier.weight(1f)) {
                        Choices(onFreeMode, onContinue, path)
                        Entries(entries)
                    }
                }
            } else {
                ScreenColumn(Modifier.fillMaxWidth()) {
                    Welcome()
                    Choices(onFreeMode, onContinue, path)
                    Entries(entries)
                }
            }
        }
    }
}

@Composable
private fun Welcome() {
    HomeArt(Modifier.contentWidth().height(ART_HEIGHT))
    Text(
        stringResource(R.string.app_name),
        Modifier.semantics { heading() },
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.primary,
        textAlign = TextAlign.Center
    )
}

/** The destinations that are not about playing (R-AA-5), quieter than the ways to play. */
@Composable
private fun Entries(entries: HomeEntries) {
    entries.onStatistics?.let { open ->
        TextButton(onClick = open) { Text(stringResource(R.string.stats_title)) }
    }
    entries.onImport?.let { open ->
        TextButton(onClick = open) { Text(stringResource(R.string.home_import)) }
    }
    TextButton(onClick = entries.onSettings) { Text(stringResource(R.string.home_settings)) }
}

/** Only the first of the choices offered gets the strongest style. */
@Composable
private fun Choices(onFreeMode: () -> Unit, onContinue: (() -> Unit)?, path: PathEntry?) {
    if (onContinue != null) {
        LargeButton(stringResource(R.string.home_continue), onContinue, Modifier.contentWidth())
    }
    if (path != null) {
        LargeButton(
            stringResource(R.string.home_continue_path, path.level),
            path.onContinue,
            Modifier.contentWidth(),
            prominent = onContinue == null
        )
    }
    LargeButton(
        stringResource(R.string.home_free_mode),
        onFreeMode,
        Modifier.contentWidth(),
        prominent = onContinue == null && path == null
    )
    path?.onList?.let { open ->
        TextButton(onClick = open) { Text(stringResource(R.string.path_list_title)) }
    }
}
