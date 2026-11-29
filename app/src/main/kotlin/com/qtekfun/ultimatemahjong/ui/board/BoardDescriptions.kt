// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.board

import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.ui.geometry.Offset
import com.qtekfun.ultimatemahjong.R
import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.engine.model.TileSet
import com.qtekfun.ultimatemahjong.engine.rules.TilePair
import com.qtekfun.ultimatemahjong.engine.rules.Topology

/*
 * What screen readers are told about the board (R-UI-5), as plain functions.
 */

private const val RANKS = 9

/** Points per side at which a tile front is probed to see how much of it shows. */
private const val PROBES = 8

/** Each probe is in the middle of its cell. */
private const val MIDDLE = 0.5f

/** Under this part of its front showing, a face cannot be made out. */
private const val READABLE = 0.25f

private val HONOURS = listOf(
    R.string.face_wind_east,
    R.string.face_wind_south,
    R.string.face_wind_west,
    R.string.face_wind_north,
    R.string.face_dragon_red,
    R.string.face_dragon_green,
    R.string.face_dragon_white
)

/** The spoken name of [face]. Faces that are drawn alike are called alike: any flower, and any season. */
internal fun Resources.faceName(face: Face): String {
    val rank = face.ordinal % RANKS + 1
    return when {
        face <= Face.D9 -> getString(R.string.face_dots, rank)
        face <= Face.B9 -> getString(R.string.face_bamboo, rank)
        face <= Face.C9 -> getString(R.string.face_characters, rank)
        face.isFlower -> getString(R.string.face_flower)
        face.isSeason -> getString(R.string.face_season)
        else -> getString(HONOURS[face.ordinal - Face.WE.ordinal])
    }
}

/**
 * The tiles of [present] whose face is mostly under higher tiles. A screen reader does not name them: that would tell
 * more than the screen shows.
 */
internal fun hiddenTiles(geometry: BoardGeometry, topology: Topology, present: TileSet): Set<Int> = present
    .filter { index ->
        val front = geometry.front(index)
        val covering = topology.above(index).filter { it in present }.map(geometry::front)
        if (covering.isEmpty()) return@filter false
        var showing = 0
        for (column in 0 until PROBES) {
            for (row in 0 until PROBES) {
                val point = Offset(
                    front.left + front.width * (column + MIDDLE) / PROBES,
                    front.top + front.height * (row + MIDDLE) / PROBES
                )
                if (covering.none { it.contains(point) }) showing++
            }
        }
        showing < PROBES * PROBES * READABLE
    }
    .toSet()

/** The place of each tile in the order a screen reader walks them: row by row, from the left, the top tile first. */
internal fun readingOrder(topology: Topology): IntArray {
    val positions = topology.layout.positions
    val sorted = positions.indices.sortedWith(
        compareBy({ positions[it].y }, { positions[it].x }, { -positions[it].z })
    )
    val order = IntArray(positions.size)
    sorted.forEachIndexed { place, index -> order[index] = place }
    return order
}

/** The part of the game a change of which is worth saying. */
internal data class Spoken(val present: TileSet, val selected: Int?, val hint: TilePair?, val shake: Shake?)

/** What has just happened on the board, always in answer to something the player did. */
internal sealed interface BoardNews {
    data class Selected(val index: Int) : BoardNews
    data object Deselected : BoardNews
    data class Blocked(val index: Int) : BoardNews
    data class Removed(val first: Int, val second: Int) : BoardNews
    data object Returned : BoardNews
    data class Hinted(val pair: TilePair) : BoardNews
}

/** What to say about the change from [before] to [after], or null if there is nothing to say. */
internal fun boardNews(before: Spoken, after: Spoken): BoardNews? {
    val gone = before.present.filter { it !in after.present }
    return when {
        gone.size == 2 -> BoardNews.Removed(gone[0], gone[1])
        gone.isNotEmpty() || after.present.any { it !in before.present } -> BoardNews.Returned
        after.hint != null && after.hint != before.hint -> BoardNews.Hinted(after.hint)
        after.shake != null && after.shake != before.shake -> BoardNews.Blocked(after.shake.index)
        after.selected == before.selected -> null
        after.selected != null -> BoardNews.Selected(after.selected)
        else -> BoardNews.Deselected
    }
}

/** The sentence for [news]; [name] gives the name of the tile at an index. */
internal fun Resources.sentence(news: BoardNews, name: (Int) -> String): String {
    fun with(@StringRes id: Int, index: Int) = getString(id, name(index))
    return when (news) {
        is BoardNews.Selected -> with(R.string.board_selected, news.index)
        is BoardNews.Blocked -> with(R.string.board_blocked, news.index)
        is BoardNews.Removed -> getString(R.string.board_removed, name(news.first), name(news.second))
        is BoardNews.Hinted -> getString(R.string.board_hint, name(news.pair.first), name(news.pair.second))
        BoardNews.Deselected -> getString(R.string.board_deselected)
        BoardNews.Returned -> getString(R.string.board_returned)
    }
}
