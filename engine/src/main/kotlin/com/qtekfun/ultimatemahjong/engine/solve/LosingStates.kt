// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.solve

private const val MAX_LOAD_PERCENT = 75
private const val PERCENT = 100

/**
 * A fixed-size set of state hashes with open addressing. When it is full it stops learning, which only costs repeated
 * work. Zero marks an empty slot, so a zero hash is stored as one.
 */
internal class LosingStates(capacityLog2: Int) {
    private val slots = LongArray(1 shl capacityLog2)
    private val mask = slots.size - 1
    private val limit = (slots.size.toLong() * MAX_LOAD_PERCENT / PERCENT).toInt()
    var size = 0
        private set

    operator fun contains(hash: Long): Boolean = slots[slotOf(key(hash))] != 0L

    fun add(hash: Long) {
        val key = key(hash)
        val slot = slotOf(key)
        if (slots[slot] == 0L && size < limit) {
            slots[slot] = key
            size++
        }
    }

    private fun key(hash: Long) = if (hash == 0L) 1L else hash

    /** The slot holding [key], or the empty slot where it would go. */
    private fun slotOf(key: Long): Int {
        var slot = key.toInt() and mask
        while (slots[slot] != 0L && slots[slot] != key) slot = (slot + 1) and mask
        return slot
    }
}
