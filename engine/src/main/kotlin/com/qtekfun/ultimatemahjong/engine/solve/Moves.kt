// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.solve

import com.qtekfun.ultimatemahjong.engine.model.MatchClass

private const val SHIFT = 16
private const val PAIR = 2
private const val FULL_GROUP = 4
private const val MASK = (1 shl SHIFT) - 1

/** A pair of tiles packed into an Int, to keep the search loops free of allocations. */
internal fun move(first: Int, second: Int): Int = (first shl SHIFT) or second

internal fun firstOf(move: Int): Int = move ushr SHIFT

internal fun secondOf(move: Int): Int = move and MASK

/** The largest number of matchable pairs this board can ever show: the size a move buffer needs. */
internal fun PlayState.maxMoves(): Int = members.sumOf { it.size * (it.size - 1) / 2 }

/**
 * A move that can never lose (design §6.2): the last two tiles of a class, or two of the last four when all four are
 * free. Returns -1 if there is none.
 */
internal fun PlayState.safeMove(): Int {
    for (matchClass in 0 until MatchClass.COUNT) {
        val left = remainingIn(matchClass)
        if (left == PAIR || left == FULL_GROUP) {
            val move = safeMoveIn(matchClass, left)
            if (move >= 0) return move
        }
    }
    return -1
}

private fun PlayState.safeMoveIn(matchClass: Int, left: Int): Int {
    var first = -1
    var second = -1
    var freeCount = 0
    for (tile in members[matchClass]) {
        if (isFree(tile)) {
            freeCount++
            if (first < 0) {
                first = tile
            } else if (second < 0) {
                second = tile
            }
        }
    }
    return if (freeCount == left) move(first, second) else -1
}

/** Writes every matchable pair into [buffer], by class and then by tile index, and returns how many there are. */
internal fun PlayState.matchableMoves(buffer: IntArray): Int {
    var count = 0
    for (tiles in members) {
        for (i in tiles.indices) {
            if (isFree(tiles[i])) count = addPartners(tiles, i, buffer, count)
        }
    }
    return count
}

private fun PlayState.addPartners(tiles: IntArray, first: Int, buffer: IntArray, count: Int): Int {
    var next = count
    for (j in first + 1 until tiles.size) {
        if (isFree(tiles[j])) buffer[next++] = move(tiles[first], tiles[j])
    }
    return next
}
