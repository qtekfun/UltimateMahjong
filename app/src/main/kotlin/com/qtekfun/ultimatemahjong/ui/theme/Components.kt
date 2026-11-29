// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.qtekfun.ultimatemahjong.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.qtekfun.ultimatemahjong.R

/*
 * The pieces every screen outside the board is built from, so that they look and behave alike.
 */

/** Keeps content a comfortable column on tablets and unfolded phones. */
private val CONTENT_WIDTH = 480.dp

private val TOUCH_TARGET = 48.dp
private val CHOICE_GAP = 4.dp
private const val NARROW_COLUMNS = 4
private val CHOICE_PADDING = 4.dp
private const val FELT_SHEEN = 0.09f

/** A surface darker than this belongs to a dark theme. */
private const val DARK_BELOW = 0.5f

/** The width of a block of content: all there is, up to a comfortable limit. */
fun Modifier.contentWidth(): Modifier = widthIn(max = CONTENT_WIDTH).fillMaxWidth()

/** A column centred in the available height, which scrolls when it does not fit. */
@Composable
fun ScreenColumn(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxHeight().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content
    )
}

/**
 * The top of a screen that was opened from another: the way back and the title. [wide] lines it up with content that
 * uses the whole width.
 */
@Composable
fun ScreenHeader(title: String, onBack: () -> Unit, modifier: Modifier = Modifier, wide: Boolean = false) {
    Row(
        modifier.then(if (wide) Modifier.fillMaxWidth() else Modifier.contentWidth())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(onClick = onBack) { Text(stringResource(R.string.back)) }
        Text(
            title,
            Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.headlineSmall
        )
    }
}

/** A titled group of related controls. [oneWord] keeps a title that is a single long word whole. */
@Composable
fun SectionCard(
    title: String,
    modifier: Modifier = Modifier,
    oneWord: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier.contentWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val heading = Modifier.padding(horizontal = 4.dp).semantics { heading() }
            if (oneWord) {
                WholeWord(title, MaterialTheme.typography.titleLarge, heading)
            } else {
                Text(title, heading, style = MaterialTheme.typography.titleLarge)
            }
            content()
        }
    }
}

/** The name of a control inside a [SectionCard]. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier.padding(horizontal = 4.dp),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/**
 * A large full-width button. Use [prominent] for the one thing a screen is most likely wanted for; where choices must
 * weigh the same (R-END-2), give all of them the same value.
 */
@Composable
fun LargeButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    prominent: Boolean = true,
    enabled: Boolean = true
) {
    val sized = modifier.fillMaxWidth().heightIn(min = ButtonDefaults.MediumContainerHeight)
    val label: @Composable () -> Unit = {
        Text(text, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
    }
    if (prominent) {
        Button(onClick = onClick, shapes = ButtonDefaults.shapes(), modifier = sized, enabled = enabled) { label() }
    } else {
        FilledTonalButton(onClick, ButtonDefaults.shapes(), sized, enabled) { label() }
    }
}

/**
 * One choice among a few [options], as toggle buttons of equal width. They share one row if each keeps a comfortable
 * touch target and its words whole, and otherwise form a grid. The chosen one changes both colour and shape.
 */
@Composable
fun <T> ChoiceGroup(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
    modifier: Modifier = Modifier
) {
    // Wide enough to hit, and for the longest word of any of them.
    val word = widestWord(options.map { label(it) }, MaterialTheme.typography.labelLarge)
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val cell = maxOf(TOUCH_TARGET, word + CHOICE_PADDING * 2)
        val columns = listOf(options.size, NARROW_COLUMNS, 2)
            .filter { it <= options.size }
            .firstOrNull { cell * it + CHOICE_GAP * (it - 1) <= maxWidth }
            ?: 1
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(CHOICE_GAP)) {
            options.chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(CHOICE_GAP)) {
                    row.forEach { option ->
                        Choice(label(option), option == selected, Modifier.weight(1f)) { onSelect(option) }
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun Choice(text: String, selected: Boolean, modifier: Modifier, onSelect: () -> Unit) {
    ToggleButton(
        checked = selected,
        // Choosing the chosen one again keeps it.
        onCheckedChange = { onSelect() },
        modifier = modifier.heightIn(min = TOUCH_TARGET).semantics { role = Role.RadioButton },
        colors = ToggleButtonDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
        ),
        contentPadding = PaddingValues(horizontal = CHOICE_PADDING, vertical = 8.dp)
    ) {
        Text(text, textAlign = TextAlign.Center)
    }
}

/** A piece of the game table, lit softly from above. */
@Composable
fun FeltPanel(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.extraLarge,
    content: @Composable BoxScope.() -> Unit
) {
    // Read from the scheme, so that a theme chosen by hand counts too.
    val dark = MaterialTheme.colorScheme.surface.luminance() < DARK_BELOW
    val felt = if (dark) FeltDark else FeltLight
    Box(
        modifier
            .clip(shape)
            .background(Brush.radialGradient(listOf(lerp(felt, Color.White, FELT_SHEEN), felt))),
        content = content
    )
}
