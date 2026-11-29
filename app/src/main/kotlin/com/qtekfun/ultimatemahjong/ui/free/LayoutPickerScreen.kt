// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.free

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.qtekfun.ultimatemahjong.R
import com.qtekfun.ultimatemahjong.data.CUSTOM_PREFIX
import com.qtekfun.ultimatemahjong.data.ClassicLayout
import com.qtekfun.ultimatemahjong.engine.model.Layout
import com.qtekfun.ultimatemahjong.ui.board.BoardGeometry
import com.qtekfun.ultimatemahjong.ui.board.TileColors
import com.qtekfun.ultimatemahjong.ui.board.drawTileBody
import com.qtekfun.ultimatemahjong.ui.theme.FeltPanel
import com.qtekfun.ultimatemahjong.ui.theme.ScreenHeader
import com.qtekfun.ultimatemahjong.ui.theme.widestWord
import java.text.Collator

/** The test tag of the grid of layouts. */
const val LAYOUT_GRID_TAG = "layouts"

private const val PREVIEW_RATIO = 4f / 3f
private val CARD_WIDTH = 150.dp
private val CARD_PADDING = 8.dp

/** The name of the layout in the language of the screen. */
@Composable
internal fun ClassicLayout.displayName(): String =
    name(LocalConfiguration.current.locales[0].language).ifEmpty { stringResource(R.string.layout_unnamed) }

/** The shape of a layout, as blank tiles on felt. It is decoration only: its name says which layout it is. */
@Composable
internal fun LayoutPreview(layout: Layout, modifier: Modifier = Modifier) {
    FeltPanel(modifier, MaterialTheme.shapes.medium) {
        Canvas(Modifier.fillMaxSize().padding(6.dp)) {
            val geometry = BoardGeometry(layout, size)
            geometry.drawOrder.forEach { drawTileBody(geometry.front(it), geometry.depth, TileColors.Classic) }
        }
    }
}

/**
 * The layouts, by name: first those the player imported (R-EXP-5), then the classic ones (R-MODE-5). [layouts] is null
 * while they are being read.
 */
@Composable
fun LayoutPickerScreen(
    layouts: List<ClassicLayout>?,
    chosen: String?,
    onChoose: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(modifier.fillMaxSize()) {
        Column(Modifier.safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            ScreenHeader(stringResource(R.string.layouts_title), onBack, wide = true)
            if (layouts == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else {
                Layouts(layouts, chosen, onChoose)
            }
        }
    }
}

@Composable
private fun Layouts(layouts: List<ClassicLayout>, chosen: String?, onChoose: (String) -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val sorted = remember(layouts, locale) {
        val collator = Collator.getInstance(locale)
        layouts.sortedWith { a, b ->
            val mine = b.id.startsWith(CUSTOM_PREFIX).compareTo(a.id.startsWith(CUSTOM_PREFIX))
            if (mine != 0) mine else collator.compare(a.name(locale.language), b.name(locale.language))
        }
    }
    // Opens at the layout already chosen.
    val state: LazyGridState = rememberLazyGridState(sorted.indexOfFirst { it.id == chosen }.coerceAtLeast(0))
    // A card is never narrower than the longest word of a name, so that large fonts get fewer columns.
    val words = widestWord(sorted.map { it.name(locale.language) }, MaterialTheme.typography.titleSmall)
    LazyVerticalGrid(
        columns = GridCells.Adaptive(maxOf(CARD_WIDTH, words + CARD_PADDING * 2)),
        modifier = Modifier.fillMaxSize().testTag(LAYOUT_GRID_TAG),
        state = state,
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(sorted, key = { it.id }) { LayoutCard(it, it.id == chosen) { onChoose(it.id) } }
    }
}

@Composable
private fun LayoutCard(layout: ClassicLayout, isChosen: Boolean, onChoose: () -> Unit) {
    Card(
        onClick = onChoose,
        modifier = Modifier.semantics { selected = isChosen },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(3.dp, MaterialTheme.colorScheme.primary).takeIf { isChosen }
    ) {
        Column(Modifier.padding(CARD_PADDING), horizontalAlignment = Alignment.CenterHorizontally) {
            LayoutPreview(layout.layout, Modifier.fillMaxWidth().aspectRatio(PREVIEW_RATIO))
            Text(
                layout.displayName(),
                Modifier.padding(top = 6.dp),
                style = MaterialTheme.typography.titleSmall,
                textAlign = TextAlign.Center
            )
            if (layout.id.startsWith(CUSTOM_PREFIX)) {
                Text(stringResource(R.string.layout_yours), style = MaterialTheme.typography.labelMedium)
            }
            Text(
                pluralStringResource(R.plurals.tile_count, layout.layout.size, layout.layout.size),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
