// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.rules

import com.qtekfun.ultimatemahjong.engine.model.Layout
import com.qtekfun.ultimatemahjong.engine.model.Position
import com.qtekfun.ultimatemahjong.engine.model.TileSet
import kotlin.math.abs

/** Whether tiles at these positions share any cell when seen from above (design §3.1). */
fun Position.overlapsInPlan(other: Position): Boolean = abs(x - other.x) < 2 && abs(y - other.y) < 2

/**
 * The neighbours that decide whether each tile of a layout is free (design §3.2), computed once per layout. The
 * returned arrays are shared for speed and must not be modified.
 */
class Topology(val layout: Layout) {
    val size: Int = layout.size

    private val above = neighbours { tile, other -> other.z > tile.z && tile.overlapsInPlan(other) }
    private val left = neighbours { tile, other -> beside(tile, other, dx = -2) }
    private val right = neighbours { tile, other -> beside(tile, other, dx = 2) }

    /** Tiles on any higher layer that cover part of tile [index]. */
    fun above(index: Int): IntArray = above[index]

    /** Tiles touching the left side of tile [index]. */
    fun left(index: Int): IntArray = left[index]

    /** Tiles touching the right side of tile [index]. */
    fun right(index: Int): IntArray = right[index]

    /** A tile is free when it is on the board, nothing covers it and its left or its right side is open. */
    fun isFree(index: Int, present: TileSet): Boolean = index in present &&
        none(above[index], present) &&
        (none(left[index], present) || none(right[index], present))

    /** The free tiles in ascending order. */
    fun freeTiles(present: TileSet): List<Int> = present.filter { isFree(it, present) }

    private fun none(indices: IntArray, present: TileSet): Boolean {
        for (index in indices) if (index in present) return false
        return true
    }

    private fun beside(tile: Position, other: Position, dx: Int): Boolean =
        other.z == tile.z && other.x == tile.x + dx && abs(other.y - tile.y) < 2

    private inline fun neighbours(isNeighbour: (Position, Position) -> Boolean): Array<IntArray> = Array(size) { i ->
        val tile = layout.positions[i]
        (0 until size).filter { j -> j != i && isNeighbour(tile, layout.positions[j]) }.toIntArray()
    }
}
