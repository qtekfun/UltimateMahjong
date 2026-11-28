// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.rules

import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.engine.model.TileSet

/** Two different tile indices, with [first] lower than [second]. */
data class TilePair(val first: Int, val second: Int) {
    init {
        require(first < second) { "pair must be ordered: $first, $second" }
    }

    companion object {
        fun of(a: Int, b: Int): TilePair = if (a < b) TilePair(a, b) else TilePair(b, a)
    }
}

/** All pairs of free tiles with matching faces, in lexicographic order. */
fun Topology.matchablePairs(faces: List<Face>, present: TileSet): List<TilePair> {
    val free = freeTiles(present)
    val pairs = mutableListOf<TilePair>()
    for (i in free.indices) {
        for (j in i + 1 until free.size) {
            if (faces[free[i]].matches(faces[free[j]])) pairs += TilePair(free[i], free[j])
        }
    }
    return pairs
}
