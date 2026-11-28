// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.qtekfun.ultimatemahjong.engine.model.Face
import kotlin.math.ceil

/**
 * One picture per face at one tile size, so that a frame only copies bitmaps (R-NFR-3). Make a new cache when the size
 * or the theme changes.
 */
class TileBitmapCache(
    private val painter: TileFacePainter,
    private val colors: TileColors,
    private val frontSize: Size,
    private val depth: Float
) {
    private val bitmaps = arrayOfNulls<ImageBitmap>(Face.entries.size)

    /** The whole tile, front, sides and shadow, with the front at the top left corner. */
    operator fun get(face: Face): ImageBitmap =
        bitmaps[face.ordinal] ?: render(face).also { bitmaps[face.ordinal] = it }

    private fun render(face: Face): ImageBitmap {
        val width = ceil(frontSize.width + depth * SHADOW_REACH).toInt().coerceAtLeast(1)
        val height = ceil(frontSize.height + depth * SHADOW_REACH).toInt().coerceAtLeast(1)
        val bitmap = ImageBitmap(width, height)
        val front = Rect(Offset.Zero, frontSize)
        CanvasDrawScope().draw(
            Density(1f),
            LayoutDirection.Ltr,
            Canvas(bitmap),
            Size(width.toFloat(), height.toFloat())
        ) {
            drawTileBody(front, depth, colors)
            with(painter) { drawFace(face, front, colors) }
        }
        return bitmap
    }
}
