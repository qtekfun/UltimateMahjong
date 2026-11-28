// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.model

import com.qtekfun.ultimatemahjong.engine.rng.SplitMix64

private const val WORD_BITS = Long.SIZE_BITS

private fun bit(index: Int): Long = 1L shl (index % WORD_BITS)

private fun checkIndex(index: Int, capacity: Int) {
    require(index in 0 until capacity) { "index $index out of range 0 until $capacity" }
}

/**
 * A mutable set of tile indices in `0 until capacity`, stored as a bitset. Iteration is always in ascending order.
 */
class TileSet private constructor(val capacity: Int, private val words: LongArray) : Iterable<Int> {
    constructor(capacity: Int) : this(capacity, LongArray(wordCount(capacity)))

    var size: Int = words.sumOf { it.countOneBits() }
        private set

    fun isEmpty(): Boolean = size == 0

    operator fun contains(index: Int): Boolean {
        checkIndex(index, capacity)
        return words[index / WORD_BITS] and bit(index) != 0L
    }

    /** Returns whether the set changed. */
    fun add(index: Int): Boolean {
        if (contains(index)) return false
        words[index / WORD_BITS] = words[index / WORD_BITS] or bit(index)
        size++
        return true
    }

    /** Returns whether the set changed. */
    fun remove(index: Int): Boolean {
        if (!contains(index)) return false
        words[index / WORD_BITS] = words[index / WORD_BITS] and bit(index).inv()
        size--
        return true
    }

    fun copy(): TileSet = TileSet(capacity, words.copyOf())

    /** A 64-bit hash that is the same on every platform and run. */
    fun hash64(): Long = words.fold(capacity.toLong()) { hash, word -> SplitMix64(hash xor word).next() }

    override fun iterator(): IntIterator = object : IntIterator() {
        private var wordIndex = 0
        private var pending = if (words.isEmpty()) 0L else words[0]

        override fun hasNext(): Boolean {
            while (pending == 0L && wordIndex < words.lastIndex) pending = words[++wordIndex]
            return pending != 0L
        }

        override fun nextInt(): Int {
            if (!hasNext()) throw NoSuchElementException()
            val index = wordIndex * WORD_BITS + pending.countTrailingZeroBits()
            pending = pending and (pending - 1)
            return index
        }
    }

    override fun equals(other: Any?): Boolean =
        other is TileSet && other.capacity == capacity && other.words.contentEquals(words)

    override fun hashCode(): Int = hash64().hashCode()

    override fun toString(): String = joinToString(prefix = "TileSet(", postfix = ")")

    companion object {
        /** All indices in `0 until capacity`. */
        fun full(capacity: Int): TileSet = TileSet(capacity).apply { for (i in 0 until capacity) add(i) }

        private fun wordCount(capacity: Int): Int {
            require(capacity >= 0) { "negative capacity: $capacity" }
            return (capacity + WORD_BITS - 1) / WORD_BITS
        }
    }
}
