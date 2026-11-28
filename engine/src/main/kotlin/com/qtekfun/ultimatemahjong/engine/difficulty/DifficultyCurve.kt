// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

@file:Suppress("MagicNumber")

package com.qtekfun.ultimatemahjong.engine.difficulty

/** Everything the generator derives from a requested difficulty. */
data class DifficultyParams(
    val tileCount: Int,
    val maxLayers: Int,
    val similarity: Double,
    val distanceBias: Double,
    val heightBias: Double,
    val tokenSpread: Double,
    /** Whether procedural layouts may offset rows and peaks by half a tile. */
    val halfOffsets: Boolean,
    val candidates: Int,
    val playouts: Int,
    val targetScore: Double
)

/**
 * The single home of the calibration constants. Changing any of them changes generated levels, so it needs a new
 * generator version.
 */
object DifficultyCurve {
    /** Above this, no formula other than the target score still changes. Keeps the integer arithmetic in range. */
    private const val SATURATION = 1_000_000

    fun params(difficulty: Int, largeBoards: Boolean = false): DifficultyParams {
        require(difficulty >= 1) { "difficulty starts at 1: $difficulty" }
        val d = minOf(difficulty, SATURATION)
        return DifficultyParams(
            tileCount = tileCount(d, largeBoards),
            maxLayers = maxLayers(d, largeBoards),
            similarity = ((d - 10) / 40.0).coerceIn(0.0, 1.0),
            distanceBias = ((d - 5) / 30.0).coerceIn(0.0, 1.5),
            heightBias = 1.0,
            tokenSpread = (0.1 + d / 60.0).coerceIn(0.1, 0.9),
            halfOffsets = d >= 20,
            candidates = minOf(48, 4 + d / 4),
            playouts = minOf(256, 64 + 2 * d),
            // StrictMath gives the same bits on every device.
            targetScore = 4.0 * StrictMath.log(1.0 + difficulty / 5.0)
        )
    }

    private fun tileCount(d: Int, largeBoards: Boolean): Int =
        if (largeBoards && d >= 30) minOf(288, 144 + 8 * ((d - 30) / 2)) else minOf(144, 36 + 8 * (d - 1))

    private fun maxLayers(d: Int, largeBoards: Boolean): Int =
        if (largeBoards && d >= 60) minOf(7, 5 + (d - 60) / 30) else minOf(5, 1 + (d - 1) / 3)
}
