// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.layout

import com.qtekfun.ultimatemahjong.engine.model.Layout
import com.qtekfun.ultimatemahjong.engine.model.Position
import com.qtekfun.ultimatemahjong.engine.rules.overlapsInPlan

/** Why a layout cannot be used. Indices refer to `layout.positions`. */
sealed interface LayoutProblem {
    data class BadTileCount(val count: Int) : LayoutProblem

    data class OutOfRange(val index: Int) : LayoutProblem

    data class DuplicatePosition(val first: Int, val second: Int) : LayoutProblem

    data class SameLayerOverlap(val first: Int, val second: Int) : LayoutProblem

    /** A raised tile with nothing under it. */
    data class Unsupported(val index: Int) : LayoutProblem
}

private const val MAX_COORDINATE = 255
private const val MAX_LAYER = 15

object LayoutValidation {
    const val MIN_TILES = 2
    const val MAX_TILES = 576
    val X_Y_RANGE = 0..MAX_COORDINATE
    val Z_RANGE = 0..MAX_LAYER

    /**
     * The first problem of [layout], or null if it is valid (design §5.5). [requireSupport] applies to procedural
     * layouts only: imported ones may have floating tiles.
     */
    fun check(layout: Layout, requireSupport: Boolean): LayoutProblem? =
        checkCountAndRange(layout) ?: checkCollisions(layout) ?: if (requireSupport) checkSupport(layout) else null

    private fun checkCountAndRange(layout: Layout): LayoutProblem? {
        if (layout.size !in MIN_TILES..MAX_TILES || layout.size % 2 != 0) {
            return LayoutProblem.BadTileCount(layout.size)
        }
        val outside = layout.positions.indexOfFirst { !inRange(it) }
        return if (outside >= 0) LayoutProblem.OutOfRange(outside) else null
    }

    private fun inRange(position: Position) =
        position.x in X_Y_RANGE && position.y in X_Y_RANGE && position.z in Z_RANGE

    private fun checkCollisions(layout: Layout): LayoutProblem? = layout.positions.indices.firstNotNullOfOrNull { j ->
        (0 until j).firstNotNullOfOrNull { i -> collision(layout.positions, i, j) }
    }

    private fun collision(positions: List<Position>, i: Int, j: Int): LayoutProblem? = when {
        positions[i] == positions[j] -> LayoutProblem.DuplicatePosition(i, j)

        positions[i].z == positions[j].z && positions[i].overlapsInPlan(positions[j]) ->
            LayoutProblem.SameLayerOverlap(i, j)

        else -> null
    }

    private fun checkSupport(layout: Layout): LayoutProblem? {
        val index = layout.positions.indexOfFirst { tile ->
            tile.z > 0 && layout.positions.none { it.z == tile.z - 1 && it.overlapsInPlan(tile) }
        }
        return if (index >= 0) LayoutProblem.Unsupported(index) else null
    }
}
