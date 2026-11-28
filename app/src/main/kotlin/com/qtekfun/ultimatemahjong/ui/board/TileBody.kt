// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

@file:Suppress("MagicNumber")

package com.qtekfun.ultimatemahjong.ui.board

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

/** The blank tile: its front at [front] and the side faces showing [depth] pixels to the right and below. */
fun DrawScope.drawTileBody(front: Rect, depth: Float, colors: TileColors) {
    val corner = CornerRadius(front.width * 0.1f)
    val edge = Stroke(maxOf(1f, front.width * 0.018f))
    val back = front.translate(Offset(depth, depth))
    drawRoundRect(colors.side, back.topLeft, back.size, corner)
    drawRoundRect(colors.edge, back.topLeft, back.size, corner, style = edge)
    drawRoundRect(colors.body, front.topLeft, front.size, corner)
    drawRoundRect(colors.edge, front.topLeft, front.size, corner, style = edge)
}
