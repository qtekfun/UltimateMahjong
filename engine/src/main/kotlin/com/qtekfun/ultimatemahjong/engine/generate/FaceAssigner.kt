// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.generate

import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.engine.model.MatchClass
import com.qtekfun.ultimatemahjong.engine.rng.Pcg32
import com.qtekfun.ultimatemahjong.engine.rng.shuffle
import com.qtekfun.ultimatemahjong.engine.rules.TilePair
import kotlin.math.abs
import kotlin.math.roundToInt

/** How faces are spread over a removal order (design §5.3, §5.4 and §6.4). */
data class FaceWeights(
    /** 0 picks faces that look different, 1 picks runs within a suit. */
    val similarity: Double,
    /** 0 puts the two pairs of a group next to each other in the order, 1 far apart. */
    val tokenSpread: Double
)

private const val TILES_PER_GROUP = 4

/** The faces of the two tiles of one removal step. */
private data class Token(val first: Face, val second: Face)

/** Gives every pair of a removal order two matching faces. */
object FaceAssigner {
    /**
     * The face of each tile index, for an [order] that clears indices `0 until 2 * order.size`. A board whose tile
     * count is not a multiple of four takes a single pair from its last group.
     */
    fun assign(order: List<TilePair>, weights: FaceWeights, rng: Pcg32): List<Face> {
        val steps = order.size
        val groupCount = (steps * 2 + TILES_PER_GROUP - 1) / TILES_PER_GROUP
        val groups = FaceGroups.choose(groupCount, weights.similarity, rng.fork("groups"))
        val tokens = groups.mapIndexed { index, group ->
            val pair = tokensOf(group, rng)
            if (index == groups.lastIndex && steps % 2 != 0) pair.take(1) else pair
        }.toMutableList()
        rng.shuffle(tokens)
        val placed = place(tokens, steps, weights.tokenSpread, rng)

        val faces = arrayOfNulls<Face>(steps * 2)
        order.forEachIndexed { step, pair ->
            val token = placed[step]
            // Flowers and seasons differ within a token, so which tile gets which is random.
            val swap = token.first != token.second && rng.nextInt(2) == 1
            faces[pair.first] = if (swap) token.second else token.first
            faces[pair.second] = if (swap) token.first else token.second
        }
        return faces.map { requireNotNull(it) { "the order does not cover every tile" } }
    }

    private fun tokensOf(group: MatchClass, rng: Pcg32): List<Token> {
        val faces = Face.entries.filter { it.matchClass == group }.toMutableList()
        if (faces.size == 1) return List(2) { Token(faces[0], faces[0]) }
        rng.shuffle(faces)
        return faces.chunked(2) { Token(it[0], it[1]) }
    }

    /**
     * The first token of each group takes the earliest free step; the second one the free step closest to a point
     * `tokenSpread` further on, the lower one on ties.
     */
    private fun place(groups: List<List<Token>>, steps: Int, tokenSpread: Double, rng: Pcg32): List<Token> {
        val placed = arrayOfNulls<Token>(steps)
        var earliest = 0
        groups.forEach { tokens ->
            while (placed[earliest] != null) earliest++
            val start = earliest
            placed[start] = tokens.first()
            tokens.getOrNull(1)?.let { second ->
                val target = start + (tokenSpread * steps * rng.nextDouble()).roundToInt()
                val best = closestFree(placed, target)
                placed[best] = second
            }
        }
        return placed.map { requireNotNull(it) }
    }

    private fun closestFree(placed: Array<Token?>, target: Int): Int =
        placed.indices.filter { placed[it] == null }.minBy { abs(it - target) }
}
