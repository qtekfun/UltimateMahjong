// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ActivityScenario
import com.qtekfun.ultimatemahjong.ui.io.FILES_LIST_TAG
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val ROW = "[[0,0,0],[2,0,0],[4,0,0],[6,0,0]]"
private const val LEVEL = """{"format":"ultimatemahjong-level","formatVersion":1,"name":"Four in a row",""" +
    """"board":{"positions":$ROW,"tiles":["B1","D1","D1","B1"]}}"""

// covers R-EXP-2 R-EXP-4
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = PHONE)
class ImportFlowTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app by lazy { AppDriver(compose, ActivityScenario.launch(MainActivity::class.java)) }

    @Before
    fun documents() = FakeDocuments.install()

    @After
    fun close() = app.scenario.close()

    private fun openFiles() {
        app.waitFor("Free mode")
        compose.onNodeWithText("Import").performScrollTo().performClick()
        app.waitFor("Import levels")
    }

    /** Presses [button] and answers the file picker it opens with [uri]. */
    private fun pick(button: String, uri: Uri) {
        compose.onNodeWithText(button).performScrollTo().performClick()
        compose.waitForIdle()
        app.scenario.onActivity {
            val shadow = shadowOf(it)
            val picker = shadow.nextStartedActivityForResult.intent
            assertEquals(Intent.ACTION_OPEN_DOCUMENT, picker.action)
            shadow.receiveResult(picker, Activity.RESULT_OK, Intent().setData(uri))
        }
        compose.waitForIdle()
    }

    private fun scrollTo(text: String) = compose.onNodeWithTag(FILES_LIST_TAG).performScrollToNode(hasText(text))

    @Test
    fun anImportedLevelIsListedAndPlayedLikeAFreeLevel() {
        openFiles()

        pick("Import levels", FakeDocuments.holding("row.json", LEVEL))
        app.waitFor("1 level imported.")
        compose.onNodeWithText("OK").performClick()
        scrollTo("Four in a row")
        compose.onNodeWithText("Four in a row").assertIsDisplayed()

        scrollTo("Play")
        compose.onNodeWithText("Play").performClick()
        app.waitForBoard()
        assertEquals("imported", app.playing().origin?.mode)
        assertNull(app.playing().origin?.pathLevel)
        app.solve()
        app.waitFor("Level solved")
        compose.waitForIdle()

        compose.onNodeWithText("Continue").performClick()

        app.waitFor("Import levels")
    }

    @Test
    fun anInvalidFileSaysWhatIsWrong() {
        openFiles()

        pick("Import levels", FakeDocuments.holding("bad.json", "not a level"))

        app.waitFor("This is not a valid JSON file.")
        compose.onNodeWithText("OK").performClick()
        compose.onNodeWithText("This is not a valid JSON file.").assertDoesNotExist()
    }

    @Test
    fun anImportedLevelCanBeDeletedAfterAsking() {
        openFiles()
        pick("Import levels", FakeDocuments.holding("row.json", LEVEL))
        app.waitFor("1 level imported.")
        compose.onNodeWithText("OK").performClick()

        scrollTo("Delete")
        compose.onNodeWithText("Delete").performClick()
        compose.onNodeWithText("Delete “Four in a row”?").assertIsDisplayed()
        compose.onNodeWithText("Cancel").performClick()
        compose.onNodeWithText("Delete").performClick()
        compose.onAllNodes(hasText("Delete"))[1].performClick()

        app.waitFor("Levels you import will be listed here.")
    }

    @Test
    fun aRangeOfPathLevelsIsExportedAsOnePack() {
        openFiles()
        fun field(name: String) = compose.onNode(hasSetTextAction() and hasContentDescription(name))
        scrollTo("Export pack")
        field("To level").performTextReplacement("900")
        compose.onNodeWithText("Export pack").assertIsNotEnabled()
        field("From level").performTextReplacement("899")

        compose.onNodeWithText("Export pack").performClick()
        app.waitFor("Save to a file")

        compose.onNodeWithText("ultimatemahjong-path-899-900.json").assertIsDisplayed()
    }
}
