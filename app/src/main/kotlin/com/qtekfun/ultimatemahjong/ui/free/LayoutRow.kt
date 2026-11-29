// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.free

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.qtekfun.ultimatemahjong.R
import com.qtekfun.ultimatemahjong.data.ClassicLayout
import com.qtekfun.ultimatemahjong.ui.theme.widestWord

private val PREVIEW_WIDTH = 96.dp
private val PREVIEW_HEIGHT = 72.dp
private val GAP = 12.dp

/** What an action says, and the room it needs at the sides of its words. */
internal data class RowAction(val text: String, val padding: Dp, val content: @Composable () -> Unit)

/**
 * A layout in a list or a setting: its shape beside its name and what can be done with it, or above them where a large
 * font would otherwise break their words.
 */
@Composable
internal fun LayoutRow(layout: ClassicLayout, action: RowAction, modifier: Modifier = Modifier) {
    val name = layout.displayName()
    val nameWord = widestWord(listOf(name), MaterialTheme.typography.titleMedium)
    val actionWord = widestWord(listOf(action.text), MaterialTheme.typography.labelLarge)
    BoxWithConstraints(modifier) {
        val beside = PREVIEW_WIDTH + nameWord + actionWord + action.padding * 2 + GAP * 2 <= maxWidth
        val preview = @Composable { LayoutPreview(layout.layout, Modifier.size(PREVIEW_WIDTH, PREVIEW_HEIGHT)) }
        val facts = @Composable { width: Modifier ->
            Column(width) {
                Text(name, style = MaterialTheme.typography.titleMedium)
                Text(
                    pluralStringResource(R.plurals.tile_count, layout.layout.size, layout.layout.size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (beside) {
            Row(horizontalArrangement = Arrangement.spacedBy(GAP), verticalAlignment = Alignment.CenterVertically) {
                preview()
                facts(Modifier.weight(1f))
                action.content()
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(GAP)) {
                preview()
                facts(Modifier)
                action.content()
            }
        }
    }
}
