// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.qtekfun.ultimatemahjong.engine.model.Layout
import com.qtekfun.ultimatemahjong.engine.model.Position
import com.qtekfun.ultimatemahjong.engine.model.TileSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val DELTA = 0.01f

class BoardGeometryTest {
    private val area = Size(1000f, 1000f)

    @Test
    fun fitsTheLayoutAndCentresIt() {
        val geometry = BoardGeometry(Layout(listOf(Position(0, 0, 0), Position(2, 0, 0))), area)

        // Two tiles, one side face and the room for the halo across: 2.39 tile widths.
        assertEquals(1000f / 2.39f, geometry.tileWidth, DELTA)
        assertEquals(geometry.tileWidth * 1.32f, geometry.tileHeight, DELTA)
        val room = geometry.tileWidth * 0.12f
        assertEquals(room, geometry.front(0).left, DELTA)
        assertEquals(room + geometry.tileWidth, geometry.front(1).left, DELTA)
        val below = 1000f - geometry.front(0).bottom - geometry.depth
        assertEquals(geometry.front(0).top, below, DELTA)
    }

    @Test
    fun higherLayersAreShiftedUpAndLeftAndWinTheHit() {
        val geometry = BoardGeometry(Layout(listOf(Position(0, 0, 1), Position(0, 0, 0))), area)

        assertEquals(geometry.front(1).left - geometry.depth, geometry.front(0).left, DELTA)
        assertEquals(geometry.front(1).top - geometry.depth, geometry.front(0).top, DELTA)
        assertEquals(listOf(1, 0), geometry.drawOrder)
        val shared = geometry.front(1).center
        assertEquals(0, geometry.hitTest(shared, TileSet.full(2)))
        assertEquals(1, geometry.hitTest(shared, TileSet.full(2).apply { remove(0) }))
        assertEquals(null, geometry.hitTest(Offset(-5f, -5f), TileSet.full(2)))
    }

    @Test
    fun aRightNeighbourIsDrawnLaterEvenWhenItStartsHigher() {
        val geometry = BoardGeometry(Layout(listOf(Position(2, 0, 0), Position(0, 1, 0))), area)

        assertEquals(listOf(1, 0), geometry.drawOrder)
    }

    @Test
    fun zoomKeepsThePointUnderTheFingersAndStaysInside() {
        val zoomed = BoardViewport().transform(Offset(400f, 300f), Offset.Zero, 2f, area)

        assertEquals(2f, zoomed.zoom, DELTA)
        assertEquals(400f, zoomed.toBoard(Offset(400f, 300f)).x, DELTA)
        assertEquals(300f, zoomed.toBoard(Offset(400f, 300f)).y, DELTA)
        val dragged = zoomed.transform(Offset.Zero, Offset(5000f, -5000f), 1f, area)
        assertEquals(Offset(0f, -1000f), dragged.offset)
        assertEquals(BoardViewport.MAX_ZOOM, zoomed.transform(Offset.Zero, Offset.Zero, 100f, area).zoom, DELTA)
        assertEquals(BoardViewport(), zoomed.transform(Offset.Zero, Offset.Zero, 0.01f, area))
    }

    @Test
    fun picturesGetSharperInSteps() {
        assertEquals(listOf(1, 1, 2, 2, 4, 4), listOf(1f, 1.2f, 1.5f, 2.2f, 2.5f, 4f).map(::cacheScale))
        assertTrue(cacheScale(BoardViewport.MAX_ZOOM) == 4)
    }
}
