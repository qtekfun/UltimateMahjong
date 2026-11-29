// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.about

import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.qtekfun.ultimatemahjong.BuildConfig
import com.qtekfun.ultimatemahjong.ui.theme.UltimateMahjongTheme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val PORTRAIT = "w400dp-h800dp-xhdpi"
private const val WHOLE = "w400dp-h1500dp-xhdpi"

// covers R-UI-6
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = PORTRAIT)
class AboutScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val licences = mutableListOf<Licence>()
    private val opened = mutableListOf<String>()

    private fun show(browser: (String) -> Unit = { opened += it }) {
        val handler = object : UriHandler {
            override fun openUri(uri: String) = browser(uri)
        }
        compose.setContent {
            CompositionLocalProvider(LocalUriHandler provides handler) {
                UltimateMahjongTheme { AboutScreen(onBack = {}, onLicence = { licences += it }) }
            }
        }
    }

    private fun node(text: String) = compose.onNodeWithText(text, substring = true)

    private fun click(text: String) = node(text).performScrollTo().performClick()

    private fun picture(name: String) {
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        val file = File("build/outputs/screenshots/$name.png")
        file.parentFile!!.mkdirs()
        file.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
    }

    @Test
    fun theVersionAndTheCreditsAreShown() {
        show()

        node("Version ${BuildConfig.VERSION_NAME}").assertIsDisplayed()
        listOf("KMahjongg", "GNOME Mahjongg", "Noto Serif CJK", "Okio", "Protocol Buffers", SOURCE_URL).forEach {
            node(it).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun everyLicenceCanBeOpened() {
        show()

        click("Read the licence")
        click("Noto Serif CJK")
        click("Android Jetpack")
        click("Protocol Buffers")

        assertEquals(listOf(Licence.Gpl3, Licence.Ofl, Licence.Apache2, Licence.Bsd3Protobuf), licences)
    }

    @Test
    fun theSourceOpensInTheBrowser() {
        show()

        click("Source code")

        assertEquals(listOf(SOURCE_URL), opened)
    }

    @Test
    fun withoutABrowserNothingBreaks() {
        show { throw IllegalArgumentException("no browser") }

        click("Source code")

        node(SOURCE_URL).assertIsDisplayed()
    }

    @Test
    fun theLicenceTextsAreBundled() {
        val assets = RuntimeEnvironment.getApplication().assets
        val starts = Licence.entries.associateWith { licence ->
            paragraphs(assets.open("licenses/${licence.asset}").bufferedReader().use { it.readText() })
        }

        assertTrue(starts.getValue(Licence.Gpl3).first().startsWith("GNU GENERAL PUBLIC LICENSE"))
        assertTrue(starts.getValue(Licence.Apache2).first().startsWith("Apache License"))
        assertTrue(starts.getValue(Licence.Bsd3Protobuf).first().startsWith("Copyright 2008 Google"))
        assertTrue(starts.getValue(Licence.Ofl).any { "SIL OPEN FONT LICENSE" in it })
    }

    @Test
    fun linesAreJoinedIntoParagraphs() {
        assertEquals(
            listOf("Title", "one two", "* first item goes on", "* second", "3) third"),
            paragraphs("  Title\n\n\none\ntwo\n\n  * first item\ngoes on\n  * second\n3) third\n")
        )
    }

    @Test
    fun portraitPicture() {
        show()
        picture("about-portrait-light")
    }

    @Test
    @Config(qualifiers = WHOLE)
    fun wholePicture() {
        show()
        picture("about-whole-light")
    }

    @Test
    @Config(qualifiers = "es-w400dp-h1600dp-night-xhdpi")
    fun darkSpanishPicture() {
        show()
        picture("about-whole-es-dark")
    }

    @Test
    @Config(qualifiers = "w800dp-h360dp-land-xhdpi")
    fun landscapePicture() {
        show()
        picture("about-landscape-light")
    }
}
