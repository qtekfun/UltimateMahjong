// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.board

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.qtekfun.ultimatemahjong.R
import com.qtekfun.ultimatemahjong.engine.rules.Topology
import kotlin.math.roundToInt

internal const val BOARD_NEWS_TAG = "board-news"

/** An invisible character: it makes a sentence said twice in a row count as a change. */
private const val AGAIN = "​"

/** Where the tiles are and what covers what; the same while the layout and the screen do not change. */
internal class BoardGrid(val geometry: BoardGeometry, val topology: Topology) {
    val order = readingOrder(topology)
}

/**
 * The board for screen readers and switch access (R-UI-5), which cannot see into the canvas: one empty node over each
 * present tile, and one that says what has just happened. Nothing here is drawn or takes touches.
 *
 * The nodes change only with the game. Zoom and pan move them all together in the layer phase, so that the animations
 * and gestures of the board recompose nothing here.
 */
@Composable
internal fun BoardSemantics(
    content: BoardContent,
    grid: BoardGrid,
    viewport: () -> BoardViewport,
    onTap: (Int) -> Unit
) {
    val resources = LocalResources.current
    val present = content.present
    val hidden = remember(grid, present) { hiddenTiles(grid.geometry, grid.topology, present) }
    val name: (Int) -> String = { index ->
        if (index in hidden) {
            resources.getString(R.string.face_hidden)
        } else {
            resources.faceName(content.board.faces[index])
        }
    }
    val tap = rememberTap(onTap)
    // The tiles are smaller than the usual touch target, and enlarged ones would hide their neighbours from screen
    // readers. The board offers zoom instead.
    val exact = exactTargets(LocalViewConfiguration.current)
    CompositionLocalProvider(LocalViewConfiguration provides exact) {
        TileNodes(grid, viewport) {
            for (index in grid.geometry.drawOrder) {
                if (index !in present) continue
                key(index) {
                    val free = grid.topology.isFree(index, present)
                    val state = if (free) R.string.tile_free else R.string.tile_blocked
                    val hint = content.marks.hint
                    var description = resources.getString(state, name(index))
                    if (hint != null && (index == hint.first || index == hint.second)) {
                        description = resources.getString(R.string.tile_hinted, description)
                    }
                    val selected = index == content.marks.selected
                    val action = stringResource(
                        if (selected) R.string.tile_action_deselect else R.string.tile_action_select
                    )
                    TileNode(
                        TileSpeech(index, description, action, selected, grid.order[index].toFloat()),
                        tap
                    )
                }
            }
        }
    }
    News(content, grid, name)
}

/** One function for as long as the board lasts, whatever [onTap] is at the moment, so that nodes can be skipped. */
@Composable
private fun rememberTap(onTap: (Int) -> Unit): (Int) -> Unit {
    val current = rememberUpdatedState(onTap)
    return remember { { index: Int -> current.value(index) } }
}

@Composable
private fun exactTargets(base: ViewConfiguration): ViewConfiguration = remember(base) {
    object : ViewConfiguration by base {
        override val minimumTouchTargetSize: DpSize get() = DpSize.Zero
    }
}

private data class TileSpeech(
    val index: Int,
    val description: String,
    val action: String,
    val selected: Boolean,
    val order: Float
)

@Composable
private fun TileNode(speech: TileSpeech, onTap: (Int) -> Unit) {
    Box(
        Modifier.layoutId(speech.index).semantics {
            contentDescription = speech.description
            role = Role.Button
            // Only said when true: "not selected" on every tile would be noise.
            if (speech.selected) selected = true
            traversalIndex = speech.order
            onClick(label = speech.action) {
                onTap(speech.index)
                true
            }
        }
    )
}

/** Places each node over the front of its tile, in drawing order, so that the tile on top is the one touched. */
@Composable
private fun TileNodes(grid: BoardGrid, viewport: () -> BoardViewport, content: @Composable () -> Unit) {
    Layout(
        content = content,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val view = viewport()
                transformOrigin = TransformOrigin(0f, 0f)
                scaleX = view.zoom
                scaleY = view.zoom
                translationX = view.offset.x
                translationY = view.offset.y
            }
            .semantics { isTraversalGroup = true }
    ) { measurables, constraints ->
        val width = grid.geometry.tileWidth.roundToInt()
        val height = grid.geometry.tileHeight.roundToInt()
        val tiles = measurables.map { it.layoutId as Int to it.measure(Constraints.fixed(width, height)) }
        layout(constraints.maxWidth, constraints.maxHeight) {
            tiles.forEach { (index, node) ->
                val front = grid.geometry.front(index)
                node.place(front.left.roundToInt(), front.top.roundToInt())
            }
        }
    }
}

/** What has been said, and how many sentences there have been. */
private class Teller(var seen: Spoken) {
    var sentence = ""
    private var count = 0

    fun say(text: String) {
        count++
        sentence = if (count % 2 == 0) text + AGAIN else text
    }
}

/** A node that screen readers announce by themselves when it changes. It only ever answers what the player did. */
@Composable
private fun News(content: BoardContent, grid: BoardGrid, name: (Int) -> String) {
    val resources = LocalResources.current
    val marks = content.marks
    val now = Spoken(content.present, marks.selected, marks.hint, marks.shake)
    val teller = remember(content.board) { Teller(now) }
    val sentence = remember(teller, content.present, marks) {
        boardNews(teller.seen, now)?.let { news ->
            // A removed tile was showing, so it is named even if the hidden set no longer lists it.
            teller.say(
                resources.sentence(news) {
                    if (news is BoardNews.Removed) resources.faceName(content.board.faces[it]) else name(it)
                }
            )
        }
        teller.seen = now
        teller.sentence
    }
    Box(
        Modifier.size(1.dp).testTag(BOARD_NEWS_TAG).semantics {
            liveRegion = LiveRegionMode.Polite
            contentDescription = sentence
            traversalIndex = grid.order.size.toFloat()
        }
    )
}
