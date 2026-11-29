// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.path

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.qtekfun.ultimatemahjong.PHONE
import com.qtekfun.ultimatemahjong.PHONE_DARK
import com.qtekfun.ultimatemahjong.PHONE_LAND
import com.qtekfun.ultimatemahjong.data.SolvedLevel
import com.qtekfun.ultimatemahjong.savePicture
import com.qtekfun.ultimatemahjong.ui.theme.UltimateMahjongTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val A_DAY = 86_400_000L
private const val NOVEMBER_2026 = 1_794_000_000_000L

// covers R-MODE-3 R-UI-4
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = PHONE)
class PathListScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val levels = (30 downTo 1).map { SolvedLevel(it, NOVEMBER_2026 + it * A_DAY) }
    private val played = mutableListOf<Int>()
    private var backs = 0

    private fun show(solved: List<SolvedLevel>?) = compose.setContent {
        UltimateMahjongTheme { PathListScreen(solved, onPlay = { played += it }, onBack = { backs++ }) }
    }

    @Test
    fun aLevelCanBePlayedAgain() {
        show(levels)

        compose.onNodeWithText("Level 29").performClick()
        compose.onNodeWithText("Back").performClick()

        assertEquals(listOf(29), played)
        assertEquals(1, backs)
        savePicture("portrait-light")
    }

    @Test
    fun anEmptyListSaysWhatItIsFor() {
        show(emptyList())

        compose.onNodeWithText("The levels you solve on the path", substring = true).assertIsDisplayed()
    }

    @Test
    fun nothingIsClaimedWhileTheListIsRead() {
        show(null)

        compose.onNodeWithText("Solved levels").assertIsDisplayed()
        compose.onNodeWithText("The levels you solve on the path", substring = true).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun dark() {
        show(levels)
        savePicture("portrait-dark")
    }

    @Test
    @Config(qualifiers = PHONE_LAND)
    fun landscape() {
        show(levels)
        compose.onNodeWithText("Level 30").assertIsDisplayed()
        savePicture("landscape-light")
    }

    @Test
    @Config(qualifiers = "es-$PHONE")
    fun spanish() {
        show(levels)
        compose.onNodeWithText("Niveles resueltos").assertIsDisplayed()
        compose.onNodeWithText("Nivel 30").assertIsDisplayed()
        savePicture("portrait-es")
    }

    private fun savePicture(name: String) = compose.savePicture("path-$name")
}
