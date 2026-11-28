// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.debug

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import com.qtekfun.ultimatemahjong.engine.model.Face
import java.io.File
import java.nio.ByteBuffer
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w400dp-h800dp-xhdpi")
class TileGalleryTest {
    @get:Rule
    val compose = createComposeRule()

    private fun Bitmap.fingerprint(): Int {
        val buffer = ByteBuffer.allocate(byteCount)
        copyPixelsToBuffer(buffer)
        return buffer.array().contentHashCode()
    }

    @Test
    fun rendersEveryFaceDifferentlyAndSavesAPicture() {
        compose.setContent { TileGallery() }

        val gallery = compose.onNodeWithTag(GALLERY_TAG).captureToImage().asAndroidBitmap()
        val file = File("build/outputs/screenshots/tile-gallery.png")
        file.parentFile!!.mkdirs()
        file.outputStream().use { gallery.compress(Bitmap.CompressFormat.PNG, 100, it) }

        val distinct = Face.entries.map {
            compose.onNodeWithContentDescription(it.id).captureToImage().asAndroidBitmap().fingerprint()
        }.toSet()
        assertEquals(Face.entries.size, distinct.size)
    }
}
