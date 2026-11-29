// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.engine.model.Layout
import com.qtekfun.ultimatemahjong.engine.model.Position
import com.qtekfun.ultimatemahjong.engine.model.TileSet
import com.qtekfun.ultimatemahjong.engine.rules.Topology
import com.qtekfun.ultimatemahjong.ui.board.BoardGeometry
import com.qtekfun.ultimatemahjong.ui.board.BoardStyle
import com.qtekfun.ultimatemahjong.ui.board.blocked
import com.qtekfun.ultimatemahjong.ui.board.drawTileBody
import com.qtekfun.ultimatemahjong.ui.board.drawTileFace
import com.qtekfun.ultimatemahjong.ui.board.felt
import com.qtekfun.ultimatemahjong.ui.board.rememberTileFacePainter
import com.qtekfun.ultimatemahjong.ui.board.wash

internal const val TILE_PREVIEW_TAG = "tile-preview"
private const val DIM = 0.38f
private val HEIGHT = 96.dp

/** A row of touching tiles, so that the ones in the middle are blocked and show what dimming does. */
private val FACES = listOf(Face.D7, Face.B3, Face.WE, Face.DR, Face.C5)
private val ROW = Layout(List(FACES.size) { Position(it * 2, 0, 0) })

/** A few tiles drawn as the board draws them with [style]. It is decoration only, so screen readers skip it. */
@Composable
internal fun TilePreview(style: BoardStyle, modifier: Modifier = Modifier) {
    val painter = rememberTileFacePainter()
    val dimmed = remember(style.dimBlocked) {
        if (style.dimBlocked) blocked(Topology(ROW), TileSet.full(FACES.size)) else emptySet()
    }
    Canvas(
        modifier
            .fillMaxWidth()
            .height(HEIGHT)
            .clip(MaterialTheme.shapes.large)
            .felt(style.colors)
            .testTag(TILE_PREVIEW_TAG)
            .padding(12.dp)
    ) {
        val geometry = BoardGeometry(ROW, size)
        geometry.drawOrder.forEach { index ->
            val front = geometry.front(index)
            drawTileBody(front, geometry.depth, style.colors)
            drawTileFace(painter, FACES[index], front, style)
            if (index in dimmed) wash(front, Color.Black.copy(alpha = DIM))
        }
    }
}
