// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.qtekfun.ultimatemahjong.ui.board.BOARD_TAG
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w400dp-h800dp-xhdpi")
class MainActivityTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun waitForBoard() = compose.waitUntil(timeoutMillis = 30_000) {
        compose.onAllNodesWithTag(BOARD_TAG).fetchSemanticsNodes().isNotEmpty()
    }

    @Test
    fun startsAGameOnTheTurtleAndComesBack() {
        compose.onNodeWithText("Turtle").performClick()
        compose.onNodeWithText("Play").performClick()
        waitForBoard()
        compose.onNodeWithText("Hint").assertIsDisplayed()

        compose.onNodeWithText("Exit").performClick()

        compose.onNodeWithText("Play").assertIsDisplayed()
    }
}
