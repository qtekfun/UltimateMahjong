// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.about

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.qtekfun.ultimatemahjong.ui.theme.UltimateMahjongTheme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// covers R-UI-6
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w400dp-h800dp-xhdpi")
class LicenceScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun theTextIsLoadedAndShown() {
        var back = 0
        compose.setContent { UltimateMahjongTheme { LicenceScreen(Licence.Gpl3) { back++ } } }

        compose.waitUntil(timeoutMillis = 30_000) {
            compose.onAllNodesWithText("GNU GENERAL PUBLIC LICENSE", substring = true).fetchSemanticsNodes()
                .isNotEmpty()
        }
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        val file = File("build/outputs/screenshots/licence-portrait-light.png")
        file.parentFile!!.mkdirs()
        file.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }

        compose.onNodeWithText("Back").performClick()
        assertEquals(1, back)
    }
}
