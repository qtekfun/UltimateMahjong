// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

@file:Suppress("MagicNumber") // The coordinates of the drawing.

package com.qtekfun.ultimatemahjong.ui.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

/** B1: a peacock standing on a cane, as on traditional sets. */
internal fun DrawScope.peacock(area: Rect, colors: TileColors) {
    val unit = area.width
    tail(area, colors)
    // The cane it stands on.
    stick(area.at(0.5f, 0.93f), unit * 0.09f, unit * 0.12f, colors.green)
    drawLine(colors.green, area.at(0.1f, 0.88f), area.at(0.9f, 0.88f), unit * 0.07f)
    listOf(0.44f, 0.6f).forEach {
        drawLine(colors.gold, area.at(it, 0.76f), area.at(it - 0.02f, 0.87f), unit * 0.035f)
    }
    val body = Path().apply {
        val start = area.at(0.34f, 0.36f)
        moveTo(start.x, start.y)
        cubicTo(area, 0.2f to 0.62f, 0.4f to 0.86f, 0.7f to 0.76f)
        cubicTo(area, 0.82f to 0.7f, 0.68f to 0.52f, 0.5f to 0.52f)
        cubicTo(area, 0.46f to 0.44f, 0.5f to 0.34f, 0.46f to 0.3f)
        close()
    }
    drawPath(body, colors.blue)
    leaf(area.at(0.4f, 0.58f), area.at(0.76f, 0.74f), unit * 0.13f, colors.green)
    head(area, colors)
}

private fun Path.cubicTo(area: Rect, first: Pair<Float, Float>, second: Pair<Float, Float>, end: Pair<Float, Float>) {
    val a = area.at(first.first, first.second)
    val b = area.at(second.first, second.second)
    val c = area.at(end.first, end.second)
    cubicTo(a.x, a.y, b.x, b.y, c.x, c.y)
}

/** A fan of feathers, each with its eye. */
private fun DrawScope.tail(area: Rect, colors: TileColors) {
    val root = area.at(0.56f, 0.66f)
    listOf(
        Offset(0.46f, 0.04f),
        Offset(0.74f, 0.07f),
        Offset(0.94f, 0.22f),
        Offset(0.97f, 0.44f),
        Offset(0.94f, 0.64f)
    ).forEach {
        val tip = area.at(it.x, it.y)
        leaf(root, tip, area.width * 0.16f, colors.green)
        val eye = root + (tip - root) * 0.78f
        drawCircle(colors.gold, area.width * 0.065f, eye)
        drawCircle(colors.blue, area.width * 0.037f, eye)
        drawCircle(colors.red, area.width * 0.017f, eye)
    }
}

private fun DrawScope.head(area: Rect, colors: TileColors) {
    val unit = area.width
    val head = area.at(0.36f, 0.29f)
    listOf(0.24f, 0.34f, 0.46f).forEach {
        drawLine(colors.blue, head, area.at(it, 0.11f), unit * 0.02f)
        drawCircle(colors.red, unit * 0.033f, area.at(it, 0.11f))
    }
    drawCircle(colors.blue, unit * 0.12f, head)
    val beak = Path().apply {
        val upper = head + Offset(-unit * 0.1f, -unit * 0.05f)
        val tip = head + Offset(-unit * 0.25f, unit * 0.04f)
        val lower = head + Offset(-unit * 0.08f, unit * 0.07f)
        moveTo(upper.x, upper.y)
        lineTo(tip.x, tip.y)
        lineTo(lower.x, lower.y)
        close()
    }
    drawPath(beak, colors.gold)
    drawCircle(colors.body, unit * 0.038f, head + Offset(-unit * 0.025f, -unit * 0.02f))
    drawCircle(colors.ink, unit * 0.02f, head + Offset(-unit * 0.03f, -unit * 0.02f))
    drawCircle(colors.gold, unit * 0.12f, head, style = Stroke(unit * 0.012f))
}
