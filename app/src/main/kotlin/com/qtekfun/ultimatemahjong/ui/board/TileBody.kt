// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

@file:Suppress("MagicNumber")

package com.qtekfun.ultimatemahjong.ui.board

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

/** How far the shadow of a tile reaches beyond its front, in side-face depths. */
const val SHADOW_REACH = 2.4f

private val SHADOW = Color.Black.copy(alpha = 0.16f)

/**
 * The blank tile: its front at [front], the side faces showing [depth] pixels to the right and below, and a soft shadow
 * beyond them. Tiles of the same layer cover each other's shadows, so it shows only where it falls on a lower layer.
 */
fun DrawScope.drawTileBody(front: Rect, depth: Float, colors: TileColors) {
    val corner = CornerRadius(front.width * 0.1f)
    val edge = Stroke(maxOf(1f, front.width * 0.018f))
    val back = front.translate(Offset(depth, depth))
    for (step in listOf(SHADOW_REACH, SHADOW_REACH * 0.75f)) {
        val shadow = front.translate(Offset(depth * step, depth * step))
        drawRoundRect(SHADOW, shadow.topLeft, shadow.size, corner)
    }
    drawRoundRect(colors.side, back.topLeft, back.size, corner)
    drawRoundRect(colors.edge, back.topLeft, back.size, corner, style = edge)
    drawRoundRect(colors.body, front.topLeft, front.size, corner)
    drawRoundRect(colors.edge, front.topLeft, front.size, corner, style = edge)
}
