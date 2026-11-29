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
import androidx.compose.ui.graphics.lerp
import kotlin.math.cos
import kotlin.math.sin

/** The point at fractions [x] and [y] of the rectangle. */
internal fun Rect.at(x: Float, y: Float) = Offset(left + width * x, top + height * y)

internal fun TileColors.of(ink: Ink) = when (ink) {
    Ink.Blue -> blue
    Ink.Green -> green
    Ink.Red -> red
}

/** The point [distance] away from [center] at [turn] full turns, starting at twelve o'clock. */
internal fun around(center: Offset, distance: Float, turn: Float): Offset {
    val angle = 2 * Math.PI * turn - Math.PI / 2
    return center + Offset(cos(angle).toFloat(), sin(angle).toFloat()) * distance
}

/** A carved coin: a ring of [color] with a ring of beads and a heart of [heart]. */
internal fun DrawScope.coin(center: Offset, radius: Float, color: Color, heart: Color, face: Color) {
    drawCircle(color, radius, center)
    drawCircle(face, radius * 0.7f, center)
    val beads = 8
    repeat(beads) { drawCircle(color, radius * 0.13f, around(center, radius * 0.5f, it / beads.toFloat())) }
    drawCircle(heart, radius * 0.3f, center)
    drawCircle(face.copy(alpha = 0.8f), radius * 0.09f, center)
    // Light on the upper left of the rim.
    drawArc(
        Color.White.copy(alpha = 0.45f),
        180f,
        100f,
        useCenter = false,
        topLeft = center - Offset(radius * 0.84f, radius * 0.84f),
        size = Size(radius * 1.68f, radius * 1.68f),
        style = Stroke(radius * 0.1f)
    )
}

private const val MEDALLION_BEADS = 14

/** D1: one great coin of three rings. */
internal fun DrawScope.medallion(center: Offset, radius: Float, colors: TileColors) {
    drawCircle(colors.green, radius * 1.08f, center)
    drawCircle(colors.body, radius * 0.92f, center)
    repeat(MEDALLION_BEADS) {
        drawCircle(colors.blue, radius * 0.11f, around(center, radius * 0.74f, it / MEDALLION_BEADS.toFloat()))
    }
    coin(center, radius * 0.56f, colors.red, colors.green, colors.body)
}

/** A length of bamboo: two joints of cane with waisted sides, bands at the nodes and a line of light. */
internal fun DrawScope.stick(center: Offset, width: Float, height: Float, color: Color) {
    val top = center.y - height / 2
    val half = width / 2
    val band = maxOf(height * 0.1f, width * 0.22f)
    listOf(top, center.y).forEach { from ->
        val to = from + height / 2
        val path = Path().apply {
            moveTo(center.x - half, from)
            quadraticTo(center.x - half * 0.45f, (from + to) / 2, center.x - half, to)
            lineTo(center.x + half, to)
            quadraticTo(center.x + half * 0.45f, (from + to) / 2, center.x + half, from)
            close()
        }
        drawPath(path, color)
    }
    val dark = lerp(color, Color.Black, 0.28f)
    listOf(top, center.y - band / 2, top + height - band).forEach { y ->
        drawRoundRect(dark, Offset(center.x - half * 1.2f, y), Size(width * 1.2f, band), CornerRadius(band / 2))
    }
    listOf(top + band * 1.3f, center.y + band).forEach { y ->
        drawLine(
            Color.White.copy(alpha = 0.55f),
            Offset(center.x - half * 0.18f, y),
            Offset(center.x - half * 0.18f, y + height / 2 - band * 2.3f),
            width * 0.14f
        )
    }
}

/** A pointed leaf from [from] to [to] with its midrib. */
internal fun DrawScope.leaf(from: Offset, to: Offset, bulge: Float, color: Color) {
    val along = to - from
    val length = along.getDistance().coerceAtLeast(1f)
    val side = Offset(-along.y, along.x) / length * bulge
    val middle = from + along * 0.45f
    val path = Path().apply {
        moveTo(from.x, from.y)
        quadraticTo(middle.x + side.x, middle.y + side.y, to.x, to.y)
        quadraticTo(middle.x - side.x, middle.y - side.y, from.x, from.y)
        close()
    }
    drawPath(path, color)
    drawLine(Color.White.copy(alpha = 0.35f), from + along * 0.15f, from + along * 0.8f, bulge * 0.09f)
}

/** The white dragon: a double blue frame with a square in each corner. */
internal fun DrawScope.frame(area: Rect, colors: TileColors) {
    val outer = area.deflate(area.width * 0.06f)
    val inner = outer.deflate(area.width * 0.13f)
    listOf(outer to 0.08f, inner to 0.035f).forEach { (rect, stroke) ->
        drawRoundRect(
            colors.blue,
            rect.topLeft,
            rect.size,
            CornerRadius(area.width * 0.06f),
            style = Stroke(area.width * stroke)
        )
    }
    val knot = area.width * 0.15f
    listOf(outer.topLeft, outer.topRight, outer.bottomLeft, outer.bottomRight).forEach {
        drawRect(colors.blue, it - Offset(knot / 2, knot / 2), Size(knot, knot))
        drawRect(colors.body, it - Offset(knot / 5, knot / 5), Size(knot * 0.4f, knot * 0.4f))
    }
}

/** A blossom of [count] petals of [size] around [center]. */
internal fun DrawScope.blossom(center: Offset, size: Float, count: Int, petal: Color, heart: Color) {
    repeat(count) {
        val turn = it / count.toFloat()
        drawCircle(petal, size * 0.46f, around(center, size * 0.55f, turn))
        drawCircle(Color.White.copy(alpha = 0.28f), size * 0.18f, around(center, size * 0.62f, turn))
    }
    drawCircle(heart, size * 0.32f, center)
}

internal fun DrawScope.rays(center: Offset, from: Float, to: Float, count: Int, color: Color) {
    repeat(count) {
        val turn = it / count.toFloat()
        drawLine(color, around(center, from, turn), around(center, to, turn), to * 0.12f)
    }
}
