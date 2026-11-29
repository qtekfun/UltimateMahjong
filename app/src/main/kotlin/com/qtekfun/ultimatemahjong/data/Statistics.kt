// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.data

/** How many of the latest solved levels the chart shows. */
const val TREND_LENGTH = 100

/** The first difficulty of each band over which averages are taken; the last band has no end. */
// The numbers are the table itself.
@Suppress("MagicNumber")
private val BAND_STARTS = listOf(1, 11, 26, 51, 101)

/** A range of difficulties; [last] is null for the open band. */
data class DifficultyBand(val first: Int, val last: Int?)

/** What the solved levels of a band were like, on average. */
data class BandAverages(
    val band: DifficultyBand,
    val solved: Int,
    val activeMs: Long,
    val hints: Double,
    val undos: Double
)

/** A solved level: how difficult it was and when it was solved, in milliseconds since the epoch. */
data class SolvedPoint(val difficulty: Int, val solvedAt: Long)

/**
 * What the statistics screen shows besides the history (R-STAT-2). [played] counts every game in the history, solved or
 * given up. Only bands with a solved level appear in [bands]. [trend] has the latest solved levels, oldest first.
 */
data class Statistics(val played: Int, val solved: Int, val bands: List<BandAverages>, val trend: List<SolvedPoint>) {
    companion object {
        /** Sums up [records], in any order. Averages and the trend are of solved games with a known difficulty. */
        fun of(records: List<GameRecord>): Statistics {
            val won = records.filter { it.result == GameResult.Won }
            val rated = won.filter { it.difficulty != null }.sortedWith(compareBy({ it.endedAt }, { it.id }))
            return Statistics(
                played = records.size,
                solved = won.size,
                bands = bands(rated),
                trend = rated.takeLast(TREND_LENGTH).map { SolvedPoint(it.difficulty!!, it.endedAt) }
            )
        }

        private fun bands(rated: List<GameRecord>) = BAND_STARTS.mapIndexedNotNull { index, first ->
            val last = BAND_STARTS.getOrNull(index + 1)?.minus(1)
            val games = rated.filter { it.difficulty!! >= first && (last == null || it.difficulty <= last) }
            if (games.isEmpty()) {
                null
            } else {
                BandAverages(
                    band = DifficultyBand(first, last),
                    solved = games.size,
                    activeMs = games.sumOf { it.activeMs } / games.size,
                    hints = games.sumOf { it.hints }.toDouble() / games.size,
                    undos = games.sumOf { it.undos }.toDouble() / games.size
                )
            }
        }
    }
}
