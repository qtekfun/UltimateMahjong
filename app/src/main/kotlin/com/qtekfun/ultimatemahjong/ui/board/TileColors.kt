// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.board

import androidx.compose.ui.graphics.Color

/** The colours of a tile theme (design §10.2). Dark and high-contrast themes arrive with Phase 9. */
data class TileColors(
    val body: Color,
    val side: Color,
    val edge: Color,
    val blue: Color,
    val green: Color,
    val red: Color,
    val ink: Color,
    /** Outline of the selected tile. */
    val selection: Color,
    /** Pulsing outline of a hinted pair. */
    val hint: Color
) {
    companion object {
        /** Ivory tiles with a green side. */
        val Classic = TileColors(
            body = Color(0xFFF6F0DE),
            side = Color(0xFF3F7D5C),
            edge = Color(0xFF6E6450),
            blue = Color(0xFF1F4E9C),
            green = Color(0xFF1E7A43),
            red = Color(0xFFB3261E),
            ink = Color(0xFF222222),
            selection = Color(0xFFF57C00),
            hint = Color(0xFF8E24AA)
        )
    }
}
