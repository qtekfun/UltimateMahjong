// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

@file:Suppress("MagicNumber") // Proportions of the drawing.

package com.qtekfun.ultimatemahjong.ui.board

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

/** How far the shadow of a tile reaches beyond its front, in side-face depths. */
const val SHADOW_REACH = 2.4f

/** The corner radius of a tile, as a fraction of its width. */
const val CORNER = 0.13f

/** Faint copies, each a bit further out: together they read as a soft shadow. */
private val SHADOW_STEPS = listOf(2.4f, 2.1f, 1.8f, 1.5f, 1.25f)
private val SHADOW = Color.Black.copy(alpha = 0.075f)

/** How much of the depth is the ivory layer; the rest is the coloured back. */
private const val BEVEL_PART = 0.45f

/**
 * The blank tile: its face at [front]; below and to the right, [depth] pixels of thickness, an ivory layer on a
 * coloured back; and a soft shadow beyond them. Tiles of the same layer cover each other's shadows, so it shows only
 * where it falls on a lower layer.
 */
fun DrawScope.drawTileBody(front: Rect, depth: Float, colors: TileColors) {
    val corner = CornerRadius(front.width * CORNER)
    val edge = Stroke(maxOf(1f, front.width * 0.016f))

    fun slab(rect: Rect, color: Color) = drawRoundRect(color, rect.topLeft, rect.size, corner)

    fun outline(rect: Rect, color: Color) = drawRoundRect(color, rect.topLeft, rect.size, corner, style = edge)

    SHADOW_STEPS.forEach { slab(front.translate(Offset(depth * it * 0.8f, depth * it)), SHADOW) }

    val back = front.translate(Offset(depth, depth))
    slab(back, colors.side)
    outline(back, colors.edge)
    // Stacked copies fill the corners, so the thickness looks solid.
    slab(front.translate(Offset(depth * 0.75f, depth * 0.75f)), colors.side)
    slab(front.translate(Offset(depth * BEVEL_PART, depth * BEVEL_PART)), colors.bevel)
    slab(front.translate(Offset(depth * 0.2f, depth * 0.2f)), colors.bevel)

    drawRoundRect(
        Brush.verticalGradient(listOf(colors.body, colors.bodyShade), front.top, front.bottom),
        front.topLeft,
        front.size,
        corner
    )
    // A line of light inside the upper and left edges.
    val inner = front.deflate(front.width * 0.028f).translate(Offset(front.width * 0.008f, front.width * 0.008f))
    drawRoundRect(
        Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.55f), Color.Transparent),
            front.topLeft,
            front.center
        ),
        inner.topLeft,
        inner.size,
        corner,
        style = edge
    )
    outline(front, colors.edge.copy(alpha = 0.75f))
}
