// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onRoot
import java.io.File
import org.junit.Assert.assertTrue

internal const val PHONE = "w400dp-h800dp-xhdpi"
internal const val PHONE_DARK = "w400dp-h800dp-night-xhdpi"
internal const val PHONE_LAND = "w800dp-h360dp-land-xhdpi"
internal const val PHONE_LAND_DARK = "w800dp-h360dp-land-night-xhdpi"

/** Saves a picture of the screen under test, to be looked at; CI uploads them. */
internal fun ComposeTestRule.savePicture(name: String) {
    val bitmap = onRoot().captureToImage().asAndroidBitmap()
    val file = File("build/outputs/screenshots/$name.png")
    file.parentFile!!.mkdirs()
    file.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
}
