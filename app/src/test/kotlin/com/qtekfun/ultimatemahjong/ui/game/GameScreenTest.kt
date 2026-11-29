// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.game

import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qtekfun.ultimatemahjong.data.NewGame
import com.qtekfun.ultimatemahjong.engine.model.Board
import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.engine.model.Layout
import com.qtekfun.ultimatemahjong.engine.model.Position
import com.qtekfun.ultimatemahjong.engine.rules.GameAction
import com.qtekfun.ultimatemahjong.engine.rules.GameStatus
import com.qtekfun.ultimatemahjong.engine.rules.TilePair
import com.qtekfun.ultimatemahjong.engine.rules.UndoPolicy
import com.qtekfun.ultimatemahjong.engine.solve.ExactSolver
import com.qtekfun.ultimatemahjong.engine.solve.NodeBudget
import com.qtekfun.ultimatemahjong.engine.solve.SolveResult
import com.qtekfun.ultimatemahjong.ui.board.BOARD_TAG
import com.qtekfun.ultimatemahjong.ui.board.BoardGeometry
import java.time.Duration
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowSystemClock

/** A row of touching tiles: only the two ends are free. */
internal fun rowOf(vararg faces: Face) = Board(Layout(List(faces.size) { Position(it * 2, 0, 0) }), faces.toList())

// covers R-GAME-1 R-GAME-2 R-GAME-4 R-HELP-1 R-HELP-3 R-AA-3
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w400dp-h800dp-xhdpi")
class GameScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var model: GameViewModel

    private fun show(board: Board, undoPolicy: UndoPolicy = UndoPolicy.Unlimited) {
        model = GameViewModel({ _: NewGame -> board }, undoPolicy, Dispatchers.Main.immediate)
        model.play(board)
        val actions = GameActions(
            model::tap,
            model::hint,
            { model.act(GameAction.Undo) },
            { model.act(GameAction.Redo) },
            { model.act(GameAction.Restart) },
            model::exit
        )
        compose.setContent {
            val state by model.state.collectAsStateWithLifecycle()
            GameScreen(state, actions)
        }
    }

    private val playing get() = model.state.value as GameUiState.Playing

    private fun tapTile(index: Int) {
        val node = compose.onNodeWithTag(BOARD_TAG)
        val size = node.fetchSemanticsNode().size
        val geometry = BoardGeometry(playing.game.deal.board.layout, Size(size.width.toFloat(), size.height.toFloat()))
        node.performTouchInput { click(geometry.front(index).center) }
        compose.mainClock.advanceTimeBy(600)
    }

    /** B1 D1 D1 B1: the ends match, and so do the middle tiles once the ends are gone. */
    private val nested = rowOf(Face.B1, Face.D1, Face.D1, Face.B1)

    @Test
    fun matchingTilesAreRemovedAndTheLastPairSolvesTheLevel() {
        show(nested)

        tapTile(0)
        assertEquals(0, playing.game.selected)
        tapTile(3)
        assertEquals(listOf(1, 2), playing.game.present.toList())
        tapTile(1)
        tapTile(2)

        assertEquals(GameStatus.Won, playing.game.status)
    }

    @Test
    fun aMismatchMovesTheSelection() {
        show(rowOf(Face.B1, Face.C1, Face.C1, Face.D1))

        tapTile(0)
        tapTile(3)

        assertEquals(3, playing.game.selected)
        assertEquals(4, playing.game.present.size)
    }

    @Test
    fun aBlockedTileOnlyShakes() {
        show(nested)

        tapTile(0)
        tapTile(1)

        assertEquals(0, playing.game.selected)
        assertEquals(1, playing.shake?.index)
    }

    @Test
    fun aHintAppearsOnlyWhenAskedAndIsCounted() {
        show(nested)
        assertEquals(null, playing.game.hint)

        compose.onNodeWithText("Hint").performClick()
        compose.waitForIdle()

        assertEquals(TilePair(0, 3), playing.game.hint)
        assertEquals(1, playing.game.hintsUsed)
    }

    @Test
    fun undoAndRedoFollowTheGame() {
        show(nested)
        compose.onNodeWithText("Undo").assertIsNotEnabled()
        tapTile(0)
        tapTile(3)

        compose.onNodeWithText("Undo").assertIsEnabled().performClick()
        assertEquals(4, playing.game.present.size)
        compose.onNodeWithText("Redo").assertIsEnabled().performClick()
        assertEquals(2, playing.game.present.size)
    }

    @Test
    fun withUndoOffThereAreNoUndoButtons() {
        show(nested, UndoPolicy.Off)

        compose.onNodeWithText("Undo").assertDoesNotExist()
        compose.onNodeWithText("Redo").assertDoesNotExist()
    }

    @Test
    fun withNoPairsLeftTheDialogOffersUndoRestartAndExit() {
        show(rowOf(Face.B1, Face.C1, Face.D1, Face.C1, Face.D1, Face.B1))
        compose.onNodeWithText("No pairs left").assertDoesNotExist()

        tapTile(0)
        tapTile(5)

        assertEquals(GameStatus.Stuck, playing.game.status)
        compose.onNodeWithText("No pairs left").assertIsDisplayed()
        compose.onNodeWithText("Restart level").assertIsDisplayed()
        // The dialog and the control bar both have an exit button; the dialog's is the last one.
        compose.onAllNodesWithText("Undo").onLast().performClick()
        compose.onNodeWithText("No pairs left").assertDoesNotExist()
        assertEquals(6, playing.game.present.size)
    }

    // covers R-GAME-4 R-HELP-1
    @Test
    fun aPositionThatCannotBeWonIsNotSpokenOfWhilePairsRemain() {
        // Only one line of play, and it ends with four tiles and no pair.
        val board = rowOf(Face.B2, Face.B1, Face.C1, Face.D1, Face.C1, Face.D1, Face.B1, Face.B2)
        assertEquals(SolveResult.Unsolvable, ExactSolver(board).solve(NodeBudget.HINT))
        show(board)
        tapTile(0)
        tapTile(7)
        val before = playing

        ShadowSystemClock.advanceBy(Duration.ofMinutes(10))
        compose.mainClock.advanceTimeBy(Duration.ofMinutes(10).toMillis())
        compose.waitForIdle()

        assertEquals(before, playing)
        assertEquals(GameStatus.Playing, playing.game.status)
        assertEquals(null, playing.game.hint)
        assertEquals(0, playing.game.hintsUsed)
        compose.onNode(isDialog()).assertDoesNotExist()
    }

    // covers R-GAME-4
    @Test
    fun withUndoOffTheStuckDialogDoesNotOfferIt() {
        show(rowOf(Face.B1, Face.C1, Face.D1, Face.C1, Face.D1, Face.B1), UndoPolicy.Off)

        tapTile(0)
        tapTile(5)

        compose.onNodeWithText("No pairs left").assertIsDisplayed()
        compose.onNodeWithText("Restart level").assertIsDisplayed()
        compose.onNodeWithText("Undo").assertDoesNotExist()
    }

    @Test
    fun restartAsksFirst() {
        show(nested)
        tapTile(0)
        tapTile(3)

        compose.onNodeWithText("Restart").performClick()
        compose.onNodeWithText("Cancel").performClick()
        assertEquals(2, playing.game.present.size)
        compose.onNodeWithText("Restart").performClick()
        compose.onNodeWithText("Start again").performClick()

        assertEquals(4, playing.game.present.size)
    }

    @Test
    fun exitCloses() {
        show(nested)

        compose.onNodeWithText("Exit").performClick()

        assertEquals(GameUiState.Idle(canContinue = true), model.state.value)
    }

    @Test
    fun aNewGameIsGeneratedOffTheMainThreadThenShown() {
        show(nested)
        compose.runOnUiThread { model.newGame(NewGame(difficulty = 1, seed = 1)) }
        compose.waitForIdle()

        assertNotNull(playing)
    }
}
