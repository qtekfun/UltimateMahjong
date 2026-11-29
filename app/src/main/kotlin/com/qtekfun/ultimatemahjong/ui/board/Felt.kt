// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

@file:Suppress("MagicNumber") // Proportions and the constants of the texture.

package com.qtekfun.ultimatemahjong.ui.board

import android.graphics.Bitmap
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp

private const val REACH = 0.7f
private const val GRAIN = 192

/** Light and dark specks of cloth, made once. The same picture every time. */
private val weave: Brush by lazy {
    val pixels = IntArray(GRAIN * GRAIN) { index ->
        val x = index % GRAIN
        val y = index / GRAIN
        var hash = x * 374761393 + y * 668265263
        hash = (hash xor (hash ushr 13)) * 1274126177
        val noise = ((hash ushr 16) and 0xFF) - 128
        // Threads: every other pixel in each direction is a little lighter.
        val thread = if ((x / 2 + y / 2) % 2 == 0) 22 else -22
        val value = noise + thread
        val alpha = (kotlin.math.abs(value) / 5).coerceAtMost(34)
        (alpha shl 24) or if (value > 0) 0xFFFFFF else 0x000000
    }
    val bitmap = Bitmap.createBitmap(pixels, GRAIN, GRAIN, Bitmap.Config.ARGB_8888)
    ShaderBrush(ImageShader(bitmap.asImageBitmap(), TileMode.Repeated, TileMode.Repeated))
}

/** The table under the tiles: woven cloth, lit from above the middle and darker towards the edges. */
fun Modifier.felt(colors: TileColors): Modifier = drawBehind {
    val radius = maxOf(size.width, size.height, 1f) * REACH
    val light = Offset(size.width / 2, size.height * 0.42f)
    val cloth = colors.feltCenter != colors.feltEdge
    val lit = if (cloth) lerp(colors.feltCenter, Color.White, 0.07f) else colors.feltCenter
    drawRect(
        Brush.radialGradient(
            0f to lit,
            0.45f to colors.feltCenter,
            1f to colors.feltEdge,
            center = light,
            radius = radius
        )
    )
    if (cloth) drawRect(weave)
}
