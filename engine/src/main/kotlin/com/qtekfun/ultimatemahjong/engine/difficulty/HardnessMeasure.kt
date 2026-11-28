// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.difficulty

import com.qtekfun.ultimatemahjong.engine.model.Board
import com.qtekfun.ultimatemahjong.engine.rng.Pcg32
import com.qtekfun.ultimatemahjong.engine.rules.Topology

/** Measures how hard a deal is. The generator uses [PLAYOUT_HARDNESS]; tests substitute their own. */
fun interface HardnessMeasure {
    fun measure(board: Board, topology: Topology, playouts: Int, similarity: Double, rng: Pcg32): Hardness
}

val PLAYOUT_HARDNESS = HardnessMeasure { board, topology, playouts, similarity, rng ->
    Hardness.measure(board, playouts, similarity, rng, topology)
}
