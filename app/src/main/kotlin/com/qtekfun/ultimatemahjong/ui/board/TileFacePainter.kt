// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

@file:Suppress("MagicNumber")

package com.qtekfun.ultimatemahjong.ui.board

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalResources
import com.qtekfun.ultimatemahjong.R
import com.qtekfun.ultimatemahjong.engine.model.Face

private const val NUMERALS = "一二三四五六七八九"
private const val CHARACTER_SIGN = "萬"
private const val WINDS = "東南西北"
private const val RED_DRAGON = "中"
private const val GREEN_DRAGON = "發"
private const val FLOWERS = "梅蘭菊竹"
private const val SEASONS = "春夏秋冬"

/** Space between the edge of the face and its artwork, as a fraction of the width. */
private const val MARGIN = 0.1f

/** Height of an index label, as a fraction of the width of the face. */
private const val LABEL_SIZE = 0.27f

/** Height kept free for the label above the artwork, as a fraction of the width. */
private const val LABEL_ROOM = 0.19f

/**
 * Draws the original artwork of the 42 faces with drawing primitives (design §10.2). [glyphs] is the bundled font
 * subset. Not thread safe: it reuses one paint.
 */
class TileFacePainter(private val glyphs: Typeface) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = glyphs
    }

    /** Writes [label] on a small plate in the top left corner of [bounds]. */
    fun DrawScope.drawLabel(label: String, bounds: Rect, colors: TileColors) {
        val size = bounds.width * LABEL_SIZE
        paint.typeface = Typeface.DEFAULT_BOLD
        paint.textSize = size
        val plate = Rect(
            Offset(bounds.left + bounds.width * 0.05f, bounds.top + bounds.width * 0.05f),
            Size(paint.measureText(label) + size * 0.3f, size)
        )
        drawRoundRect(colors.body, plate.topLeft, plate.size, CornerRadius(size * 0.25f))
        glyph(label, plate.center, size, colors.ink)
        paint.typeface = glyphs
    }

    /** Draws [face] inside [bounds], which is the visible front of a tile. */
    fun DrawScope.drawFace(face: Face, bounds: Rect, colors: TileColors) {
        val area = bounds.deflate(bounds.width * MARGIN)
        val rank = face.ordinal % 9 + 1
        when (face) {
            in Face.D1..Face.D9 -> dots(rank, area, colors)

            Face.B1 -> stalk(area, colors)

            in Face.B2..Face.B9 -> sticks(rank, area, colors)

            in Face.C1..Face.C9 -> character(rank, area, colors)

            in Face.WE..Face.WN -> glyph(
                WINDS[face.ordinal - Face.WE.ordinal].toString(),
                area.center,
                area.width * 0.92f,
                colors.ink
            )

            Face.DR -> glyph(RED_DRAGON, area.center, area.width * 0.92f, colors.red)

            Face.DG -> glyph(GREEN_DRAGON, area.center, area.width * 0.92f, colors.green)

            Face.DW -> frame(area, colors)

            in Face.F1..Face.F4 -> flower(face.ordinal - Face.F1.ordinal, area, colors)

            else -> season(face.ordinal - Face.S1.ordinal, area, colors)
        }
    }

    private fun DrawScope.glyph(text: String, center: Offset, size: Float, color: Color) {
        paint.textSize = size
        paint.color = color.toArgb()
        val baseline = center.y - (paint.ascent() + paint.descent()) / 2
        drawIntoCanvas { it.nativeCanvas.drawText(text, center.x, baseline, paint) }
    }

    private fun DrawScope.dots(rank: Int, area: Rect, colors: TileColors) {
        val radius = area.width * dotRadius(rank)
        dotPips(rank).forEach { pip ->
            val center = area.at(pip.x, pip.y)
            drawCircle(colors.of(pip.ink), radius, center)
            drawCircle(colors.body, radius * 0.64f, center)
            drawCircle(colors.of(pip.ink), radius * 0.34f, center)
            // The single dot gets a second ring so that it reads as a coin.
            if (rank == 1) {
                drawCircle(colors.green, radius * 0.82f, center, style = Stroke(radius * 0.1f))
            }
        }
    }

    private fun DrawScope.sticks(rank: Int, area: Rect, colors: TileColors) {
        bambooPips(rank).forEach { pip ->
            stick(
                area.at(pip.x, pip.y),
                area.width * 0.14f,
                area.height * stickHeight(rank),
                colors.of(pip.ink),
                colors.body
            )
        }
    }

    /** B1: one thick stalk with two leaves and a bud. */
    private fun DrawScope.stalk(area: Rect, colors: TileColors) {
        stick(area.at(0.42f, 0.55f), area.width * 0.2f, area.height * 0.86f, colors.green, colors.body)
        leaf(area.at(0.52f, 0.46f), area.at(0.98f, 0.2f), area.width * 0.2f, colors.green)
        leaf(area.at(0.52f, 0.72f), area.at(0.96f, 0.62f), area.width * 0.16f, colors.blue)
        drawCircle(colors.red, area.width * 0.09f, area.at(0.42f, 0.07f))
    }

    private fun DrawScope.character(rank: Int, area: Rect, colors: TileColors) {
        glyph(NUMERALS[rank - 1].toString(), area.at(0.5f, 0.27f), area.width * 0.66f, colors.blue)
        glyph(CHARACTER_SIGN, area.at(0.5f, 0.73f), area.width * 0.72f, colors.red)
    }

    /** Flowers and seasons share a shape: a number, a small motif and the glyph below. */
    private fun DrawScope.seasonal(number: Int, char: Char, area: Rect, colors: TileColors, color: Color) {
        paint.typeface = Typeface.DEFAULT_BOLD
        glyph((number + 1).toString(), area.at(0.16f, 0.12f), area.width * 0.3f, colors.ink)
        paint.typeface = glyphs
        glyph(char.toString(), area.at(0.5f, 0.72f), area.width * 0.7f, color)
    }

    private fun DrawScope.flower(index: Int, area: Rect, colors: TileColors) {
        val center = area.at(0.66f, 0.24f)
        val size = area.width * 0.24f
        when (index) {
            0 -> petals(center, size, 5, size * 0.46f, colors.red to colors.gold)

            1 -> {
                leaf(area.at(0.6f, 0.42f), area.at(0.4f, 0.08f), size * 0.8f, colors.green)
                leaf(area.at(0.62f, 0.42f), area.at(0.98f, 0.12f), size * 0.8f, colors.green)
                drawCircle(colors.blue, size * 0.34f, center)
            }

            2 -> petals(center, size, 10, size * 0.24f, colors.blue to colors.gold)

            else -> {
                leaf(area.at(0.5f, 0.4f), area.at(0.98f, 0.3f), size, colors.green)
                leaf(area.at(0.52f, 0.4f), area.at(0.72f, 0.02f), size * 0.7f, colors.green)
            }
        }
        seasonal(index, FLOWERS[index], area, colors, listOf(colors.red, colors.blue, colors.blue, colors.green)[index])
    }

    private fun DrawScope.season(index: Int, area: Rect, colors: TileColors) {
        val center = area.at(0.66f, 0.22f)
        val size = area.width * 0.24f
        when (index) {
            // Spring: a sprout.
            0 -> {
                drawLine(colors.green, area.at(0.66f, 0.4f), center, size * 0.18f)
                leaf(center, area.at(0.42f, 0.08f), size * 0.7f, colors.green)
                leaf(center, area.at(0.94f, 0.06f), size * 0.7f, colors.green)
            }

            // Summer: a sun.
            1 -> {
                drawCircle(colors.red, size * 0.5f, center)
                rays(center, size * 0.68f, size, 8, colors.red)
            }

            // Autumn: a falling leaf.
            2 -> rotate(18f, center) {
                leaf(area.at(0.44f, 0.36f), area.at(0.9f, 0.08f), size, colors.gold)
                drawLine(colors.ink, area.at(0.44f, 0.36f), area.at(0.8f, 0.14f), size * 0.08f)
            }

            // Winter: a snowflake.
            else -> rays(center, 0f, size, 6, colors.blue)
        }
        seasonal(index, SEASONS[index], area, colors, listOf(colors.green, colors.red, colors.ink, colors.blue)[index])
    }
}

/** The face with its index label if the style asks for it; the artwork moves down to make room. */
fun DrawScope.drawTileFace(painter: TileFacePainter, face: Face, front: Rect, style: BoardStyle) = with(painter) {
    if (!style.labelled) {
        drawFace(face, front, style.colors)
    } else {
        val below = Rect(front.left, front.top + front.width * LABEL_ROOM, front.right, front.bottom)
        drawFace(face, below, style.colors)
        indexLabel(face)?.let { drawLabel(it, front, style.colors) }
    }
}

@Composable
fun rememberTileFacePainter(): TileFacePainter {
    val resources = LocalResources.current
    return remember(resources) { TileFacePainter(resources.getFont(R.font.noto_serif_cjk_tiles)) }
}
