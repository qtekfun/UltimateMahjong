// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.stats

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import com.qtekfun.ultimatemahjong.PHONE
import com.qtekfun.ultimatemahjong.PHONE_DARK
import com.qtekfun.ultimatemahjong.PHONE_LAND
import com.qtekfun.ultimatemahjong.PHONE_LAND_DARK
import com.qtekfun.ultimatemahjong.data.GameMode
import com.qtekfun.ultimatemahjong.data.GameRecord
import com.qtekfun.ultimatemahjong.data.GameResult
import com.qtekfun.ultimatemahjong.data.Statistics
import com.qtekfun.ultimatemahjong.savePicture
import com.qtekfun.ultimatemahjong.ui.theme.UltimateMahjongTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// covers R-STAT-2 R-STAT-3 R-UI-4 R-AA-1
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = PHONE)
class StatisticsScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val free = (20L downTo 3L).map {
        aRecord(it, difficulty = 4 + (it.toInt() * 7) % 13)
            .copy(activeMs = it * 31_000, hints = it.toInt() % 3, level = "kept")
    }
    private val path = aRecord(2, mode = GameMode.Path, difficulty = 12).copy(activeMs = 245_000, undos = 2)
    private val classic = aRecord(1, mode = GameMode.Imported, result = GameResult.NoPairs, layoutId = "classic:turtle")
        .copy(level = "kept")
    private val history = free + path + classic

    private val replayed = mutableListOf<GameRecord>()
    private val exported = mutableListOf<GameRecord>()
    private var backs = 0

    private fun show(records: List<GameRecord>? = history, export: Boolean = false) = compose.setContent {
        val onExport: (GameRecord) -> Unit = { exported += it }
        UltimateMahjongTheme {
            StatisticsScreen(
                data = records?.let { StatisticsData(Statistics.of(it), it) },
                layoutNames = mapOf("classic:turtle" to "Turtle"),
                actions = StatisticsActions({ backs++ }, { replayed += it }, onExport.takeIf { export })
            )
        }
    }

    private fun click(text: String) = compose.onNodeWithText(text).performClick()

    private fun scrollTo(text: String) = compose.onNodeWithTag(HISTORY_TAG).performScrollToNode(hasText(text))

    private fun picture(name: String) = compose.savePicture("stats-$name")

    @Test
    fun theOverviewHasTheTotalsTheChartAndTheAverages() {
        show()

        compose.onNodeWithText("Played").assertIsDisplayed()
        compose.onNodeWithText("Difficulty of solved levels").assertIsDisplayed()
        compose.onNodeWithText("The last 19 solved levels", substring = true).assertIsDisplayed()
        compose.onNode(hasContentDescription("Solved levels shown: 19", substring = true)).assertIsDisplayed()
        picture("portrait-light")
        compose.onNodeWithText("Difficulty 11 to 25").performScrollTo().assertIsDisplayed()
        picture("portrait-light-averages")
        click("Back")
        assertEquals(1, backs)
    }

    @Test
    fun tappingTheChartReadsAPoint() {
        show()

        compose.onNodeWithTag(CHART_TAG).performTouchInput { click(centerRight) }

        // The latest point is the one at the right.
        compose.onNodeWithText(": difficulty ${free.first().difficulty}", substring = true).assertIsDisplayed()
        picture("portrait-chosen")
    }

    @Test
    fun theHistoryOffersEveryLevelThatCanBeHadAgain() {
        show()
        click("History")
        picture("portrait-history")

        scrollTo("Level 12")
        compose.onNode(hasContentDescription("Play again: Level 12", substring = true)).performClick()
        scrollTo("Difficulty 5 · Turtle")
        compose.onNodeWithText("No pairs left", substring = true).assertIsDisplayed()
        compose.onNode(hasContentDescription("Play again: Imported level", substring = true)).performClick()

        assertEquals(listOf(path, classic), replayed)
        // Nothing to export with until the app can.
        compose.onNodeWithText("Export").assertDoesNotExist()
    }

    @Test
    fun aLevelThatCanBeMadeAgainCanBeExported() {
        val kept = aRecord(1).copy(level = "kept")
        show(listOf(kept), export = true)
        click("History")

        click("Export")

        assertEquals(listOf(kept), exported)
    }

    @Test
    fun anEntryWhoseLevelCannotBeMadeAgainOffersNothing() {
        val older = aRecord(2, mode = GameMode.Path).copy(generatorVersion = 1)
        show(listOf(older, aRecord(1)), export = true)
        click("History")

        compose.onNodeWithText("Level 5").assertIsDisplayed()
        compose.onNodeWithText("Play again").assertDoesNotExist()
        compose.onNodeWithText("Export").assertDoesNotExist()
        picture("portrait-history-nothing")
    }

    @Test
    fun anEmptyHistorySaysWhatItIsFor() {
        show(emptyList())

        compose.onNodeWithText("The games you solve or give up", substring = true).assertIsDisplayed()
        compose.onNodeWithText("History").assertDoesNotExist()
        picture("portrait-empty")
    }

    @Test
    fun nothingIsClaimedWhileTheHistoryIsRead() {
        show(null)

        compose.onNodeWithText("Statistics").assertIsDisplayed()
        compose.onNodeWithText("The games you solve or give up", substring = true).assertDoesNotExist()
    }

    @Test
    fun nothingSolvedLeavesNoChart() {
        show(listOf(aRecord(1, result = GameResult.Exited)))

        compose.onNodeWithText("Nothing solved yet.").assertIsDisplayed()
        compose.onNodeWithText("Averages of solved levels").assertDoesNotExist()
    }

    @Test
    fun oneSolvedLevelIsAPoint() {
        show(listOf(aRecord(1, difficulty = 1)))

        compose.onNodeWithText("The last solved level.").assertIsDisplayed()
        picture("portrait-one")
    }

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun dark() {
        show()
        picture("portrait-dark")
        click("History")
        picture("portrait-dark-history")
    }

    @Test
    @Config(qualifiers = PHONE_LAND)
    fun landscape() {
        show()
        compose.onNodeWithText("Games").assertIsDisplayed()
        compose.onNodeWithText("Difficulty of solved levels").assertIsDisplayed()
        picture("landscape-light")
        click("History")
        picture("landscape-history")
    }

    @Test
    @Config(qualifiers = PHONE_LAND_DARK)
    fun landscapeDark() {
        show()
        picture("landscape-dark")
    }

    @Test
    @Config(qualifiers = "es-$PHONE")
    fun spanish() {
        show()
        compose.onNodeWithText("Estadísticas").assertIsDisplayed()
        picture("portrait-es")
        click("Historial")
        picture("portrait-es-history")
    }

    @Test
    fun theAxisIsMadeOfWholeNumbersAroundTheValues() {
        assertEquals(4..6, axisRange(listOf(5)))
        assertEquals(0..2, axisRange(listOf(0)))
        assertEquals(1..3, axisRange(listOf(1, 2)))
        assertEquals(3..13, axisRange(listOf(3, 12)))
        assertEquals(0, nearestPoint(5f, 10f, 110f, 11))
        assertEquals(4, nearestPoint(52f, 10f, 110f, 11))
        assertEquals(10, nearestPoint(500f, 10f, 110f, 11))
        assertEquals(0, nearestPoint(50f, 10f, 110f, 1))
    }
}
