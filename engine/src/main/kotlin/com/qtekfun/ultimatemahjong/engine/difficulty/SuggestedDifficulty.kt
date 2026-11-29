// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.difficulty

/** How many free games the suggestion looks at. */
const val SUGGESTION_GAMES = 10

private const val WITHOUT_HISTORY = 5
private const val FEW_UNDOS = 2
private const val LARGEST_STEP = 3

/** A free game that ended solved or with no pair left, as far as the suggestion cares. */
data class FreeOutcome(val difficulty: Int, val solved: Boolean, val hints: Int, val undos: Int)

/**
 * The difficulty suggested for free mode (design §9.3). [latest] holds the free games that ended solved or with no pair
 * left, the latest first; only [SUGGESTION_GAMES] of them count. [pathLevel] is the current level of the path, or null
 * if the path was not started.
 *
 * The start is the median difficulty of those games, rounded down when two share the middle; without games it is the
 * path level. A game solved with no hint and at most two undos adds one, a lost game takes one away, and the sum moves
 * the suggestion by at most three.
 */
fun suggestedDifficulty(latest: List<FreeOutcome>, pathLevel: Int?): Int {
    val games = latest.take(SUGGESTION_GAMES)
    val base = median(games.map { it.difficulty }) ?: pathLevel ?: WITHOUT_HISTORY
    val adjustment = games.sumOf(::step).coerceIn(-LARGEST_STEP, LARGEST_STEP)
    return (base + adjustment).coerceAtLeast(1)
}

private fun step(game: FreeOutcome) = when {
    !game.solved -> -1
    game.hints == 0 && game.undos <= FEW_UNDOS -> 1
    else -> 0
}

private fun median(values: List<Int>): Int? {
    if (values.isEmpty()) return null
    val sorted = values.sorted()
    // The same element twice for an odd count.
    val lower = sorted[(sorted.size - 1) / 2]
    val upper = sorted[sorted.size / 2]
    return lower + (upper - lower) / 2
}
