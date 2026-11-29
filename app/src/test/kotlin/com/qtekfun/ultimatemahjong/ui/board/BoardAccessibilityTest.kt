// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.board

import android.view.View
import android.view.accessibility.AccessibilityManager
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.unit.dp
import com.qtekfun.ultimatemahjong.engine.format.validation.LayoutImport
import com.qtekfun.ultimatemahjong.engine.format.validation.LayoutImportResult
import com.qtekfun.ultimatemahjong.engine.model.Board
import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.engine.model.Layout
import com.qtekfun.ultimatemahjong.engine.model.Position
import com.qtekfun.ultimatemahjong.engine.model.TileSet
import com.qtekfun.ultimatemahjong.engine.rules.TilePair
import com.qtekfun.ultimatemahjong.engine.rules.Topology
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val BOARD_WIDTH_DP = 400
private const val BOARD_HEIGHT_DP = 600

// covers R-UI-5
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w400dp-h800dp-xhdpi")
class BoardAccessibilityTest {
    @get:Rule
    val compose = createComposeRule()

    private val taps = mutableListOf<Int>()
    private val present = mutableStateOf(TileSet(0))
    private val marks = mutableStateOf(BoardMarks())

    private val turtle: Board by lazy {
        val text = RuntimeEnvironment.getApplication().assets.open("layouts/classic/turtle.json")
            .bufferedReader().readText()
        val layout = (LayoutImport.read(text) as LayoutImportResult.Success).layout
        Board(layout, List(layout.size) { Face.entries[it % Face.entries.size] })
    }

    private fun show(board: Board) {
        present.value = TileSet.full(board.size)
        compose.setContent {
            BoardView(
                BoardContent(board, present.value, marks.value),
                onTap = { taps += it },
                modifier = Modifier.size(BOARD_WIDTH_DP.dp, BOARD_HEIGHT_DP.dp)
            )
        }
    }

    /** B1 D1 D1 B1 in a row: only the ends are free. */
    private val row = Board(
        Layout(List(4) { Position(it * 2, 0, 0) }),
        listOf(Face.B1, Face.D1, Face.D1, Face.B1)
    )

    private val tileNodes = SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)

    private fun tiles(): List<SemanticsNode> =
        compose.onAllNodes(tileNodes, useUnmergedTree = true).fetchSemanticsNodes()

    private fun SemanticsNode.description() = config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString()

    private fun descriptions() = tiles()
        .sortedBy { it.config[SemanticsProperties.TraversalIndex] }
        .map { it.description() }

    private fun news() = compose.onNodeWithTag(BOARD_NEWS_TAG).fetchSemanticsNode().description()!!
        .replace("​", "")

    private fun change(block: () -> Unit) {
        compose.runOnUiThread(block)
        compose.waitForIdle()
    }

    @Test
    fun everyPresentTileIsNamedWithItsStateInReadingOrder() {
        show(row)

        assertEquals(
            listOf("Bamboo 1, free", "Dots 1, blocked", "Dots 1, blocked", "Bamboo 1, free"),
            descriptions()
        )
        assertEquals("", news())
    }

    @Test
    @Config(qualifiers = "es-w400dp-h800dp-xhdpi")
    fun theNamesFollowTheLanguage() {
        show(row)

        assertEquals("Bambú 1, libre", descriptions().first())
        assertEquals("Círculos 1, bloqueada", descriptions()[1])
    }

    /** Matching tiles are drawn alike, so they are called alike. */
    @Test
    fun flowersAndSeasonsHaveNoNameOfTheirOwn() {
        val faces = listOf(Face.F1, Face.F4, Face.S2, Face.S3)
        show(Board(row.layout, faces))

        assertEquals(
            listOf("Flower, free", "Flower, blocked", "Season, blocked", "Season, free"),
            descriptions()
        )
    }

    @Test
    fun activatingANodeTapsItsTile() {
        show(row)

        tiles().forEach { node ->
            change { node.config[SemanticsActions.OnClick].action!!.invoke() }
        }

        assertEquals(setOf(0, 1, 2, 3), taps.toSet())
        assertEquals(4, taps.size)
    }

    @Test
    fun removedTilesDisappearAndTheRestBecomeFree() {
        show(row)

        change {
            present.value = TileSet.full(4).apply {
                remove(0)
                remove(3)
            }
        }

        assertEquals(listOf("Dots 1, free", "Dots 1, free"), descriptions())
        assertEquals("Pair removed: Bamboo 1 and Bamboo 1", news())

        change { present.value = TileSet.full(4) }

        assertEquals(4, tiles().size)
        assertEquals("Tiles back on the board", news())
    }

    @Test
    fun selectionBlockedTapsAndHintsAreSaid() {
        show(row)

        change { marks.value = BoardMarks(selected = 0) }
        assertEquals("Selected: Bamboo 1", news())
        val selected = tiles().filter { it.config.getOrNull(SemanticsProperties.Selected) == true }
        assertEquals(1, selected.size)
        assertEquals("deselect", selected.single().config[SemanticsActions.OnClick].label)

        change { marks.value = BoardMarks() }
        assertEquals("Selection cleared", news())

        change { marks.value = BoardMarks(shake = Shake(1, 1)) }
        assertEquals("Blocked: Dots 1", news())
        val first = compose.onNodeWithTag(BOARD_NEWS_TAG).fetchSemanticsNode().description()
        change { marks.value = BoardMarks(shake = Shake(1, 2)) }
        // The same sentence again still counts as a change, so that it is announced again.
        assertEquals("Blocked: Dots 1", news())
        assertNotEquals(first, compose.onNodeWithTag(BOARD_NEWS_TAG).fetchSemanticsNode().description())

        assertTrue(descriptions().none { it!!.endsWith("hint") })
        change { marks.value = BoardMarks(hint = TilePair(0, 3)) }
        assertEquals("Hint: Bamboo 1 and Bamboo 1", news())
        assertEquals(2, descriptions().count { it == "Bamboo 1, free, hint" })
    }

    @Test
    fun aCoveredFaceIsNotNamed() {
        // A tile lies exactly on the first one.
        val stack = Board(
            Layout(listOf(Position(0, 0, 0), Position(0, 0, 1), Position(6, 0, 0))),
            listOf(Face.C3, Face.DR, Face.WE)
        )
        show(stack)

        assertEquals(listOf("Red dragon, free", "Covered tile, blocked", "East wind, free"), descriptions())

        change { present.value = TileSet.full(3).apply { remove(1) } }

        assertTrue("Characters 3, free" in descriptions())
    }

    @Test
    fun nodesLieOverTheirTilesAlsoWhenZoomed() {
        show(row)
        val area = with(compose.density) { Size(BOARD_WIDTH_DP.dp.toPx(), BOARD_HEIGHT_DP.dp.toPx()) }
        val front = BoardGeometry(row.layout, area).front(0)
        val node = tiles().first { it.layoutInfo.isPlaced && it.boundsInRoot.left < front.left + 1 }
        assertEquals(front.left, node.boundsInRoot.left, 1f)
        assertEquals(front.top, node.boundsInRoot.top, 1f)
        assertEquals(front.width, node.boundsInRoot.width, 1f)

        compose.onNodeWithTag(BOARD_TAG).performTouchInput {
            pinch(
                center - Offset(50f, 0f),
                center - Offset(200f, 0f),
                center + Offset(50f, 0f),
                center + Offset(200f, 0f)
            )
        }
        compose.waitForIdle()

        val zoomed = tiles().maxOf { it.boundsInRoot.width }
        assertTrue("$zoomed", zoomed > front.width * 1.5f)
        assertTrue(taps.isEmpty())
    }

    /**
     * Android leaves out of the accessibility tree what is wholly covered. That may only happen to tiles under other
     * tiles, of which nothing shows: enlarged touch targets would also lose tiles that lie open.
     */
    @Test
    fun androidOffersEveryTileOfTheTurtleThatNothingLiesOn() {
        val manager = RuntimeEnvironment.getApplication().getSystemService(AccessibilityManager::class.java)
        shadowOf(manager).setEnabled(true)
        shadowOf(manager).setTouchExplorationEnabled(true)
        show(turtle)

        val view: View = (compose.onRoot().fetchSemanticsNode().root as ViewRootForTest).view
        val provider = compose.runOnUiThread { view.accessibilityNodeProvider }
        // The nodes are in drawing order, as the tiles of the geometry are.
        val area = with(compose.density) { Size(BOARD_WIDTH_DP.dp.toPx(), BOARD_HEIGHT_DP.dp.toPx()) }
        val nodes = BoardGeometry(turtle.layout, area).drawOrder.zip(tiles()).toMap()
        val topology = Topology(turtle.layout)
        val full = TileSet.full(turtle.size)
        val open = full.filter { index -> topology.above(index).isEmpty() }
        val missing = compose.runOnUiThread {
            open.filter { provider.createAccessibilityNodeInfo(nodes.getValue(it).id) == null }
        }

        assertEquals(turtle.size, nodes.size)
        assertTrue(open.containsAll(topology.freeTiles(full).toList()))
        assertEquals(emptyList<Int>(), missing)
        assertEquals(1, compose.onAllNodesWithTag(BOARD_NEWS_TAG).fetchSemanticsNodes().size)
    }

    @Test
    fun theNewsAreOnlyAboutWhatChanged() {
        val full = TileSet.full(4)
        val still = Spoken(full, null, null, null)

        assertNull(boardNews(still, still))
        // The hint going away with the next move is not news.
        assertNull(boardNews(still.copy(hint = TilePair(0, 3)), still))
        assertNull(boardNews(still.copy(shake = Shake(1, 1)), still.copy(shake = Shake(1, 1))))
    }

    @Test
    fun onlyTilesMostlyUnderOthersCountAsHidden() {
        // Half a tile to the side: part of the lower face still shows.
        val half = Layout(listOf(Position(0, 0, 0), Position(1, 0, 1)))
        val geometry = BoardGeometry(half, Size(800f, 800f))

        assertTrue(hiddenTiles(geometry, Topology(half), TileSet.full(2)).isEmpty())

        val whole = Layout(listOf(Position(0, 0, 0), Position(0, 0, 1)))
        val over = BoardGeometry(whole, Size(800f, 800f))
        assertEquals(setOf(0), hiddenTiles(over, Topology(whole), TileSet.full(2)))
        assertTrue(hiddenTiles(over, Topology(whole), TileSet.full(2).apply { remove(1) }).isEmpty())
    }
}
