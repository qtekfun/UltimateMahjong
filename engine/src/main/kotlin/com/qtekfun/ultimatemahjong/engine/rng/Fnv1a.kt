// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

@file:Suppress("MagicNumber")
// Shift distances and widths are part of the published algorithms: naming each one would hide them.

package com.qtekfun.ultimatemahjong.engine.rng

private const val OFFSET_BASIS = -0x340d631b7bdddcdbL // 0xCBF29CE484222325
private const val PRIME = 0x100000001b3L

/** 64-bit FNV-1a hash of the UTF-8 bytes of [text]. Stable across platforms, unlike `String.hashCode`-based schemes. */
fun fnv1a64(text: String): Long = text.encodeToByteArray().fold(OFFSET_BASIS) { hash, byte ->
    (hash xor (byte.toLong() and 0xff)) * PRIME
}
