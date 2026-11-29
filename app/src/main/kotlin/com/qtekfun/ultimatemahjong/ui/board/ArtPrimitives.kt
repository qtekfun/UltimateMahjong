// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

@file:Suppress("MagicNumber")

package com.qtekfun.ultimatemahjong.ui.board

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.cos
import kotlin.math.sin

/** The point at fractions [x] and [y] of the rectangle. */
internal fun Rect.at(x: Float, y: Float) = Offset(left + width * x, top + height * y)

internal fun TileColors.of(ink: Ink) = when (ink) {
    Ink.Blue -> blue
    Ink.Green -> green
    Ink.Red -> red
}

internal fun DrawScope.stick(center: Offset, width: Float, height: Float, color: Color, joint: Color) {
    val topLeft = Offset(center.x - width / 2, center.y - height / 2)
    drawRoundRect(color, topLeft, Size(width, height), CornerRadius(width / 2))
    listOf(0.04f, 0.5f, 0.96f).forEach { at ->
        val y = topLeft.y + height * at
        drawLine(color, Offset(center.x - width * 0.68f, y), Offset(center.x + width * 0.68f, y), width * 0.26f)
    }
    val inner = Offset(center.x, topLeft.y + height * 0.14f)
    drawLine(joint, inner, Offset(center.x, topLeft.y + height * 0.4f), width * 0.18f)
    drawLine(
        joint,
        Offset(center.x, topLeft.y + height * 0.6f),
        Offset(center.x, topLeft.y + height * 0.86f),
        width * 0.18f
    )
}

internal fun DrawScope.leaf(from: Offset, to: Offset, bulge: Float, color: Color) {
    val middle = Offset((from.x + to.x) / 2, (from.y + to.y) / 2)
    val path = Path().apply {
        moveTo(from.x, from.y)
        quadraticTo(middle.x - bulge / 2, middle.y - bulge, to.x, to.y)
        quadraticTo(middle.x + bulge / 2, middle.y + bulge / 2, from.x, from.y)
        close()
    }
    drawPath(path, color)
}

/** The white dragon: a double blue frame. */
internal fun DrawScope.frame(area: Rect, colors: TileColors) {
    val outer = area.deflate(area.width * 0.08f)
    val inner = outer.deflate(area.width * 0.13f)
    listOf(outer to 0.09f, inner to 0.045f).forEach { (rect, stroke) ->
        drawRoundRect(
            colors.blue,
            rect.topLeft,
            rect.size,
            CornerRadius(area.width * 0.08f),
            style = Stroke(area.width * stroke)
        )
    }
}

/** [inks] are the colour of the petals and of the heart. */
internal fun DrawScope.petals(center: Offset, size: Float, count: Int, petal: Float, inks: Pair<Color, Color>) {
    repeat(count) {
        val angle = 2 * Math.PI * it / count - Math.PI / 2
        val offset = Offset(cos(angle).toFloat(), sin(angle).toFloat()) * (size * 0.62f)
        drawCircle(inks.first, petal, center + offset)
    }
    drawCircle(inks.second, size * 0.26f, center)
}

internal fun DrawScope.rays(center: Offset, from: Float, to: Float, count: Int, color: Color) {
    repeat(count) {
        val angle = 2 * Math.PI * it / count
        val direction = Offset(cos(angle).toFloat(), sin(angle).toFloat())
        drawLine(color, center + direction * from, center + direction * to, to * 0.14f)
    }
}
