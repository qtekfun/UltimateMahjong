// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

@file:Suppress("MagicNumber") // The coordinates of the drawings.

package com.qtekfun.ultimatemahjong.ui.board

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

/*
 * Any flower matches any flower and any season any season (design 5.1). Tiles that match look the same, so there is one
 * picture for the four flowers and one for the four seasons.
 */

/** The flower: a great red blossom on its leaves. */
internal fun DrawScope.flowerPicture(area: Rect, colors: TileColors) {
    val unit = area.width
    val heart = area.at(0.5f, 0.42f)
    leaf(area.at(0.5f, 0.62f), area.at(0.02f, 0.82f), unit * 0.22f, colors.green)
    leaf(area.at(0.5f, 0.62f), area.at(0.98f, 0.82f), unit * 0.22f, colors.green)
    drawLine(colors.green, heart, area.at(0.5f, 0.98f), unit * 0.08f)
    blossom(heart, unit * 0.46f, 5, colors.red, colors.gold)
    repeat(8) { drawCircle(colors.red, unit * 0.025f, around(heart, unit * 0.09f, it / 8f)) }
}

/** The season: a golden sun over blue water. */
internal fun DrawScope.seasonPicture(area: Rect, colors: TileColors) {
    val unit = area.width
    val sun = area.at(0.5f, 0.36f)
    rays(sun, unit * 0.31f, unit * 0.48f, 12, colors.gold)
    drawCircle(colors.gold, unit * 0.25f, sun)
    drawCircle(colors.red, unit * 0.25f, sun, style = Stroke(unit * 0.035f))
    listOf(0.74f, 0.86f, 0.98f).forEach { y ->
        listOf(0.04f, 0.5f).forEach { x ->
            drawArc(
                colors.blue,
                200f,
                140f,
                useCenter = false,
                topLeft = area.at(x, y - 0.04f),
                size = Size(unit * 0.46f, unit * 0.22f),
                style = Stroke(unit * 0.065f)
            )
        }
    }
}
