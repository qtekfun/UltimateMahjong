// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size

/**
 * Zoom and pan of the board (R-GAME-6). A board point p appears at `p * zoom + offset`. The zoomed board always
 * covers the whole area.
 */
data class BoardViewport(val zoom: Float = MIN_ZOOM, val offset: Offset = Offset.Zero) {
    fun toBoard(screen: Offset): Offset = (screen - offset) / zoom

    /** Applies a pinch around [centroid] and a drag by [pan]. */
    fun transform(centroid: Offset, pan: Offset, zoomChange: Float, area: Size): BoardViewport {
        val newZoom = (zoom * zoomChange).coerceIn(MIN_ZOOM, MAX_ZOOM)
        // The board point under the fingers stays under them.
        val moved = centroid + pan - toBoard(centroid) * newZoom
        return BoardViewport(newZoom, moved).clamped(area)
    }

    fun clamped(area: Size): BoardViewport = copy(
        offset = Offset(
            offset.x.coerceIn(area.width * (1 - zoom), 0f),
            offset.y.coerceIn(area.height * (1 - zoom), 0f)
        )
    )

    companion object {
        const val MIN_ZOOM = 1f
        const val MAX_ZOOM = 4f
    }
}
