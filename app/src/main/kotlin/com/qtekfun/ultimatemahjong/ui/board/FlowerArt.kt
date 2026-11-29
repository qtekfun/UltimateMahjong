// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

@file:Suppress("MagicNumber") // The coordinates of the drawings.

package com.qtekfun.ultimatemahjong.ui.board

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp

/*
 * The pictures of the flower and season tiles. Each one fills a wide area in the upper part of the face; the glyph goes
 * below it.
 */

/** Where the glyph of a flower or season sits, below its picture. */
internal const val SEAL_CENTER = 0.81f

/**
 * The band behind the glyph. It tells the two groups apart at a glance, by colour and by shape: every flower has the
 * same round band and every season the same square one, and any tile of a group matches any other of it.
 */
internal fun DrawScope.seal(area: Rect, color: Color, round: Boolean) {
    val half = area.height * 0.19f
    val middle = area.top + area.height * SEAL_CENTER
    val corner = if (round) half else area.width * 0.04f
    drawRoundRect(
        color,
        Offset(area.left, middle - half),
        Size(area.width, half * 2),
        CornerRadius(corner)
    )
}

private val TileColors.wood: Color get() = lerp(lerp(red, gold, 0.5f), ink, 0.55f)
private val TileColors.pink: Color get() = lerp(red, body, 0.28f)

private fun DrawScope.branch(area: Rect, from: Offset, bend: Offset, to: Offset, color: Color) {
    val start = area.at(from.x, from.y)
    val control = area.at(bend.x, bend.y)
    val end = area.at(to.x, to.y)
    val path = Path().apply {
        moveTo(start.x, start.y)
        quadraticTo(control.x, control.y, end.x, end.y)
    }
    drawPath(path, color, style = Stroke(area.width * 0.045f, cap = StrokeCap.Round))
}

/** 梅: blossoms on a bare branch. */
internal fun DrawScope.plum(area: Rect, colors: TileColors) {
    branch(area, Offset(0.3f, 1f), Offset(0.4f, 0.5f), Offset(0.95f, 0.28f), colors.wood)
    branch(area, Offset(0.5f, 0.6f), Offset(0.5f, 0.2f), Offset(0.34f, 0.1f), colors.wood)
    val size = area.width * 0.15f
    blossom(area.at(0.68f, 0.34f), size, 5, colors.red, colors.gold)
    blossom(area.at(0.36f, 0.22f), size * 0.8f, 5, colors.pink, colors.gold)
    blossom(area.at(0.9f, 0.7f), size * 0.62f, 5, colors.pink, colors.gold)
    drawCircle(colors.red, size * 0.28f, area.at(0.93f, 0.2f))
}

/** 蘭: long blades and a flower with narrow petals. */
internal fun DrawScope.orchid(area: Rect, colors: TileColors) {
    val root = area.at(0.5f, 1f)
    listOf(Offset(0.12f, 0.28f), Offset(0.34f, 0.08f), Offset(0.98f, 0.46f)).forEach {
        leaf(root, area.at(it.x, it.y), area.width * 0.1f, colors.green)
    }
    val heart = area.at(0.7f, 0.3f)
    repeat(5) { leaf(heart, around(heart, area.width * 0.27f, it / 5f), area.width * 0.1f, colors.blue) }
    drawCircle(colors.gold, area.width * 0.055f, heart)
}

/** 菊: a chrysanthemum seen from above. */
internal fun DrawScope.chrysanthemum(area: Rect, colors: TileColors) {
    val heart = area.at(0.62f, 0.46f)
    leaf(area.at(0.46f, 0.7f), area.at(0.08f, 0.62f), area.width * 0.15f, colors.green)
    leaf(area.at(0.52f, 0.78f), area.at(0.24f, 1f), area.width * 0.13f, colors.green)
    val reach = area.width * 0.33f
    repeat(14) { leaf(heart, around(heart, reach, it / 14f), area.width * 0.085f, colors.gold) }
    repeat(9) { leaf(heart, around(heart, reach * 0.62f, (it + 0.5f) / 9f), area.width * 0.08f, colors.red) }
    drawCircle(colors.gold, area.width * 0.07f, heart)
}

/** 竹: a cane with its sprays of leaves. */
internal fun DrawScope.bambooSpray(area: Rect, colors: TileColors) {
    stick(area.at(0.44f, 0.52f), area.width * 0.11f, area.height * 0.96f, colors.green)
    listOf(
        Offset(0.48f, 0.3f) to Offset(0.96f, 0.12f),
        Offset(0.48f, 0.32f) to Offset(0.98f, 0.5f),
        Offset(0.42f, 0.56f) to Offset(0.04f, 0.4f),
        Offset(0.48f, 0.66f) to Offset(0.88f, 0.86f)
    ).forEach { (from, to) ->
        leaf(area.at(from.x, from.y), area.at(to.x, to.y), area.width * 0.14f, colors.green)
    }
}

/** 春: a willow in new leaf and a swallow's colours of blossom. */
internal fun DrawScope.spring(area: Rect, colors: TileColors) {
    branch(area, Offset(0.04f, 0.12f), Offset(0.6f, 0f), Offset(0.96f, 0.34f), colors.wood)
    listOf(0.24f to 0.16f, 0.44f to 0.12f, 0.66f to 0.16f, 0.84f to 0.26f).forEach { (x, y) ->
        leaf(area.at(x, y), area.at(x - 0.1f, y + 0.46f), area.width * 0.09f, colors.green)
    }
    blossom(area.at(0.72f, 0.72f), area.width * 0.14f, 5, colors.pink, colors.gold)
    blossom(area.at(0.4f, 0.84f), area.width * 0.09f, 5, colors.red, colors.gold)
}

/** 夏: the sun over a lotus on water. */
internal fun DrawScope.summer(area: Rect, colors: TileColors) {
    val sun = area.at(0.72f, 0.24f)
    drawCircle(colors.red, area.width * 0.13f, sun)
    rays(sun, area.width * 0.17f, area.width * 0.25f, 10, colors.gold)
    val root = area.at(0.44f, 0.8f)
    listOf(Offset(0.1f, 0.56f), Offset(0.78f, 0.56f), Offset(0.22f, 0.38f), Offset(0.66f, 0.38f)).forEach {
        leaf(root, area.at(it.x, it.y), area.width * 0.15f, colors.pink)
    }
    leaf(root, area.at(0.44f, 0.28f), area.width * 0.16f, colors.red)
    leaf(area.at(0.04f, 0.88f), area.at(0.96f, 0.88f), area.width * 0.14f, colors.green)
    drawLine(colors.blue, area.at(0.14f, 1f), area.at(0.8f, 1f), area.width * 0.035f)
}

/** 秋: falling leaves. */
internal fun DrawScope.autumn(area: Rect, colors: TileColors) {
    branch(area, Offset(0.04f, 0.2f), Offset(0.4f, 0.02f), Offset(0.7f, 0.14f), colors.wood)
    listOf(
        Triple(Offset(0.56f, 0.34f), area.width * 0.22f, colors.red),
        Triple(Offset(0.22f, 0.58f), area.width * 0.19f, colors.gold),
        Triple(Offset(0.8f, 0.76f), area.width * 0.17f, lerp(colors.red, colors.gold, 0.55f))
    ).forEachIndexed { index, (at, size, color) ->
        val center = area.at(at.x, at.y)
        repeat(5) { leaf(center, around(center, size, it / 5f + index * 0.07f), size * 0.42f, color) }
        drawLine(colors.wood, center, around(center, size * 1.25f, 0.5f + index * 0.07f), size * 0.1f)
    }
}

/** 冬: a snow crystal over a sprig of pine. */
internal fun DrawScope.winter(area: Rect, colors: TileColors) {
    val flake = area.at(0.68f, 0.34f)
    val reach = area.width * 0.28f
    rays(flake, 0f, reach, 6, colors.blue)
    repeat(6) {
        val knot = around(flake, reach * 0.62f, it / 6f)
        listOf(-0.09f, 0.09f).forEach { turn ->
            drawLine(colors.blue, knot, around(flake, reach * 0.92f, it / 6f + turn * 0.6f), reach * 0.09f)
        }
    }
    branch(area, Offset(0.02f, 0.98f), Offset(0.3f, 0.8f), Offset(0.62f, 0.8f), colors.wood)
    listOf(0.2f, 0.4f, 0.6f).forEach { x ->
        val root = area.at(x, 0.83f)
        listOf(-0.16f, -0.07f, 0.02f, 0.11f, 0.18f).forEach { turn ->
            drawLine(colors.green, root, around(root, area.width * 0.2f, turn), area.width * 0.025f)
        }
    }
}
