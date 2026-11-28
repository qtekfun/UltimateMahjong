// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.format.validation

import com.qtekfun.ultimatemahjong.engine.format.BoardData
import com.qtekfun.ultimatemahjong.engine.layout.LayoutProblem
import com.qtekfun.ultimatemahjong.engine.layout.LayoutValidation
import com.qtekfun.ultimatemahjong.engine.model.Board
import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.engine.model.Layout
import com.qtekfun.ultimatemahjong.engine.model.MatchClass
import com.qtekfun.ultimatemahjong.engine.model.Position

private const val COORDINATES = 3

/** Steps 2 to 4 of design §7.3. */
internal object BoardChecks {
    fun board(data: BoardData): Checked<Board> {
        if (data.positions.size != data.tiles.size) {
            return Checked.Failed(ImportProblem.SizeMismatch(data.positions.size, data.tiles.size))
        }
        return when (val layout = layout(data.positions)) {
            is Checked.Failed -> layout
            is Checked.Passed -> faces(layout.value, data.tiles)
        }
    }

    fun layout(triples: List<List<Int>>): Checked<Layout> {
        // The count is checked first, so that a huge file is rejected before the pairwise checks.
        val count = triples.size
        val badCount = count !in LayoutValidation.MIN_TILES..LayoutValidation.MAX_TILES || count % 2 != 0
        val malformed = triples.indexOfFirst { it.size != COORDINATES }
        return when {
            badCount -> Checked.Failed(
                ImportProblem.BadLayout(LayoutProblem.BadTileCount(count))
            )

            malformed >= 0 -> Checked.Failed(ImportProblem.BadPosition(malformed))

            else -> {
                val layout = Layout(triples.map { (x, y, z) -> Position(x, y, z) })
                // Imported layouts may have floating tiles (design §5.5).
                val problem = LayoutValidation.check(layout, requireSupport = false)
                if (problem == null) Checked.Passed(layout) else Checked.Failed(ImportProblem.BadLayout(problem))
            }
        }
    }

    private fun faces(layout: Layout, ids: List<String>): Checked<Board> {
        val faces = ids.map { Face.fromId(it) }
        val unknown = faces.indexOf(null)
        if (unknown >= 0) return Checked.Failed(ImportProblem.UnknownFace(unknown, ids[unknown]))
        val known = faces.filterNotNull()
        val counts = IntArray(MatchClass.COUNT)
        known.forEach { counts[it.matchClass.index]++ }
        val unpaired = counts.indices.firstOrNull { counts[it] % 2 != 0 }
        return when {
            unpaired == null -> Checked.Passed(Board(layout, known))
            unpaired == MatchClass.FLOWER.index -> Checked.Failed(ImportProblem.UnpairedFlowers)
            else -> Checked.Failed(ImportProblem.UnpairedFace(known.first { it.matchClass.index == unpaired }))
        }
    }
}
