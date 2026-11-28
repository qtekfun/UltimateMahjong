// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.model

/**
 * A slot on the board. [x] and [y] are in half-tile units, [z] is the layer (0 = bottom). A tile at a position covers
 * the cells `x..x+1` by `y..y+1` of its layer.
 */
data class Position(val x: Int, val y: Int, val z: Int)
