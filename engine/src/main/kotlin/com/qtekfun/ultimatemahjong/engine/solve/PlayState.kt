// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.solve

import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.engine.model.MatchClass
import com.qtekfun.ultimatemahjong.engine.rules.Topology

/**
 * A mutable position for the searches, with the set of free tiles kept up to date as tiles are removed and put back.
 * Nothing is allocated after construction.
 */
internal class PlayState(private val topology: Topology, faces: List<Face>) {
    val size = topology.size
    private val classOf = IntArray(size) { faces[it].matchClass.index }

    /** Tile indices of each match class, ascending. */
    val members: Array<IntArray> =
        Array(MatchClass.COUNT) { c -> (0 until size).filter { classOf[it] == c }.toIntArray() }

    /** For each tile, the tiles whose freedom depends on it: those it covers or touches at a side. */
    private val dependents: Array<IntArray> = buildDependents()

    private val present = BooleanArray(size)
    private val free = BooleanArray(size)

    /** Tiles of each class still on the board. */
    private val remainingInClass = IntArray(MatchClass.COUNT)

    var remaining = 0
        private set

    init {
        reset()
    }

    fun reset() {
        present.fill(true)
        remaining = size
        for (c in members.indices) remainingInClass[c] = members[c].size
        for (i in 0 until size) free[i] = computeFree(i)
    }

    fun isPresent(tile: Int): Boolean = present[tile]

    fun isFree(tile: Int): Boolean = free[tile]

    fun remainingIn(matchClass: Int): Int = remainingInClass[matchClass]

    fun remove(tile: Int) {
        present[tile] = false
        free[tile] = false
        remaining--
        remainingInClass[classOf[tile]]--
        for (other in dependents[tile]) free[other] = computeFree(other)
    }

    fun restore(tile: Int) {
        present[tile] = true
        remaining++
        remainingInClass[classOf[tile]]++
        free[tile] = computeFree(tile)
        for (other in dependents[tile]) free[other] = computeFree(other)
    }

    /** Whether removing this tile could open another one. */
    fun blocksSomething(tile: Int): Boolean {
        for (other in dependents[tile]) if (present[other]) return true
        return false
    }

    private fun computeFree(tile: Int): Boolean = present[tile] &&
        noneOf(topology.above(tile)) &&
        (noneOf(topology.left(tile)) || noneOf(topology.right(tile)))

    private fun noneOf(tiles: IntArray): Boolean {
        for (tile in tiles) if (present[tile]) return false
        return true
    }

    private fun buildDependents(): Array<IntArray> {
        val lists = Array(size) { sortedSetOf<Int>() }
        for (i in 0 until size) {
            for (j in topology.above(i)) lists[j].add(i)
            for (j in topology.left(i)) lists[j].add(i)
            for (j in topology.right(i)) lists[j].add(i)
        }
        return Array(size) { lists[it].toIntArray() }
    }
}
