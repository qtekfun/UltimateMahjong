// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.generate

import com.qtekfun.ultimatemahjong.engine.model.Position
import com.qtekfun.ultimatemahjong.engine.model.TileSet
import com.qtekfun.ultimatemahjong.engine.rng.Pcg32
import com.qtekfun.ultimatemahjong.engine.rules.TilePair
import com.qtekfun.ultimatemahjong.engine.rules.Topology
import kotlin.math.abs
import kotlin.math.max

/** How pairs are preferred while building an order (design §5.2 and §6.4). */
data class RemovalWeights(
    /** Positive values put matching tiles further apart. */
    val distanceBias: Double,
    /** Positive values take high tiles first. */
    val heightBias: Double
)

private const val MAX_ATTEMPTS = 200

/** One layer counts as this many half-tile units of distance. */
private const val LAYER_DISTANCE = 4

/**
 * Plays an empty layout from full to bare, choosing a legal pair at each step. Giving each pair of the resulting order
 * matching faces makes a deal that is solved by playing the same order (design §5.2).
 */
class RemovalOrderBuilder(private val topology: Topology, weights: RemovalWeights) {
    private val size = topology.size

    /** The weight of every pair of positions; it does not depend on the state of the board. */
    private val pairWeight = weightTable(topology.layout.positions, weights)

    /** The order, or null if every attempt ran into a dead end. */
    fun build(rng: Pcg32): List<TilePair>? {
        repeat(MAX_ATTEMPTS) {
            val order = attempt(rng)
            if (order != null) return order
        }
        return null
    }

    private fun attempt(rng: Pcg32): List<TilePair>? {
        val remaining = TileSet.full(size)
        val order = ArrayList<TilePair>(size / 2)
        while (!remaining.isEmpty()) {
            val free = topology.freeTiles(remaining)
            if (free.size < 2) return null
            val pair = choosePair(free, rng)
            remaining.remove(pair.first)
            remaining.remove(pair.second)
            order += pair
        }
        return order
    }

    private fun choosePair(free: List<Int>, rng: Pcg32): TilePair {
        // All unordered pairs of free tiles, in lexicographic order.
        val pairs = ArrayList<TilePair>(free.size * (free.size - 1) / 2)
        for (i in free.indices) {
            for (j in i + 1 until free.size) pairs += TilePair(free[i], free[j])
        }
        val weights = DoubleArray(pairs.size) { pairWeight[pairs[it].first * size + pairs[it].second] }
        return pairs[rng.nextWeighted(weights)]
    }

    private fun weightTable(positions: List<Position>, weights: RemovalWeights): DoubleArray {
        val maxDistance = max(
            1,
            positions.extent { it.x } + positions.extent { it.y } + LAYER_DISTANCE * positions.extent { it.z }
        )
        val maxZ = positions.maxOfOrNull { it.z } ?: 0
        return DoubleArray(size * size) { index ->
            val a = positions[index / size]
            val b = positions[index % size]
            val distance = abs(a.x - b.x) + abs(a.y - b.y) + LAYER_DISTANCE * abs(a.z - b.z)
            val height = if (maxZ == 0) 0.0 else (a.z + b.z) / (2.0 * maxZ)
            // StrictMath gives the same bits on every device; kotlin.math.exp may not.
            StrictMath.exp(weights.distanceBias * distance / maxDistance + weights.heightBias * height)
        }
    }

    private inline fun List<Position>.extent(coordinate: (Position) -> Int): Int =
        if (isEmpty()) 0 else maxOf(coordinate) - minOf(coordinate)
}
