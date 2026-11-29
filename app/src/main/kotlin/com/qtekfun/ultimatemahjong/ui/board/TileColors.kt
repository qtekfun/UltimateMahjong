// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

@file:Suppress("MagicNumber") // Palette values.

package com.qtekfun.ultimatemahjong.ui.board

import androidx.compose.ui.graphics.Color

/** The colours of a tile theme (design §10.2) and of the felt it lies on. */
data class TileColors(
    /** Top and bottom of the gradient of the face. */
    val body: Color,
    val bodyShade: Color,
    /** Thickness of the tile just under the face. */
    val bevel: Color,
    /** The back of the tile, seen furthest to the right and below. */
    val side: Color,
    val edge: Color,
    val blue: Color,
    val green: Color,
    val red: Color,
    val ink: Color,
    val gold: Color,
    /** Outline of the selected tile. */
    val selection: Color,
    /** Pulsing outline of a hinted pair. */
    val hint: Color,
    val feltCenter: Color,
    val feltEdge: Color,
    /** Index labels cannot be turned off (R-UI-2). */
    val forcedLabels: Boolean = false
) {
    companion object {
        /** Ivory tiles with a green back. */
        val Classic = TileColors(
            body = Color(0xFFFDF8EA),
            bodyShade = Color(0xFFF1E7CB),
            bevel = Color(0xFFCDB883),
            side = Color(0xFF17805A),
            edge = Color(0xFF4A3F28),
            blue = Color(0xFF15508F),
            green = Color(0xFF0D7142),
            red = Color(0xFFB4231B),
            ink = Color(0xFF1D1B17),
            gold = Color(0xFFD29408),
            selection = Color(0xFFFF9E00),
            hint = Color(0xFF7B1FA2),
            feltCenter = Color(0xFF1C6B52),
            feltEdge = Color(0xFF08291F)
        )

        /** Slate tiles with light artwork, for playing in the dark. */
        val Dark = TileColors(
            body = Color(0xFF3A4048),
            bodyShade = Color(0xFF2C3138),
            bevel = Color(0xFF1E2227),
            side = Color(0xFF7A6236),
            edge = Color(0xFF8A919B),
            blue = Color(0xFF8AB8FF),
            green = Color(0xFF7DDB9A),
            red = Color(0xFFFF8A80),
            ink = Color(0xFFF2EFE6),
            gold = Color(0xFFFFD166),
            selection = Color(0xFFFFB300),
            hint = Color(0xFFE08CFF),
            feltCenter = Color(0xFF14231F),
            feltEdge = Color(0xFF070C0B)
        )

        /** Black artwork and edges on white, with index labels. */
        val HighContrast = TileColors(
            body = Color(0xFFFFFFFF),
            bodyShade = Color(0xFFFFFFFF),
            bevel = Color(0xFFBDBDBD),
            side = Color(0xFF505050),
            edge = Color(0xFF000000),
            blue = Color(0xFF002F9E),
            green = Color(0xFF005C20),
            red = Color(0xFFA00000),
            ink = Color(0xFF000000),
            gold = Color(0xFF8A5A00),
            selection = Color(0xFFFF6D00),
            hint = Color(0xFFD500F9),
            feltCenter = Color(0xFF000000),
            feltEdge = Color(0xFF000000),
            forcedLabels = true
        )
    }
}

/** The three tile themes of R-UI-2. */
enum class TileTheme(val colors: TileColors) {
    Classic(TileColors.Classic),
    Dark(TileColors.Dark),
    HighContrast(TileColors.HighContrast)
}

/** How the board looks: the theme and the two accessibility options (R-UI-2, R-UI-3), both off by default. */
data class BoardStyle(
    val theme: TileTheme = TileTheme.Classic,
    val indexLabels: Boolean = false,
    val dimBlocked: Boolean = false
) {
    val colors: TileColors get() = theme.colors
    val labelled: Boolean get() = indexLabels || colors.forcedLabels
}
