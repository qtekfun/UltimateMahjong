// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.debug

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.ui.board.TileColors
import com.qtekfun.ultimatemahjong.ui.board.drawTileBody
import com.qtekfun.ultimatemahjong.ui.board.rememberTileFacePainter

private const val PER_ROW = 6
private const val DEPTH_FRACTION = 0.1f
const val GALLERY_TAG = "tile-gallery"

// The green of the launcher icon.
@Suppress("MagicNumber")
private val FELT = Color(0xFF1F5C46)

/** All 42 faces, to check the artwork. */
@Composable
fun TileGallery(modifier: Modifier = Modifier) {
    val painter = rememberTileFacePainter()
    val colors = TileColors.Classic
    Column(
        modifier = modifier.testTag(GALLERY_TAG).background(FELT).padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Face.entries.chunked(PER_ROW).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { face ->
                    Canvas(Modifier.size(52.dp, 68.dp).semantics { contentDescription = face.id }) {
                        val depth = size.width * DEPTH_FRACTION
                        val front = Rect(Offset.Zero, Size(size.width - depth, size.height - depth))
                        drawTileBody(front, depth, colors)
                        with(painter) { drawFace(face, front, colors) }
                    }
                }
            }
        }
    }
}
