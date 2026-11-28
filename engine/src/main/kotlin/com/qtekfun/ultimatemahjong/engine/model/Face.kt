// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.model

/** Faces that can be paired with each other share a match class (design §3.3). [index] runs from 0 to 35. */
@JvmInline
value class MatchClass(val index: Int) {
    companion object {
        /** 34 suit and honour faces, then flowers and seasons. */
        const val COUNT = 36
        val FLOWER = MatchClass(34)
        val SEASON = MatchClass(35)
    }
}

/**
 * The 42 tile faces. The names are the canonical ids used in level files. The declaration order is part of the
 * generator's output: do not reorder.
 */
enum class Face {
    D1,
    D2,
    D3,
    D4,
    D5,
    D6,
    D7,
    D8,
    D9,
    B1,
    B2,
    B3,
    B4,
    B5,
    B6,
    B7,
    B8,
    B9,
    C1,
    C2,
    C3,
    C4,
    C5,
    C6,
    C7,
    C8,
    C9,
    WE,
    WS,
    WW,
    WN,
    DR,
    DG,
    DW,
    F1,
    F2,
    F3,
    F4,
    S1,
    S2,
    S3,
    S4
    ;

    val id: String get() = name

    val isFlower: Boolean get() = this in F1..F4

    val isSeason: Boolean get() = this in S1..S4

    val matchClass: MatchClass
        get() = when {
            isFlower -> MatchClass.FLOWER
            isSeason -> MatchClass.SEASON
            else -> MatchClass(ordinal)
        }

    /** Whether two different tiles with these faces form a pair. */
    fun matches(other: Face): Boolean = matchClass == other.matchClass

    companion object {
        private val byId = entries.associateBy { it.id }

        fun fromId(id: String): Face? = byId[id]
    }
}
