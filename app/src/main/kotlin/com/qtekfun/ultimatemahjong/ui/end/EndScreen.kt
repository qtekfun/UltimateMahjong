// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.end

import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.qtekfun.ultimatemahjong.R
import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.engine.model.Layout
import com.qtekfun.ultimatemahjong.engine.model.Position
import com.qtekfun.ultimatemahjong.ui.board.BoardGeometry
import com.qtekfun.ultimatemahjong.ui.board.BoardStyle
import com.qtekfun.ultimatemahjong.ui.board.TileColors
import com.qtekfun.ultimatemahjong.ui.board.drawTileBody
import com.qtekfun.ultimatemahjong.ui.board.drawTileFace
import com.qtekfun.ultimatemahjong.ui.board.felt
import com.qtekfun.ultimatemahjong.ui.board.rememberTileFacePainter
import com.qtekfun.ultimatemahjong.ui.game.GLASS
import com.qtekfun.ultimatemahjong.ui.game.IVORY
import com.qtekfun.ultimatemahjong.ui.theme.ScreenColumn
import com.qtekfun.ultimatemahjong.ui.theme.contentWidth
import com.qtekfun.ultimatemahjong.ui.theme.widestWord

private const val MILLIS_PER_SECOND = 1000
private val BUTTON_GAP = 12.dp

/** What a button of Material keeps free at each side of its text. */
private val BUTTON_PADDING = 24.dp

private val PAIR_WIDTH = 150.dp
private val PAIR_HEIGHT = 104.dp
private val PAIR = Layout(listOf(Position(0, 0, 0), Position(2, 0, 0)))
private const val RIM_ALPHA = 0.35f
private const val DIVIDER_ALPHA = 0.7f
private const val SHADOW_ALPHA = 0.28f
private const val SHADOW_SHIFT = 1.8f

/** What a solved level was like. [pathLevel] is null outside the path, [difficulty] where it is not known. */
data class SolvedSummary(val pathLevel: Int?, val difficulty: Int?, val activeMs: Long, val hints: Int, val undos: Int)

/** The tile theme the game was played with, so that the end screen lies on the same table. */
val LocalEndStyle = compositionLocalOf { BoardStyle() }

/**
 * The screen after solving a level (R-END), on the same table the game was played on. It says what happened and waits:
 * nothing is celebrated, counted down or started by itself, and the two ways on weigh exactly the same, with neither of
 * them focused. [onExport] is the secondary action of R-END-4; without it the button is disabled.
 */
@Composable
fun EndScreen(
    summary: SolvedSummary,
    onContinue: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    onExport: (() -> Unit)? = null
) {
    val style = LocalEndStyle.current
    BackHandler(onBack = onExit)
    val choices = @Composable {
        TwoEqual(
            Choice(stringResource(R.string.end_continue), onContinue),
            Choice(stringResource(R.string.end_exit), onExit)
        )
        TextButton(
            onClick = { onExport?.invoke() },
            enabled = onExport != null,
            colors = ButtonDefaults.textButtonColors(contentColor = IVORY, disabledContentColor = IVORY.copy(RIM_ALPHA))
        ) {
            Icon(painterResource(R.drawable.ic_export), contentDescription = null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.end_export))
        }
    }
    val title = title(summary)
    // Screen readers announce the end of the game by this name.
    Box(modifier.fillMaxSize().felt(style.colors).semantics { paneTitle = title }) {
        BoxWithConstraints(Modifier.safeDrawingPadding()) {
            if (maxWidth > maxHeight) {
                Row {
                    ScreenColumn(Modifier.weight(1f)) { Summary(summary, style) }
                    ScreenColumn(Modifier.weight(1f)) {
                        MatchedPair(style)
                        choices()
                    }
                }
            } else {
                ScreenColumn(Modifier.fillMaxWidth()) {
                    MatchedPair(style)
                    Summary(summary, style)
                    Spacer(Modifier.height(8.dp))
                    choices()
                }
            }
        }
    }
}

private data class Choice(val text: String, val onClick: () -> Unit)

/**
 * The two ways on, of the same size and weight (R-END-2): side by side, or one above the other where a large font would
 * otherwise break their words.
 */
@Composable
private fun TwoEqual(first: Choice, second: Choice) {
    val word = widestWord(listOf(first.text, second.text), MaterialTheme.typography.titleMedium)
    BoxWithConstraints(Modifier.contentWidth()) {
        val button = @Composable { choice: Choice, modifier: Modifier -> EndButton(choice, modifier) }
        if ((word + BUTTON_PADDING * 2) * 2 + BUTTON_GAP <= maxWidth) {
            Row(horizontalArrangement = Arrangement.spacedBy(BUTTON_GAP)) {
                button(first, Modifier.weight(1f))
                button(second, Modifier.weight(1f))
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(BUTTON_GAP)) {
                button(first, Modifier)
                button(second, Modifier)
            }
        }
    }
}

@Composable
private fun EndButton(choice: Choice, modifier: Modifier) {
    Button(
        onClick = choice.onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = ButtonDefaults.MediumContainerHeight),
        colors = ButtonDefaults.buttonColors(containerColor = GLASS, contentColor = IVORY),
        border = BorderStroke(1.dp, IVORY.copy(alpha = RIM_ALPHA))
    ) {
        Text(choice.text, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
    }
}

@Composable
private fun Summary(summary: SolvedSummary, style: BoardStyle) {
    Text(
        title(summary),
        Modifier.semantics { heading() },
        color = IVORY,
        style = MaterialTheme.typography.headlineLarge,
        textAlign = TextAlign.Center
    )
    val facts = listOfNotNull(
        summary.difficulty?.let { stringResource(R.string.free_difficulty) to "$it" },
        stringResource(R.string.end_time) to DateUtils.formatElapsedTime(summary.activeMs / MILLIS_PER_SECOND),
        stringResource(R.string.end_hints) to "${summary.hints}",
        stringResource(R.string.end_undos) to "${summary.undos}"
    )
    Column(Modifier.contentWidth().slab(style.colors).padding(horizontal = 20.dp, vertical = 8.dp)) {
        facts.forEachIndexed { index, (name, value) ->
            if (index > 0) HorizontalDivider(color = style.colors.bevel.copy(alpha = DIVIDER_ALPHA))
            Fact(name, value, style.colors)
        }
    }
}

/** Two tiles that match: the last move of every solved level. Decoration only, so screen readers skip it. */
@Composable
private fun MatchedPair(style: BoardStyle) {
    val painter = rememberTileFacePainter()
    Canvas(Modifier.size(PAIR_WIDTH, PAIR_HEIGHT)) {
        val geometry = BoardGeometry(PAIR, size)
        geometry.drawOrder.forEach { index ->
            val front = geometry.front(index)
            drawTileBody(front, geometry.depth, style.colors)
            drawTileFace(painter, Face.F1, front, style)
        }
    }
}

/** A slab as thick and as shaded as a tile, to write on. */
private fun Modifier.slab(colors: TileColors): Modifier = drawBehind {
    val corner = CornerRadius(20.dp.toPx())
    val depth = 7.dp.toPx()

    fun layer(shift: Float, color: Color) = drawRoundRect(color, Offset(shift, shift), size, corner)

    layer(depth * SHADOW_SHIFT, Color.Black.copy(alpha = SHADOW_ALPHA))
    layer(depth, colors.side)
    layer(depth / 2, colors.bevel)
    drawRoundRect(Brush.verticalGradient(listOf(colors.body, colors.bodyShade)), cornerRadius = corner)
}

@Composable
private fun title(summary: SolvedSummary): String =
    summary.pathLevel?.let { stringResource(R.string.end_title_path, "$it") } ?: stringResource(R.string.end_title)

/** A name and its value, read together by screen readers. */
@Composable
private fun Fact(name: String, value: String, colors: TileColors) {
    // With a large font the value goes below its name rather than breaking the words of it.
    FlowRow(
        Modifier.fillMaxWidth().padding(vertical = 6.dp).semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        Text(name, Modifier.padding(end = 16.dp), color = colors.ink, style = MaterialTheme.typography.bodyLarge)
        Text(value, color = colors.ink, style = MaterialTheme.typography.headlineSmall)
    }
}
