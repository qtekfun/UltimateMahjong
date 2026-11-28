// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.generate

import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.engine.model.MatchClass
import com.qtekfun.ultimatemahjong.engine.rng.Pcg32

private const val SUIT_SIZE = 9
private const val SUITS = 3

/** Chooses which face groups a board uses (design §5.3). A group is identified by its match class. */
object FaceGroups {
    /**
     * The groups in the order that keeps them most distinct: one from each of dots, bamboo, characters, winds,
     * dragons, flowers and seasons, then the next of each.
     */
    private val roundRobin: List<MatchClass> = run {
        fun classes(vararg faces: Face) = faces.map { it.matchClass }
        val families = listOf(
            Face.entries.subList(Face.D1.ordinal, Face.D9.ordinal + 1).map { it.matchClass },
            Face.entries.subList(Face.B1.ordinal, Face.B9.ordinal + 1).map { it.matchClass },
            Face.entries.subList(Face.C1.ordinal, Face.C9.ordinal + 1).map { it.matchClass },
            classes(Face.WE, Face.WS, Face.WW, Face.WN),
            classes(Face.DR, Face.DG, Face.DW),
            listOf(MatchClass.FLOWER),
            listOf(MatchClass.SEASON)
        )
        (0 until SUIT_SIZE).flatMap { rank -> families.mapNotNull { it.getOrNull(rank) } }
    }

    /**
     * [count] groups. The higher [similarity] (0 to 1), the more often the next group is the neighbouring number of
     * the same suit. Beyond 36 groups the choice starts over, as with a second tile set.
     */
    fun choose(count: Int, similarity: Double, rng: Pcg32): List<MatchClass> {
        val chosen = ArrayList<MatchClass>(count)
        val used = BooleanArray(MatchClass.COUNT)
        var previous: MatchClass? = null
        while (chosen.size < count) {
            if (used.all { it }) used.fill(false)
            // The draw happens for every pick, so that similarity does not shift later random numbers.
            val wantsNeighbour = rng.nextDouble() < similarity
            val neighbour = if (wantsNeighbour) previous?.let { neighbourOf(it, used) } else null
            val next = neighbour ?: roundRobin.first { !used[it.index] }
            used[next.index] = true
            chosen += next
            previous = next
        }
        return chosen
    }

    /** The unused group one number up, else one number down, within a numbered suit. */
    private fun neighbourOf(group: MatchClass, used: BooleanArray): MatchClass? {
        if (group.index >= SUITS * SUIT_SIZE) return null
        val suit = group.index / SUIT_SIZE
        return listOf(group.index + 1, group.index - 1)
            .firstOrNull { it in suit * SUIT_SIZE until (suit + 1) * SUIT_SIZE && !used[it] }
            ?.let { MatchClass(it) }
    }
}
