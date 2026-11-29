// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.board

import android.graphics.Bitmap
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.unit.dp
import com.qtekfun.ultimatemahjong.engine.difficulty.Hardness
import com.qtekfun.ultimatemahjong.engine.format.validation.LayoutImport
import com.qtekfun.ultimatemahjong.engine.format.validation.LayoutImportResult
import com.qtekfun.ultimatemahjong.engine.generate.LevelGenerator
import com.qtekfun.ultimatemahjong.engine.generate.LevelRequest
import com.qtekfun.ultimatemahjong.engine.model.Board
import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.engine.model.TileSet
import com.qtekfun.ultimatemahjong.engine.rules.TilePair
import com.qtekfun.ultimatemahjong.engine.rules.Topology
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// covers R-GAME-6
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w400dp-h800dp-xhdpi")
class BoardViewTest {
    @get:Rule
    val compose = createComposeRule()

    private val turtle: Board by lazy {
        val text = RuntimeEnvironment.getApplication().assets.open("layouts/classic/turtle.json")
            .bufferedReader().readText()
        val layout = (LayoutImport.read(text) as LayoutImportResult.Success).layout
        LevelGenerator { _, _, _, _, _ ->
            Hardness(0.0, 0.0, 0.0, 0, 1)
        }.generate(LevelRequest(7, 20, layout = layout)).board
    }

    private val taps = mutableListOf<Int>()
    private val present = mutableStateOf(TileSet(0))
    private val marks = mutableStateOf(BoardMarks())

    private fun show(style: BoardStyle = BoardStyle()) {
        present.value = TileSet.full(turtle.size)
        compose.setContent {
            BoardView(
                BoardContent(turtle, present.value, marks.value),
                onTap = { taps += it },
                modifier = Modifier.size(400.dp, 600.dp).felt(style.colors),
                style = style
            )
        }
    }

    // 400 x 600 dp at xhdpi.
    private val geometry by lazy { BoardGeometry(turtle.layout, Size(800f, 1200f)) }

    /** Computed apart from the renderer: the highest layer, then the last drawn. */
    private fun topmostAt(point: Offset, present: TileSet): Int? = present
        .filter { geometry.front(it).contains(point) }
        .maxByOrNull { turtle.layout.positions[it].z * 1000 + geometry.drawOrder.indexOf(it) }

    private fun click(point: Offset) {
        compose.onNodeWithTag(BOARD_TAG).performTouchInput { click(point) }
        compose.mainClock.advanceTimeBy(500)
    }

    @Test
    fun tappingAnyTileSelectsTheTopmostOneUnderTheFinger() {
        show()
        // A point near the lower right corner, which upper layers do not reach on exposed tiles.
        val expected = mutableListOf<Int>()
        for (index in 0 until turtle.size) {
            val front = geometry.front(index)
            val point = Offset(front.left + front.width * 0.7f, front.top + front.height * 0.7f)
            expected += topmostAt(point, present.value)!!
            click(point)
        }

        assertEquals(expected, taps)
        assertEquals("every top tile can be hit", true, taps.toSet().size > 60)
    }

    @Test
    fun removedTilesAreNotHit() {
        show()
        val top = (0 until turtle.size).maxBy { turtle.layout.positions[it].z }
        val point = geometry.front(top).center
        click(point)
        present.value = TileSet.full(turtle.size).apply { remove(top) }
        compose.waitForIdle()
        click(point)

        assertEquals(top, taps[0])
        assertNotEquals(top, taps[1])
    }

    @Test
    fun zoomedTapsStillFindTheTile() {
        show()
        compose.onNodeWithTag(BOARD_TAG).performTouchInput {
            pinch(
                center - Offset(50f, 0f),
                center - Offset(200f, 0f),
                center + Offset(50f, 0f),
                center + Offset(200f, 0f)
            )
        }
        compose.mainClock.advanceTimeBy(500)
        click(Offset(400f, 600f))

        assertEquals(1, taps.size)
    }

    @Test
    fun rendersTheTurtleWithMarksAndSavesAPicture() {
        show()
        val free = com.qtekfun.ultimatemahjong.engine.rules.Topology(turtle.layout).freeTiles(present.value)
        marks.value = BoardMarks(selected = free.first(), hint = TilePair(free[1], free[2]), shake = Shake(free[3], 1))
        compose.mainClock.advanceTimeBy(1000)

        val picture = compose.onNodeWithTag(BOARD_TAG).captureToImage().asAndroidBitmap()
        val file = File("build/outputs/screenshots/turtle.png")
        file.parentFile!!.mkdirs()
        file.outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }

        assertEquals(800, picture.width)
    }

    private fun save(name: String): Bitmap {
        val picture = compose.onNodeWithTag(BOARD_TAG).captureToImage().asAndroidBitmap()
        val file = File("build/outputs/screenshots/$name.png")
        file.parentFile!!.mkdirs()
        file.outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return picture
    }

    @Test
    fun rendersTheDarkThemeWithBlockedTilesDimmed() {
        show(BoardStyle(TileTheme.Dark, dimBlocked = true))

        assertEquals(800, save("turtle-dark-dimmed").width)
    }

    @Test
    fun rendersTheHighContrastTheme() {
        show(BoardStyle(TileTheme.HighContrast))

        assertEquals(800, save("turtle-high-contrast").width)
    }

    @Test
    fun onlyTilesThatCannotBeTakenCountAsBlocked() {
        val topology = Topology(turtle.layout)
        val full = TileSet.full(turtle.size)

        val dimmed = blocked(topology, full)

        assertEquals(turtle.size - topology.freeTiles(full).size, dimmed.size)
        assertEquals(true, topology.freeTiles(full).none { it in dimmed })
    }

    @Test
    fun highContrastAlwaysShowsIndexLabels() {
        assertEquals(true, BoardStyle(TileTheme.HighContrast).labelled)
        assertEquals(false, BoardStyle(TileTheme.Classic).labelled)
        assertEquals(true, BoardStyle(TileTheme.Classic, indexLabels = true).labelled)
        // One label per group of matching tiles: matching tiles read the same and others do not.
        val labels = Face.entries.groupBy({ it.matchClass }, ::indexLabel).values.map { it.toSet().single() }
        assertEquals(Face.entries.map { it.matchClass }.toSet().size, labels.toSet().size)
    }
}
