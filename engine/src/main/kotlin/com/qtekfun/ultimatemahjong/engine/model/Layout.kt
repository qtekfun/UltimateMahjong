// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.model

/** A set of board slots. The index of a position is the identity of a tile slot everywhere in the engine. */
data class Layout(val positions: List<Position>) {
    val size: Int get() = positions.size
}

/** A deal: a layout with one face for every position. `faces[i]` lies on `layout.positions[i]`. */
data class Board(val layout: Layout, val faces: List<Face>) {
    init {
        require(faces.size == layout.size) { "${faces.size} faces for ${layout.size} positions" }
    }

    val size: Int get() = layout.size
}
