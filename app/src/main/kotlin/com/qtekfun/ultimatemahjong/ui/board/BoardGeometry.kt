// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import com.qtekfun.ultimatemahjong.engine.model.Layout
import com.qtekfun.ultimatemahjong.engine.model.Position
import com.qtekfun.ultimatemahjong.engine.model.TileSet

/** Tile height over tile width. */
private const val ASPECT = 1.32f

/** Thickness of a tile, as a fraction of its width. Each layer is shifted up and left by this much. */
private const val DEPTH = 0.15f

/** Room left around the tiles, in tile widths, so that the halo of a tile at the edge is not cut off. */
private const val MARGIN = 0.12f

/**
 * Where each tile of a layout goes inside an area of [size] pixels (design §10.1), fitted and centred. One grid unit is
 * half a tile.
 */
class BoardGeometry(layout: Layout, size: Size) {
    private val positions = layout.positions

    /** Width of a tile front in pixels. */
    val tileWidth: Float
    val tileHeight: Float
    val depth: Float
    private val origin: Offset

    /**
     * Tile indices from back to front: by layer, then along the diagonal. A tile to the right of or below another is
     * drawn after it, also with half-tile offsets, so it covers the side faces that reach into it.
     */
    val drawOrder: List<Int> = positions.indices.sortedWith(
        compareBy({ positions[it].z }, { positions[it].x + positions[it].y }, { positions[it].y })
    )

    init {
        // The bounds in tile widths.
        val left = (positions.minOfOrNull { unitLeft(it) } ?: 0f) - MARGIN
        val top = (positions.minOfOrNull { unitTop(it) } ?: 0f) - MARGIN
        val width = (positions.maxOfOrNull { unitLeft(it) + 1 + DEPTH } ?: 1f) + MARGIN - left
        val height = (positions.maxOfOrNull { unitTop(it) + ASPECT + DEPTH } ?: 1f) + MARGIN - top
        tileWidth = minOf(size.width / width, size.height / height)
        tileHeight = tileWidth * ASPECT
        depth = tileWidth * DEPTH
        origin = Offset(
            (size.width - width * tileWidth) / 2 - left * tileWidth,
            (size.height - height * tileWidth) / 2 - top * tileWidth
        )
    }

    private fun unitLeft(position: Position) = position.x / 2f - position.z * DEPTH

    private fun unitTop(position: Position) = position.y / 2f * ASPECT - position.z * DEPTH

    /** The visible front of tile [index]. */
    fun front(index: Int): Rect {
        val position = positions[index]
        return Rect(
            Offset(origin.x + unitLeft(position) * tileWidth, origin.y + unitTop(position) * tileWidth),
            Size(tileWidth, tileHeight)
        )
    }

    /** The tile on top at [point]: the last one drawn whose front contains it. */
    fun hitTest(point: Offset, present: TileSet): Int? =
        drawOrder.lastOrNull { it in present && front(it).contains(point) }
}
