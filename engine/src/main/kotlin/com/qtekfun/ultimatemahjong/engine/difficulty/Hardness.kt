// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.difficulty

import com.qtekfun.ultimatemahjong.engine.model.Board
import com.qtekfun.ultimatemahjong.engine.rng.Pcg32
import com.qtekfun.ultimatemahjong.engine.rules.Topology
import com.qtekfun.ultimatemahjong.engine.solve.PlayoutEvaluator

private const val BASE_TILES = 36.0
private const val SIZE_WEIGHT = 0.5
private const val SIMILARITY_WEIGHT = 1.0
private const val SMOOTHING = 0.5

/** The measured hardness of a deal (design §6.1). */
data class Hardness(
    val score: Double,
    val successRate: Double,
    val meanBranching: Double,
    val wins: Int,
    val playouts: Int,
    /** Moves played in all the simulated games: the measure of the work done. */
    val steps: Long = 0
) {
    companion object {
        fun measure(
            board: Board,
            playouts: Int,
            similarity: Double,
            rng: Pcg32,
            topology: Topology = Topology(board.layout)
        ): Hardness {
            val stats = PlayoutEvaluator(board, topology).evaluate(playouts, rng)
            // Smoothed, so that a board never won still has a finite score.
            val successRate = (stats.wins + SMOOTHING) / (playouts + 1)
            val score = -log2(successRate) +
                SIZE_WEIGHT * log2(board.size / BASE_TILES) +
                SIMILARITY_WEIGHT * similarity
            return Hardness(score, successRate, stats.meanBranching, stats.wins, playouts, stats.steps)
        }

        // StrictMath gives the same bits on every device.
        private fun log2(value: Double): Double = StrictMath.log(value) / StrictMath.log(2.0)
    }
}
