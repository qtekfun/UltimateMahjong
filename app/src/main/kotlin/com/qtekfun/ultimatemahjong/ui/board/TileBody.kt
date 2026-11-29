// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

@file:Suppress("MagicNumber") // Proportions of the drawing.

package com.qtekfun.ultimatemahjong.ui.board

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import kotlin.math.ceil

/** How far the shadow of a tile reaches beyond its front, in side-face depths. */
const val SHADOW_REACH = 2.4f

/** The corner radius of a tile, as a fraction of its width. */
const val CORNER = 0.14f

/** How much of the depth is the ivory layer; the rest is the coloured back. */
private const val BEVEL_PART = 0.46f

/**
 * The blank tile: its face at [front]; below and to the right, [depth] pixels of thickness, an ivory layer on a
 * coloured back; and a soft shadow beyond them. Tiles of the same layer cover each other's shadows, so it shows only
 * where it falls on a lower layer.
 */
fun DrawScope.drawTileBody(front: Rect, depth: Float, colors: TileColors) {
    val corner = CornerRadius(front.width * CORNER)
    drawShadow(front, depth, corner)
    drawThickness(front, depth, corner, colors)
    drawFaceSurface(front, corner, colors)
}

private fun DrawScope.drawShadow(front: Rect, depth: Float, corner: CornerRadius) {
    if (depth <= 0f) return
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    // A wide faint one for the ambient light and a tight one where the tile touches what is below.
    listOf(Triple(1.55f, 0.55f, 0.34f), Triple(1.1f, 0.18f, 0.3f)).forEach { (offset, blur, alpha) ->
        paint.color = Color.Black.copy(alpha = alpha).toArgb()
        paint.maskFilter = BlurMaskFilter(depth * blur, BlurMaskFilter.Blur.NORMAL)
        val shifted = front.translate(Offset(depth * offset * 0.85f, depth * offset))
        drawIntoCanvas {
            it.nativeCanvas
                .drawRoundRect(shifted.left, shifted.top, shifted.right, shifted.bottom, corner.x, corner.y, paint)
        }
    }
}

/** Copies of the face one pixel apart, from the back to the front, so that the sides look solid and rounded. */
private fun DrawScope.drawThickness(front: Rect, depth: Float, corner: CornerRadius, colors: TileColors) {
    val steps = ceil(depth).toInt().coerceAtLeast(1)
    val backDark = lerp(colors.side, Color.Black, 0.45f)
    val backLight = lerp(colors.side, Color.White, 0.12f)
    for (step in steps downTo 1) {
        val part = step.toFloat() / steps
        val color = if (part > BEVEL_PART) {
            lerp(backLight, backDark, (part - BEVEL_PART) / (1 - BEVEL_PART))
        } else {
            lerp(colors.bodyShade, colors.bevel, part / BEVEL_PART)
        }
        val rect = front.translate(Offset(depth * part, depth * part))
        drawRoundRect(color, rect.topLeft, rect.size, corner)
    }
    val back = front.translate(Offset(depth, depth))
    drawRoundRect(colors.edge.copy(alpha = 0.55f), back.topLeft, back.size, corner, style = Stroke(1f))
}

/** The polished face: lit from the top left, with a rounded rim. */
private fun DrawScope.drawFaceSurface(front: Rect, corner: CornerRadius, colors: TileColors) {
    drawRoundRect(
        Brush.linearGradient(
            0f to colors.body,
            0.55f to colors.body,
            1f to colors.bodyShade,
            start = front.topLeft,
            end = front.bottomRight
        ),
        front.topLeft,
        front.size,
        corner
    )
    val rim = front.width * 0.035f
    val inner = front.deflate(rim / 2)
    drawRoundRect(
        Brush.linearGradient(
            0f to Color.White.copy(alpha = 0.7f),
            0.45f to Color.Transparent,
            0.6f to Color.Transparent,
            1f to colors.bevel.copy(alpha = 0.85f),
            start = front.topLeft,
            end = front.bottomRight
        ),
        inner.topLeft,
        inner.size,
        CornerRadius((corner.x - rim / 2).coerceAtLeast(0f)),
        style = Stroke(rim)
    )
    drawRoundRect(
        colors.edge.copy(alpha = 0.5f),
        front.topLeft,
        front.size,
        corner,
        style = Stroke(maxOf(1f, front.width * 0.012f))
    )
}
