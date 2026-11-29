// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

@file:Suppress("MagicNumber") // The widths of the halo.

package com.qtekfun.ultimatemahjong.ui.board

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.qtekfun.ultimatemahjong.engine.model.TileSet
import com.qtekfun.ultimatemahjong.engine.rules.Topology

/** The tiles of [present] that cannot be taken now. */
internal fun blocked(topology: Topology, present: TileSet): Set<Int> =
    present.filter { !topology.isFree(it, present) }.toSet()

/** A translucent layer over the face of a tile. */
internal fun DrawScope.wash(front: Rect, color: Color) {
    drawRoundRect(color, front.topLeft, front.size, CornerRadius(front.width * CORNER))
}

internal fun DrawScope.outline(topLeft: Offset, size: Size, stroke: Float, color: Color) {
    drawRoundRect(color, topLeft, size, CornerRadius(size.width * CORNER), style = Stroke(stroke))
}

/** An outline with a halo around it. */
internal fun DrawScope.glow(front: Rect, stroke: Float, color: Color) {
    listOf(2.6f to 0.18f, 1.8f to 0.28f).forEach { (width, alpha) ->
        outline(front.topLeft, front.size, stroke * width, color.copy(alpha = color.alpha * alpha))
    }
    outline(front.topLeft, front.size, stroke, color)
}
