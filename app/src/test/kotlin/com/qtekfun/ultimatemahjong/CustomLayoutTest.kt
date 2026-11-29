// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ActivityScenario
import com.qtekfun.ultimatemahjong.engine.format.validation.KmahjonggImport
import com.qtekfun.ultimatemahjong.engine.model.Layout
import com.qtekfun.ultimatemahjong.engine.model.Position
import com.qtekfun.ultimatemahjong.ui.io.FILES_LIST_TAG
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Four tiles in a row. */
private const val ROW_LAYOUT = "kmahjongg-layout-v1.1\nw8\nh2\nd1\n12121212\n43434343\n"

// covers R-EXP-5 R-MODE-4
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = PHONE)
class CustomLayoutTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app by lazy { AppDriver(compose, ActivityScenario.launch(MainActivity::class.java)) }

    private val id = "custom:" + KmahjonggImport.id(Layout((0..3).map { Position(it * 2, 0, 0) }))

    @Before
    fun documents() = FakeDocuments.install()

    @After
    fun close() = app.scenario.close()

    private fun click(text: String) = compose.onNodeWithText(text).performScrollTo().performClick()

    private fun importLayout(uri: Uri) {
        app.waitFor("Free mode")
        click("Import")
        app.waitFor("Import a layout")
        click("Import a layout")
        compose.waitForIdle()
        app.scenario.onActivity {
            val shadow = shadowOf(it)
            val picker = shadow.nextStartedActivityForResult.intent
            shadow.receiveResult(picker, Activity.RESULT_OK, Intent().setData(uri))
        }
    }

    private fun scrollTo(text: String) = compose.onNodeWithTag(FILES_LIST_TAG).performScrollToNode(hasText(text))

    private fun playOnIt() {
        click("Free mode")
        app.waitFor("Play")
        click("Classic")
        app.waitFor("Mine")
        compose.onNodeWithText("Your layout").assertIsDisplayed()
        compose.onNodeWithText("Mine").performClick()
        app.waitFor("Change")
        click("Play")
        app.waitForBoard()
    }

    @Test
    fun anImportedLayoutIsPlayedInFreeModeAndComesBackToTheSetup() {
        importLayout(FakeDocuments.holding("Mine.layout", ROW_LAYOUT))
        app.waitFor("Layout imported. It is in the list of layouts of free mode.")
        compose.onNodeWithText("OK").performClick()
        scrollTo("Your layouts")
        scrollTo("Mine")
        compose.onNodeWithText("Back").performClick()
        app.waitFor("Free mode")

        playOnIt()

        assertEquals(id, app.playing().origin?.layout)
        assertEquals(4, app.playing().game.deal.board.size)
        app.solve()
        app.waitFor("Level solved")
        compose.waitForIdle()
        compose.onNodeWithText("Continue").performClick()
        // The setup still has the layout chosen.
        app.waitFor("Mine")
    }

    @Test
    fun aDeletedLayoutIsNoLongerChosen() {
        importLayout(FakeDocuments.holding("Mine.layout", ROW_LAYOUT))
        app.waitFor("Layout imported. It is in the list of layouts of free mode.")
        compose.onNodeWithText("OK").performClick()
        compose.onNodeWithText("Back").performClick()
        app.waitFor("Free mode")
        playOnIt()
        compose.onNodeWithText("Exit").performClick()
        app.waitFor("Free mode")

        click("Import")
        app.waitFor("Import a layout")
        scrollTo("Delete")
        compose.onNodeWithText("Delete").performClick()
        compose.onAllNodes(hasText("Delete"))[1].performClick()
        compose.waitUntil(timeoutMillis = 30_000) {
            compose.onAllNodes(hasText("Mine")).fetchSemanticsNodes().isEmpty()
        }
        compose.onNodeWithText("Back").performClick()
        app.waitFor("Free mode")
        click("Free mode")
        app.waitFor("Play")
        compose.waitForIdle()

        compose.waitUntil(timeoutMillis = 30_000) {
            compose.onAllNodes(hasText("Change")).fetchSemanticsNodes().isEmpty()
        }
        compose.onNodeWithText("Mine").assertDoesNotExist()
    }

    @Test
    fun aWrongFileSaysWhatIsWrong() {
        importLayout(FakeDocuments.holding("bad.layout", "kmahjongg-layout-v1.1\n"))

        app.waitFor("The width, height or depth of the layout is missing.")
    }
}
