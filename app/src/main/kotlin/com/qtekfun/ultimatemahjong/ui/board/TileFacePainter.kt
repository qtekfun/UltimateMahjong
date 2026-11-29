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
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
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

/** Where the glyph of a flower or season sits, below its picture. */
private const val GLYPH_BELOW = 0.8f
private const val FLOWERS = "梅蘭菊竹"
private const val SEASONS = "春夏秋冬"

/** Space between the edge of the face and its artwork, as a fraction of the width. */
private const val MARGIN = 0.09f

/** Height of an index label, as a fraction of the width of the face. */
private const val LABEL_SIZE = 0.27f

/** How much the strokes of the glyphs are thickened, as a fraction of their size. */
private const val GLYPH_WEIGHT = 0.022f

/** Height kept free for the label above the artwork, as a fraction of the width. */
private const val LABEL_ROOM = 0.25f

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
    fun DrawScope.drawFace(face: Face, bounds: Rect, colors: TileColors, numbered: Boolean = true) {
        val area = bounds.deflate(bounds.width * MARGIN)
        val rank = face.ordinal % 9 + 1
        when (face) {
            in Face.D1..Face.D9 -> dots(rank, area, colors)

            Face.B1 -> peacock(area, colors)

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
        if (numbered && face >= Face.F1) number((face.ordinal - Face.F1.ordinal) % 4 + 1, area, colors)
    }

    private fun DrawScope.glyph(text: String, center: Offset, size: Float, color: Color) {
        paint.textSize = size
        paint.color = color.toArgb()
        paint.style = Paint.Style.FILL_AND_STROKE
        paint.strokeWidth = size * GLYPH_WEIGHT
        val baseline = center.y - (paint.ascent() + paint.descent()) / 2
        drawIntoCanvas { it.nativeCanvas.drawText(text, center.x, baseline, paint) }
    }

    private fun DrawScope.dots(rank: Int, area: Rect, colors: TileColors) {
        val radius = area.width * dotRadius(rank)
        if (rank == 1) {
            medallion(area.center, radius, colors)
            return
        }
        dotPips(rank).forEach { pip ->
            val heart = if (pip.ink == Ink.Red) colors.blue else colors.red
            coin(area.at(pip.x, pip.y), radius, colors.of(pip.ink), heart, colors.body)
        }
    }

    private fun DrawScope.sticks(rank: Int, area: Rect, colors: TileColors) {
        bambooPips(rank).forEach { pip ->
            stick(
                area.at(pip.x, pip.y),
                area.width * stickWidth(rank),
                area.height * stickHeight(rank),
                colors.of(pip.ink)
            )
        }
    }

    private fun DrawScope.character(rank: Int, area: Rect, colors: TileColors) {
        glyph(NUMERALS[rank - 1].toString(), area.at(0.5f, 0.26f), area.width * 0.7f, colors.blue)
        glyph(CHARACTER_SIGN, area.at(0.5f, 0.73f), area.width * 0.74f, colors.red)
    }

    /** The number of a flower or season, in its corner. */
    private fun DrawScope.number(number: Int, area: Rect, colors: TileColors) {
        paint.typeface = Typeface.DEFAULT_BOLD
        glyph(number.toString(), area.at(0.09f, 0.07f), area.width * 0.23f, colors.ink)
        paint.typeface = glyphs
    }

    private fun picture(area: Rect) = Rect(area.at(0.08f, 0f), area.at(1f, 0.6f))

    private fun DrawScope.flower(index: Int, area: Rect, colors: TileColors) {
        val above = picture(area)
        when (index) {
            0 -> plum(above, colors)
            1 -> orchid(above, colors)
            2 -> chrysanthemum(above, colors)
            else -> bambooSpray(above, colors)
        }
        val ink = listOf(colors.red, colors.blue, colors.red, colors.green)[index]
        glyph(FLOWERS[index].toString(), area.at(0.5f, GLYPH_BELOW), area.width * 0.5f, ink)
    }

    private fun DrawScope.season(index: Int, area: Rect, colors: TileColors) {
        val above = picture(area)
        when (index) {
            0 -> spring(above, colors)
            1 -> summer(above, colors)
            2 -> autumn(above, colors)
            else -> winter(above, colors)
        }
        val ink = listOf(colors.green, colors.red, colors.ink, colors.blue)[index]
        glyph(SEASONS[index].toString(), area.at(0.5f, GLYPH_BELOW), area.width * 0.5f, ink)
    }
}

/** The face with its index label if the style asks for it; the artwork moves down to make room. */
fun DrawScope.drawTileFace(painter: TileFacePainter, face: Face, front: Rect, style: BoardStyle) = with(painter) {
    if (!style.labelled) {
        drawFace(face, front, style.colors)
    } else {
        // The whole drawing shrinks, so that nothing of it ends up under the label.
        val top = front.top + front.width * LABEL_ROOM
        val width = front.width * (front.bottom - top) / front.height
        val below = Rect(front.center.x - width / 2, top, front.center.x + width / 2, front.bottom)
        drawFace(face, below, style.colors, numbered = false)
        indexLabel(face)?.let { drawLabel(it, front, style.colors) }
    }
}

@Composable
fun rememberTileFacePainter(): TileFacePainter {
    val resources = LocalResources.current
    return remember(resources) { TileFacePainter(resources.getFont(R.font.noto_serif_cjk_tiles)) }
}
