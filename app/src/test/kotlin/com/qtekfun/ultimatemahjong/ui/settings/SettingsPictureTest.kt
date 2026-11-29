// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.settings

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.qtekfun.ultimatemahjong.data.AppSettings
import com.qtekfun.ultimatemahjong.data.UndoMode
import com.qtekfun.ultimatemahjong.ui.board.TileTheme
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

/** Tall enough to show the whole list at once. */
private const val WHOLE = "w400dp-h1500dp-xhdpi"
private const val LANDSCAPE = "w800dp-h360dp-land-xhdpi"

/** Saves pictures of the settings screen, to be looked at; CI uploads them. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = PORTRAIT)
class SettingsPictureTest {
    @get:Rule
    val compose = createComposeRule()

    private fun picture(name: String, settings: AppSettings = AppSettings()) {
        compose.setContent {
            UltimateMahjongTheme {
                SettingsScreen(settings, {}, LanguageChoice(AppLanguage.System) {}, onBack = {}, onAbout = {})
            }
        }
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        val file = File("build/outputs/screenshots/settings-$name.png")
        file.parentFile!!.mkdirs()
        file.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
    }

    @Test
    fun portrait() = picture("portrait-light")

    @Test
    @Config(qualifiers = WHOLE)
    fun whole() = picture("whole-light")

    @Test
    @Config(qualifiers = "w400dp-h1500dp-night-xhdpi")
    fun wholeDark() = picture(
        "whole-dark",
        AppSettings(undoMode = UndoMode.Limited, tileTheme = TileTheme.Dark, dimBlocked = true, indexLabels = true)
    )

    @Test
    @Config(qualifiers = "es-$WHOLE")
    fun wholeSpanish() = picture(
        "whole-es",
        AppSettings(undoMode = UndoMode.Limited, tileTheme = TileTheme.HighContrast, tileSound = true)
    )

    @Test
    @Config(qualifiers = LANDSCAPE)
    fun landscape() = picture("landscape-light")

    @Test
    @Config(qualifiers = "es-w800dp-h360dp-land-night-xhdpi")
    fun landscapeDarkSpanish() = picture("landscape-es-dark")

    @Test
    @Config(qualifiers = "es-w320dp-h480dp-xhdpi")
    fun smallSpanish() = picture("small-es")
}
