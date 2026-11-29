// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.board

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush

private const val REACH = 0.72f

/** The table under the tiles: lit in the middle, darker towards the edges. */
fun Modifier.felt(colors: TileColors): Modifier = drawBehind {
    val radius = maxOf(size.width, size.height, 1f) * REACH
    drawRect(
        Brush.radialGradient(
            listOf(colors.feltCenter, colors.feltEdge),
            Offset(size.width / 2, size.height / 2),
            radius
        )
    )
}
