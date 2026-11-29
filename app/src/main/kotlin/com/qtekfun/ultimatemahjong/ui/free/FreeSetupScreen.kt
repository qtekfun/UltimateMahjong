// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.free

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.qtekfun.ultimatemahjong.R
import com.qtekfun.ultimatemahjong.data.ClassicLayout
import com.qtekfun.ultimatemahjong.ui.theme.ChoiceGroup
import com.qtekfun.ultimatemahjong.ui.theme.LargeButton
import com.qtekfun.ultimatemahjong.ui.theme.ScreenColumn
import com.qtekfun.ultimatemahjong.ui.theme.ScreenHeader
import com.qtekfun.ultimatemahjong.ui.theme.SectionCard
import com.qtekfun.ultimatemahjong.ui.theme.contentWidth
import kotlin.math.roundToInt

/** The part of the difficulties the slider covers; the field takes any (R-MODE-4). */
private const val SLIDER_TOP = 100f
private val SLIDER = 1f..SLIDER_TOP

/** Enough digits for any difficulty worth typing, and few enough to fit an Int. */
private const val DIFFICULTY_DIGITS = 9
private const val SEED_LENGTH = 20

/** What the setup screen can lead to. */
data class FreeSetupActions(
    val change: (FreeSetup) -> Unit,
    val chooseLayout: () -> Unit,
    val play: () -> Unit,
    val back: () -> Unit
)

/**
 * The choices of free mode (R-MODE-4). [layout] is the chosen classic layout, null while the choice is procedural or
 * the layout is still being read. [suggested] is the suggested difficulty, null while it is being worked out.
 */
@Composable
fun FreeSetupScreen(
    setup: FreeSetup,
    layout: ClassicLayout?,
    actions: FreeSetupActions,
    modifier: Modifier = Modifier,
    suggested: Int? = null
) {
    Surface(modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.safeDrawingPadding()) {
            val landscape = maxWidth > maxHeight
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                ScreenHeader(stringResource(R.string.home_free_mode), actions.back, wide = landscape)
                // Landscape puts the layout and Play beside the numbers.
                if (landscape) {
                    Row {
                        ScreenColumn(Modifier.weight(1f)) {
                            Difficulty(setup, suggested, actions.change)
                            Seed(setup, actions.change)
                        }
                        ScreenColumn(Modifier.weight(1f)) {
                            LayoutChoice(setup, layout, actions)
                            Play(setup, actions.play)
                        }
                    }
                } else {
                    ScreenColumn(Modifier.fillMaxWidth()) {
                        Difficulty(setup, suggested, actions.change)
                        LayoutChoice(setup, layout, actions)
                        Seed(setup, actions.change)
                        Play(setup, actions.play)
                    }
                }
            }
        }
    }
}

@Composable
private fun Difficulty(setup: FreeSetup, suggested: Int?, change: (FreeSetup) -> Unit) {
    // A difficulty typed or slid to is the player's own choice.
    fun choose(text: String) = change(setup.copy(difficultyText = text, followsSuggestion = false))
    val title = stringResource(R.string.free_difficulty)
    SectionCard(title) {
        OutlinedTextField(
            value = setup.difficultyText,
            onValueChange = { text ->
                choose(text.filter { it in '0'..'9' }.take(DIFFICULTY_DIGITS))
            },
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = title },
            singleLine = true,
            isError = setup.difficulty == null,
            supportingText = {
                val hint = if (setup.difficulty ==
                    null
                ) {
                    R.string.free_difficulty_error
                } else {
                    R.string.free_difficulty_help
                }
                Text(stringResource(hint))
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done)
        )
        Slider(
            value = (setup.difficulty ?: 1).toFloat().coerceIn(SLIDER),
            onValueChange = { choose("${it.roundToInt()}") },
            valueRange = SLIDER,
            modifier = Modifier.semantics { contentDescription = title }
        )
        if (suggested != null) {
            FilterChip(
                selected = setup.difficulty == suggested,
                onClick = { change(setup.copy(difficultyText = "$suggested", followsSuggestion = true)) },
                label = { Text(stringResource(R.string.free_suggested, suggested)) }
            )
        }
    }
}

@Composable
private fun LayoutChoice(setup: FreeSetup, layout: ClassicLayout?, actions: FreeSetupActions) {
    SectionCard(stringResource(R.string.free_layout)) {
        ChoiceGroup(
            options = listOf(false, true),
            selected = setup.layoutId != null,
            // Classic needs a layout, so it opens the list.
            onSelect = { classic ->
                if (classic) actions.chooseLayout() else actions.change(setup.copy(layoutId = null))
            },
            label = { stringResource(if (it) R.string.free_layout_classic else R.string.free_layout_procedural) }
        )
        if (layout != null && layout.id == setup.layoutId) ChosenLayout(layout, actions.chooseLayout)
    }
}

/** The chosen classic layout; tapping it opens the list again. */
@Composable
private fun ChosenLayout(layout: ClassicLayout, change: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = change).heightIn(min = 72.dp).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LayoutPreview(layout.layout, Modifier.size(width = 96.dp, height = 72.dp))
        Column(Modifier.weight(1f)) {
            Text(layout.displayName(), style = MaterialTheme.typography.titleMedium)
            Text(
                pluralStringResource(R.plurals.tile_count, layout.layout.size, layout.layout.size),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            stringResource(R.string.free_layout_change),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@Composable
private fun Seed(setup: FreeSetup, change: (FreeSetup) -> Unit) {
    val title = stringResource(R.string.free_seed)
    SectionCard(title) {
        ChoiceGroup(
            options = listOf(true, false),
            selected = setup.randomSeed,
            onSelect = { change(setup.copy(randomSeed = it)) },
            label = { stringResource(if (it) R.string.free_seed_random else R.string.free_seed_typed) }
        )
        if (!setup.randomSeed) {
            val wrong = setup.typedSeed == null && setup.seedText.isNotBlank()
            OutlinedTextField(
                value = setup.seedText,
                onValueChange = { change(setup.copy(seedText = it.take(SEED_LENGTH))) },
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = title },
                singleLine = true,
                isError = wrong,
                supportingText = {
                    Text(stringResource(if (wrong) R.string.free_seed_error else R.string.free_seed_help))
                },
                // Not the number pad: a seed may be negative or hexadecimal.
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Done)
            )
        }
    }
}

@Composable
private fun Play(setup: FreeSetup, play: () -> Unit) {
    LargeButton(stringResource(R.string.free_play), play, Modifier.contentWidth(), enabled = setup.complete)
}
