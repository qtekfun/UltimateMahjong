// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.home

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.qtekfun.ultimatemahjong.ui.theme.UltimateMahjongTheme
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val PORTRAIT = "w400dp-h800dp-xhdpi"
private const val PORTRAIT_DARK = "w400dp-h800dp-night-xhdpi"
private const val LANDSCAPE = "w800dp-h360dp-land-xhdpi"
private const val LANDSCAPE_DARK = "w800dp-h360dp-land-night-xhdpi"

/**
 * Saves pictures of the home screen, to be looked at; CI uploads them. "jade" shows the app's own colours, the others
 * the dynamic colours of the test system.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = PORTRAIT)
class HomeScreenPictureTest {
    @get:Rule
    val compose = createComposeRule()

    private fun picture(name: String, canContinue: Boolean = true, dynamicColor: Boolean = true) {
        val onContinue: () -> Unit = {}
        compose.setContent {
            UltimateMahjongTheme(dynamicColor = dynamicColor) {
                HomeScreen(
                    onFreeMode = {},
                    entries = HomeEntries(onImport = {}, onStatistics = {}),
                    onContinue = onContinue.takeIf { canContinue },
                    path = PathEntry(level = 12, onContinue = {}, onList = {})
                )
            }
        }
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        val file = File("build/outputs/screenshots/home-$name.png")
        file.parentFile!!.mkdirs()
        file.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
    }

    @Test
    fun portraitLight() = picture("portrait-light")

    @Test
    @Config(qualifiers = PORTRAIT_DARK)
    fun portraitDark() = picture("portrait-dark")

    @Test
    @Config(qualifiers = LANDSCAPE)
    fun landscapeLight() = picture("landscape-light")

    @Test
    @Config(qualifiers = LANDSCAPE_DARK)
    fun landscapeDark() = picture("landscape-dark")

    @Test
    fun portraitLightJade() = picture("jade-portrait-light", dynamicColor = false)

    @Test
    @Config(qualifiers = PORTRAIT_DARK)
    fun portraitDarkJade() = picture("jade-portrait-dark", dynamicColor = false)

    @Test
    @Config(qualifiers = LANDSCAPE)
    fun landscapeLightJade() = picture("jade-landscape-light", dynamicColor = false)

    @Test
    @Config(qualifiers = LANDSCAPE_DARK)
    fun landscapeDarkJade() = picture("jade-landscape-dark", dynamicColor = false)

    @Test
    fun nothingToContinue() = picture("jade-portrait-light-new", canContinue = false, dynamicColor = false)

    @Test
    @Config(qualifiers = "es-$PORTRAIT")
    fun spanish() = picture("jade-portrait-es", dynamicColor = false)
}
