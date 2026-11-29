// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong

import android.app.Activity
import android.content.Intent
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ActivityScenario
import com.qtekfun.ultimatemahjong.ui.io.FILES_LIST_TAG
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val BACKUP = """{"format":"ultimatemahjong-backup","formatVersion":1,""" +
    """"path":{"currentLevel":7,"highestSolved":6,"solved":[{"level":6,"solvedAt":1000}]}}"""

// covers R-EXP-6
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = PHONE)
class BackupFlowTest {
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

    private fun press(button: String) {
        compose.onNodeWithTag(FILES_LIST_TAG).performScrollToNode(hasText(button))
        compose.onNodeWithText(button).performClick()
        compose.waitForIdle()
    }

    @Test
    fun aBackupIsRestoredAfterAsking() {
        openFiles()
        press("Restore backup")
        app.scenario.onActivity {
            val shadow = shadowOf(it)
            val picker = shadow.nextStartedActivityForResult.intent
            val uri = FakeDocuments.holding("backup.json", BACKUP)
            shadow.receiveResult(picker, Activity.RESULT_OK, Intent().setData(uri))
        }
        app.waitFor("Replace your data?")
        compose.onNodeWithText("Path level in the backup: 7.").assertExists()

        compose.onNodeWithText("Replace").performClick()

        app.waitFor("The backup has been restored.")
        compose.onNodeWithText("OK").performClick()
        compose.onNodeWithText("Back").performClick()
        app.waitFor("Continue path (level 7)")
    }

    @Test
    fun aBackupIsExportedLikeAnyOtherFile() {
        openFiles()

        press("Export backup")

        app.waitFor("Save to a file")
    }
}
