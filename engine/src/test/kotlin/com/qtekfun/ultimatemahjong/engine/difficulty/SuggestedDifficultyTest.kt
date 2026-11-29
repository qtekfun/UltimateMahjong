// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.difficulty

import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

private data class Case(val name: String, val games: List<FreeOutcome>, val pathLevel: Int?, val suggested: Int)

/** Solved with no help. */
private fun clean(d: Int) = FreeOutcome(d, solved = true, hints = 0, undos = 0)

/** Solved with a hint. */
private fun helped(d: Int) = FreeOutcome(d, solved = true, hints = 1, undos = 0)

private fun lost(d: Int) = FreeOutcome(d, solved = false, hints = 0, undos = 0)

private fun times(n: Int, game: FreeOutcome) = List(n) { game }

// covers R-STAT-4
class SuggestedDifficultyTest {
    private val cases = listOf(
        Case("nothing at all", emptyList(), null, 5),
        Case("no free games: the path level", emptyList(), 23, 23),
        Case("the path level is not used once there are games", listOf(helped(8)), 40, 8),
        Case("one clean win", listOf(clean(8)), null, 9),
        Case("two undos are still clean", listOf(FreeOutcome(8, true, 0, 2)), null, 9),
        Case("three undos are not", listOf(FreeOutcome(8, true, 0, 3)), null, 8),
        Case("a hint is not clean", listOf(helped(8)), null, 8),
        Case("a lost game", listOf(lost(8)), null, 7),
        Case("a lost game with hints and undos still takes one", listOf(FreeOutcome(8, false, 4, 9)), null, 7),
        Case("up by three at most", times(10, clean(20)), null, 23),
        Case("down by three at most", times(10, lost(20)), null, 17),
        Case("wins and losses cancel out", listOf(clean(10), lost(10)), null, 10),
        Case("never below one", times(5, lost(1)), null, 1),
        Case("never below one from two", times(5, lost(2)), null, 1),
        Case("median of an odd count", listOf(helped(30), helped(5), helped(12)), null, 12),
        Case("median of an even count", listOf(helped(10), helped(20)), null, 15),
        Case("an even median rounds down", listOf(helped(3), helped(9), helped(4), helped(50)), null, 6),
        Case("the median does not overflow", times(2, helped(Int.MAX_VALUE - 5)), null, Int.MAX_VALUE - 5),
        Case("only the latest ten count", times(10, helped(7)) + times(20, clean(90)), null, 7),
        Case("the tenth still counts", times(9, helped(7)) + clean(7), null, 8)
    )

    @Test
    fun `the suggestion follows the table`() {
        cases.forEach {
            withClue(it.name) { suggestedDifficulty(it.games, it.pathLevel) shouldBe it.suggested }
        }
    }
}
