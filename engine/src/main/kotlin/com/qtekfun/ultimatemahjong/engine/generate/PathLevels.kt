// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.generate

import com.qtekfun.ultimatemahjong.engine.difficulty.DifficultyCurve
import com.qtekfun.ultimatemahjong.engine.model.Layout
import com.qtekfun.ultimatemahjong.engine.rng.SplitMix64

/** "UMPATH" followed by two zero bytes. */
private const val PATH_SEED_BASE = 0x554D504154480000L
private const val CLASSIC_EVERY = 10

/** A level of the path: what to generate and which classic layout it uses, if any. */
data class PathLevel(val number: Int, val request: LevelRequest, val classicLayoutId: String?)

/** The endless path (design §6.5): the same on every install. Large boards never apply to it. */
object PathLevels {
    fun seed(number: Int): Long = SplitMix64(PATH_SEED_BASE xor number.toLong()).next()

    /** [classicLayouts] are the bundled layouts by id. */
    fun level(number: Int, classicLayouts: Map<String, Layout>): PathLevel {
        require(number >= 1) { "path levels start at 1: $number" }
        val seed = seed(number)
        val classic = if (number % CLASSIC_EVERY == 0) classicFor(number, seed, classicLayouts) else null
        val request = LevelRequest(seed = seed, difficulty = number, layout = classic?.let(classicLayouts::getValue))
        return PathLevel(number, request, classic)
    }

    private fun classicFor(difficulty: Int, seed: Long, layouts: Map<String, Layout>): String? {
        val limit = DifficultyCurve.params(difficulty).tileCount
        val fitting = layouts.filterValues { it.size <= limit }.keys.sorted()
        if (fitting.isEmpty()) return null
        return fitting[java.lang.Long.remainderUnsigned(seed, fitting.size.toLong()).toInt()]
    }
}
