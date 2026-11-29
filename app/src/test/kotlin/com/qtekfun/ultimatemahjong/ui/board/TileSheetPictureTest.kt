// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.board

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.savePicture
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val COLUMNS = 7

/** Every face in every theme, to be looked at. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w400dp-h500dp-xhdpi")
class TileSheetPictureTest {
    @get:Rule
    val compose = createComposeRule()

    private fun sheet(style: BoardStyle, name: String) {
        compose.setContent {
            val painter = rememberTileFacePainter()
            Canvas(Modifier.fillMaxSize().felt(style.colors)) {
                val width = size.width / (COLUMNS + 0.5f) * 0.86f
                val front = Size(width, width * 1.32f)
                Face.entries.forEachIndexed { index, face ->
                    val at = Offset(
                        width * 0.3f + (index % COLUMNS) * size.width / (COLUMNS + 0.2f),
                        width * 0.3f + (index / COLUMNS) * size.height / 6.1f
                    )
                    val rect = Rect(at, front)
                    drawTileBody(rect, width * 0.15f, style.colors)
                    drawTileFace(painter, face, rect, style)
                }
            }
        }
        compose.savePicture(name)
    }

    @Test
    fun classic() = sheet(BoardStyle(), "tiles-classic")

    @Test
    fun dark() = sheet(BoardStyle(TileTheme.Dark), "tiles-dark")

    @Test
    fun highContrast() = sheet(BoardStyle(TileTheme.HighContrast), "tiles-contrast")
}
