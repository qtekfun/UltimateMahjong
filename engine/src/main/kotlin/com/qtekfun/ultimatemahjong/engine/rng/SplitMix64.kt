// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

@file:Suppress("MagicNumber")
// Shift distances and widths are part of the published algorithms: naming each one would hide them.

package com.qtekfun.ultimatemahjong.engine.rng

private const val GOLDEN_GAMMA = -0x61c8864680b583ebL // 0x9E3779B97F4A7C15
private const val FIRST_MULTIPLIER = -0x40a7b892e31b1a47L // 0xBF58476D1CE4E5B9
private const val SECOND_MULTIPLIER = -0x6b2fb644ecceee15L // 0x94D049BB133111EB

/** SplitMix64 (Steele, Lea and Flood). Used to derive seeds from seeds. */
class SplitMix64(seed: Long) {
    private var state = seed

    fun next(): Long {
        state += GOLDEN_GAMMA
        var z = state
        z = (z xor (z ushr 30)) * FIRST_MULTIPLIER
        z = (z xor (z ushr 27)) * SECOND_MULTIPLIER
        return z xor (z ushr 31)
    }
}
