// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.rng

/** Fisher-Yates shuffle. Part of the generator's output: do not change the order of the draws. */
fun <T> Pcg32.shuffle(items: MutableList<T>) {
    for (i in items.lastIndex downTo 1) {
        val j = nextInt(i + 1)
        val moved = items[i]
        items[i] = items[j]
        items[j] = moved
    }
}
