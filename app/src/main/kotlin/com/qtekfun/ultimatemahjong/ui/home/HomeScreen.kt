// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.home

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.qtekfun.ultimatemahjong.R
import com.qtekfun.ultimatemahjong.ui.theme.ChoiceGroup
import com.qtekfun.ultimatemahjong.ui.theme.LargeButton
import com.qtekfun.ultimatemahjong.ui.theme.ScreenColumn
import com.qtekfun.ultimatemahjong.ui.theme.SectionCard
import com.qtekfun.ultimatemahjong.ui.theme.SectionLabel
import com.qtekfun.ultimatemahjong.ui.theme.contentWidth

// A spread over the curve, to feel how levels differ.
@Suppress("MagicNumber")
private val DIFFICULTIES = listOf(1, 5, 10, 20, 40, 80, 150)
private const val DEFAULT_DIFFICULTY = 5
private const val TURTLE = "turtle"
private val ART_HEIGHT = 128.dp

/** The free mode card gets more of a landscape screen, so that the difficulties fit in one row. */
private const val FREE_MODE_SHARE = 1.3f

/** The path card of the home screen. [onList] is null while no level has been solved. */
data class PathEntry(val level: Int, val onContinue: () -> Unit, val onList: (() -> Unit)? = null)

/**
 * The home screen (R-AA-5): no badges, counters or "new" dots, and nothing moves by itself. It offers only what works.
 * [onContinue] is null when there is no game to go back to, other than through [path].
 *
 * The free mode card holds the few choices there are until the free mode setup of Phase 6 (T6.3).
 */
@Composable
fun HomeScreen(
    onStart: (difficulty: Int, layoutId: String?) -> Unit,
    modifier: Modifier = Modifier,
    onContinue: (() -> Unit)? = null,
    path: PathEntry? = null
) {
    // Play gets the strongest style only when there is nothing to continue.
    val prominentPlay = onContinue == null && path == null
    Surface(modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.safeDrawingPadding()) {
            // Landscape puts the two halves side by side.
            if (maxWidth > maxHeight) {
                Row {
                    ScreenColumn(Modifier.weight(1f)) { Welcome(onContinue, path) }
                    ScreenColumn(Modifier.weight(FREE_MODE_SHARE)) { FreeMode(onStart, prominentPlay) }
                }
            } else {
                ScreenColumn(Modifier.fillMaxWidth()) {
                    Welcome(onContinue, path)
                    FreeMode(onStart, prominentPlay)
                }
            }
        }
    }
}

@Composable
private fun Welcome(onContinue: (() -> Unit)?, path: PathEntry?) {
    HomeArt(Modifier.contentWidth().height(ART_HEIGHT))
    Text(
        stringResource(R.string.app_name),
        Modifier.semantics { heading() },
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.primary,
        textAlign = TextAlign.Center
    )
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
        path.onList?.let { open ->
            TextButton(onClick = open) { Text(stringResource(R.string.path_list_title)) }
        }
    }
}

@Composable
private fun FreeMode(onStart: (difficulty: Int, layoutId: String?) -> Unit, prominent: Boolean) {
    var difficulty by rememberSaveable { mutableIntStateOf(DEFAULT_DIFFICULTY) }
    var turtle by rememberSaveable { mutableStateOf(false) }
    SectionCard(stringResource(R.string.home_free_mode)) {
        SectionLabel(stringResource(R.string.home_difficulty))
        ChoiceGroup(DIFFICULTIES, difficulty, { difficulty = it }, label = { "$it" })
        SectionLabel(stringResource(R.string.home_layout))
        ChoiceGroup(
            options = listOf(false, true),
            selected = turtle,
            onSelect = { turtle = it },
            label = {
                stringResource(if (it) R.string.home_layout_turtle else R.string.home_layout_procedural)
            }
        )
        LargeButton(
            stringResource(R.string.home_play),
            onClick = { onStart(difficulty, TURTLE.takeIf { turtle }) },
            modifier = Modifier.padding(top = 8.dp),
            prominent = prominent
        )
    }
}
