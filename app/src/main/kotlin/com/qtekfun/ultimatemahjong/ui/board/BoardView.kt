// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

@file:Suppress("MagicNumber")

package com.qtekfun.ultimatemahjong.ui.board

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import com.qtekfun.ultimatemahjong.engine.model.Board
import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.engine.model.TileSet
import com.qtekfun.ultimatemahjong.engine.rules.TilePair
import com.qtekfun.ultimatemahjong.engine.rules.Topology
import kotlin.math.PI
import kotlin.math.sin

const val BOARD_TAG = "board"

private const val REMOVAL_MILLIS = 150
private const val SHAKE_MILLIS = 250
private const val PULSE_MILLIS = 700
private const val DIM = 0.38f
private const val SELECTION_WASH = 0.22f

/** A request to shake a blocked tile; [count] distinguishes repeated taps on the same tile. */
data class Shake(val index: Int, val count: Int)

/** What the board shows besides the tiles. */
data class BoardMarks(val selected: Int? = null, val hint: TilePair? = null, val shake: Shake? = null)

private val ViewportSaver = listSaver<BoardViewport, Float>(
    save = { listOf(it.zoom, it.offset.x, it.offset.y) },
    restore = { BoardViewport(it[0], Offset(it[1], it[2])) }
)

/** The sharpness of the cached pictures: they are redrawn only when the zoom passes one of these steps. */
internal fun cacheScale(zoom: Float): Int = when {
    zoom <= 1.25f -> 1
    zoom <= 2.25f -> 2
    else -> 4
}

/** What the board shows: the deal, which tiles are still there and how they are marked. */
data class BoardContent(val board: Board, val present: TileSet, val marks: BoardMarks = BoardMarks())

/** The board with pinch zoom, pan and tap. [onTap] receives the index of the topmost tile under the finger. */
@Composable
fun BoardView(
    content: BoardContent,
    onTap: (Int) -> Unit,
    modifier: Modifier = Modifier,
    style: BoardStyle = BoardStyle()
) {
    val layout = content.board.layout
    BoxWithConstraints(modifier.clipToBounds()) {
        val area = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
        val geometry = remember(layout, area) { BoardGeometry(layout, area) }
        var viewport by rememberSaveable(layout, stateSaver = ViewportSaver) { mutableStateOf(BoardViewport()) }
        val painter = rememberTileFacePainter()
        val scale = cacheScale(viewport.zoom)
        val topology = remember(layout) { Topology(layout) }
        val grid = remember(geometry, topology) { BoardGrid(geometry, topology) }
        val dimmed = remember(content.present, topology, style.dimBlocked) {
            if (style.dimBlocked) blocked(topology, content.present) else emptySet()
        }
        val pen = remember(painter, style, geometry, scale) {
            val frontSize = Size(geometry.tileWidth * scale, geometry.tileHeight * scale)
            val cache = TileBitmapCache(painter, style, frontSize, geometry.depth * scale)
            TilePen(geometry, cache, scale, style.colors)
        }
        val motion = rememberMotion(content)
        val current by rememberUpdatedState(content)
        val currentOnTap by rememberUpdatedState(onTap)

        Canvas(
            Modifier
                .fillMaxSize()
                .testTag(BOARD_TAG)
                .pointerInput(geometry) {
                    detectTapGestures { screen ->
                        val point = viewport.clamped(area).toBoard(screen)
                        geometry.hitTest(point, current.present)?.let(currentOnTap)
                    }
                }
                .pointerInput(geometry) {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        viewport = viewport.transform(centroid, pan, zoom, area)
                    }
                }
        ) {
            val view = viewport.clamped(area)
            withTransform({
                translate(view.offset.x, view.offset.y)
                scale(view.zoom, view.zoom, Offset.Zero)
            }) {
                drawBoard(content, pen, motion, dimmed)
            }
        }
        BoardSemantics(content, grid, { viewport.clamped(area) }, onTap)
    }
}

/** The animations in progress. */
private class Motion(val removing: Map<Int, State<Float>>, val shake: State<Float>, val pulse: State<Float>?)

@Composable
private fun rememberMotion(content: BoardContent) = Motion(
    removing = rememberRemovals(content.board, content.present),
    shake = rememberShake(content.marks.shake),
    pulse = if (content.marks.hint != null) rememberPulse() else null
)

/** What is needed to draw any tile of the current board and size. */
private class TilePen(val geometry: BoardGeometry, val cache: TileBitmapCache, val scale: Int, val colors: TileColors)

private fun DrawScope.drawBoard(content: BoardContent, pen: TilePen, motion: Motion, dimmed: Set<Int>) {
    val marks = content.marks
    for (index in pen.geometry.drawOrder) {
        val leaving = motion.removing[index]
        if (index !in content.present && leaving == null) continue
        val hinted = marks.hint != null && (index == marks.hint.first || index == marks.hint.second)
        val look = TileLook(
            selected = index == marks.selected,
            hint = if (hinted) motion.pulse?.value else null,
            shake = if (marks.shake?.index == index) motion.shake.value else 0f,
            removal = leaving?.value ?: 0f,
            dimmed = index in dimmed
        )
        drawBoardTile(pen, index, content.board.faces[index], look)
    }
}

/** [hint] is the phase of the pulse, `removal` goes from 0 (there) to 1 (gone). */
private data class TileLook(
    val selected: Boolean,
    val hint: Float?,
    val shake: Float,
    val removal: Float,
    val dimmed: Boolean
)

private fun DrawScope.drawBoardTile(pen: TilePen, index: Int, face: Face, look: TileLook) {
    val width = pen.geometry.tileWidth
    val lift = if (look.selected) width * 0.07f else 0f
    val wobble = sin(look.shake * 6 * PI).toFloat() * width * 0.07f * (1 - look.shake)
    val shown = pen.geometry.front(index).translate(Offset(wobble - lift, -lift))
    val shrink = 1 - 0.3f * look.removal
    withTransform({
        scale(shrink, shrink, shown.center)
        translate(shown.left, shown.top)
        scale(1f / pen.scale, 1f / pen.scale, Offset.Zero)
    }) {
        drawImage(pen.cache[face], alpha = 1 - look.removal)
    }
    if (look.dimmed) wash(shown, Color.Black.copy(alpha = DIM))
    if (look.selected) {
        wash(shown, pen.colors.selection.copy(alpha = SELECTION_WASH))
        glow(shown, width * 0.09f, pen.colors.selection)
    }
    look.hint?.let {
        glow(shown, width * 0.09f, pen.colors.hint.copy(alpha = 0.35f + 0.65f * it))
    }
}

/** The tiles on their way out, each with the progress of its animation. */
private class Removals(private var previous: TileSet) {
    private val leaving = mutableMapOf<Int, Animatable<Float, AnimationVector1D>>()

    fun update(present: TileSet): Map<Int, Animatable<Float, AnimationVector1D>> {
        for (index in previous) {
            if (index !in present) leaving[index] = Animatable(0f)
        }
        // A tile that came back by undo is not leaving any more; finished ones are forgotten.
        leaving.entries.removeAll { it.key in present || it.value.value >= 1f }
        previous = present
        return leaving.toMap()
    }
}

/** Progress of the tiles that have just left the board. */
@Composable
private fun rememberRemovals(board: Board, present: TileSet): Map<Int, State<Float>> {
    val removals = remember(board) { Removals(present) }
    val leaving = remember(removals, present) { removals.update(present) }
    leaving.forEach { (index, progress) ->
        key(index, progress) {
            LaunchedEffect(progress) { progress.animateTo(1f, tween(REMOVAL_MILLIS)) }
        }
    }
    return leaving.filterValues { it.value < 1f }.mapValues { it.value.asState() }
}

@Composable
private fun rememberShake(shake: Shake?): State<Float> {
    val progress = remember { Animatable(1f) }
    LaunchedEffect(shake) {
        if (shake != null) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(SHAKE_MILLIS, easing = LinearEasing))
        }
    }
    return progress.asState()
}

@Composable
private fun rememberPulse(): State<Float> = rememberInfiniteTransition(label = "hint").animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(PULSE_MILLIS), RepeatMode.Reverse),
    label = "hint"
)
