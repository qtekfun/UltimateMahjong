// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

@file:Suppress("MagicNumber")
// Shift distances and widths are part of the published algorithms: naming each one would hide them.

package com.qtekfun.ultimatemahjong.engine.rng

private const val MULTIPLIER = 6364136223846793005L

/** Sequence used when only a seed is given. Changing it changes every generated level. */
private const val DEFAULT_SEQUENCE = 54L

private const val DOUBLE_UNIT = 1.0 / (1L shl 53)

/**
 * PCG-XSH-RR 64/32 (O'Neill), the only random source of the engine (design §4). Equal seeds give equal streams on
 * every platform.
 */
class Pcg32(seed: Long, sequence: Long = DEFAULT_SEQUENCE) {
    private val increment = (sequence shl 1) or 1L
    private var state = 0L

    init {
        nextInt()
        state += seed
        nextInt()
    }

    /** The next 32 random bits. */
    fun nextInt(): Int {
        val old = state
        state = old * MULTIPLIER + increment
        val shifted = (((old ushr 18) xor old) ushr 27).toInt()
        return Integer.rotateRight(shifted, (old ushr 59).toInt())
    }

    /** A uniform value in `0 until bound`, without modulo bias. */
    fun nextInt(bound: Int): Int {
        require(bound > 0) { "bound must be positive: $bound" }
        // Values below the threshold would make the low results more likely, so they are drawn again.
        val threshold = Integer.remainderUnsigned(-bound, bound)
        while (true) {
            val value = nextInt()
            if (Integer.compareUnsigned(value, threshold) >= 0) return Integer.remainderUnsigned(value, bound)
        }
    }

    /** A uniform value in `[0, 1)` with 53 random bits. */
    fun nextDouble(): Double {
        val high = (nextInt() ushr 5).toLong()
        val low = (nextInt() ushr 6).toLong()
        return ((high shl 26) or low) * DOUBLE_UNIT
    }

    /**
     * An index below [count] chosen with probability proportional to its weight. Weights must be finite and not
     * negative, with a positive sum.
     */
    fun nextWeighted(weights: DoubleArray, count: Int = weights.size): Int {
        require(count in 0..weights.size) { "count out of range: $count" }
        var total = 0.0
        for (i in 0 until count) {
            require(weights[i] >= 0.0 && weights[i].isFinite()) { "invalid weight at $i: ${weights[i]}" }
            total += weights[i]
        }
        require(total > 0.0 && total.isFinite()) { "weights must have a positive finite sum" }

        var remaining = nextDouble() * total
        var chosen = 0
        for (i in 0 until count) {
            if (weights[i] > 0.0) {
                // Remembered so that rounding in the last subtraction cannot select a zero weight.
                chosen = i
                remaining -= weights[i]
                if (remaining < 0.0) break
            }
        }
        return chosen
    }

    /**
     * An independent stream named [label], derived from the current state without advancing it. Forking keeps one
     * generation step from shifting the random numbers of another.
     */
    fun fork(label: String): Pcg32 {
        val derivation = SplitMix64(state xor fnv1a64(label))
        return Pcg32(seed = derivation.next(), sequence = derivation.next())
    }
}
