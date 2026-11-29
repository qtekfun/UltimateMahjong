// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.store

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import com.qtekfun.ultimatemahjong.R
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The size of a store icon. */
private const val SIZE = 512

/** An adaptive icon layer is 108 units wide, of which the middle 72 are shown. */
private const val LAYER = SIZE * 108 / 72

/** Everything that matters stays inside the middle 66 units, whatever mask a launcher cuts. */
private const val SAFE_RADIUS = SIZE * 33 / 72

/**
 * Draws the launcher icon of the app as the store icon, and as a themed icon would tint it.
 * `scripts/store-images.sh` copies the first into the store metadata.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class StoreIconTest {
    private val icon = RuntimeEnvironment.getApplication().getDrawable(R.mipmap.ic_launcher) as AdaptiveIconDrawable

    private fun render(vararg layers: Drawable): Bitmap {
        val bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val margin = (LAYER - SIZE) / 2
        layers.forEach {
            it.setBounds(-margin, -margin, SIZE + margin, SIZE + margin)
            it.draw(canvas)
        }
        return bitmap
    }

    private fun save(bitmap: Bitmap, name: String) {
        val file = File("build/outputs/screenshots/store/$name.png")
        file.parentFile!!.mkdirs()
        file.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
    }

    private fun assertInSafeCircle(bitmap: Bitmap) {
        val center = SIZE / 2
        for (x in 0 until SIZE) {
            for (y in 0 until SIZE) {
                if (Color.alpha(bitmap.getPixel(x, y)) == 0) continue
                val dx = x - center
                val dy = y - center
                assertTrue("($x, $y) is outside", dx * dx + dy * dy <= SAFE_RADIUS * SAFE_RADIUS)
            }
        }
    }

    @Test
    fun storeIcon() {
        val picture = render(icon.background, icon.foreground)

        assertEquals(SIZE, picture.width)
        save(picture, "icon")
        assertInSafeCircle(render(icon.foreground))
    }

    @Test
    fun themedIconHasItsOwnShape() {
        val shape = assertNotNull(icon.monochrome).let { icon.monochrome!! }
        val picture = render(shape)

        assertInSafeCircle(picture)
        // The dot in the middle of the motif is cut out of the tile; a plain blob would be useless when tinted.
        val x = SIZE / 2 - SIZE * 3 / 72
        assertEquals(0, Color.alpha(picture.getPixel(x, x)))
        save(picture, "icon-monochrome")
    }
}
