// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.game

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints

/**
 * The board between two bars of controls: above and below it in portrait, at its sides in landscape, where height is
 * what limits the size of the tiles. The board gets all the room the bars leave.
 *
 * This is one layout for both orientations, not a `Row` and a `Column`, so that the board keeps its place in the
 * composition and its saved zoom survives a rotation.
 */
@Composable
internal fun GameLayout(
    landscape: Boolean,
    before: @Composable () -> Unit,
    after: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    board: @Composable () -> Unit
) {
    Layout(contents = listOf(before, after, board), modifier = modifier) { (first, last, middle), constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        // A bar fills the side it lies along and is as thick as its buttons need.
        val bar = if (landscape) {
            Constraints(maxWidth = width, minHeight = height, maxHeight = height)
        } else {
            Constraints(minWidth = width, maxWidth = width, maxHeight = height)
        }
        val start = first.single().measure(bar)
        val end = last.single().measure(bar)
        val room = if (landscape) {
            Constraints.fixed((width - start.width - end.width).coerceAtLeast(0), height)
        } else {
            Constraints.fixed(width, (height - start.height - end.height).coerceAtLeast(0))
        }
        val center = middle.single().measure(room)
        layout(width, height) {
            start.placeRelative(0, 0)
            if (landscape) {
                center.placeRelative(start.width, 0)
                end.placeRelative(width - end.width, 0)
            } else {
                center.placeRelative(0, start.height)
                end.placeRelative(0, height - end.height)
            }
        }
    }
}
