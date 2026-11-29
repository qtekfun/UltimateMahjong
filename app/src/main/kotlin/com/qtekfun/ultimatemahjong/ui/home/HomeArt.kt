// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.engine.model.Layout
import com.qtekfun.ultimatemahjong.engine.model.Position
import com.qtekfun.ultimatemahjong.ui.board.BoardGeometry
import com.qtekfun.ultimatemahjong.ui.board.TileColors
import com.qtekfun.ultimatemahjong.ui.board.drawTileBody
import com.qtekfun.ultimatemahjong.ui.board.rememberTileFacePainter
import com.qtekfun.ultimatemahjong.ui.theme.FeltPanel

/** One of each kind of face, in a row, so that every one of them can be seen whole. */
private val FACES = listOf(Face.D5, Face.B1, Face.DR, Face.F1, Face.DG)
private val ROW = Layout(List(FACES.size) { Position(it * 2, 0, 0) })

/** A still picture of a few tiles on felt. It is decoration only, so screen readers skip it. */
@Composable
internal fun HomeArt(modifier: Modifier = Modifier) {
    val painter = rememberTileFacePainter()
    FeltPanel(modifier) {
        Canvas(Modifier.fillMaxSize().padding(20.dp)) {
            val geometry = BoardGeometry(ROW, size)
            geometry.drawOrder.forEach { index ->
                val front = geometry.front(index)
                drawTileBody(front, geometry.depth, TileColors.Classic)
                with(painter) { drawFace(FACES[index], front, TileColors.Classic) }
            }
        }
    }
}
