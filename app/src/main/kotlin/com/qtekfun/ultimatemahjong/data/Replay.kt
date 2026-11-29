// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.data

import com.qtekfun.ultimatemahjong.engine.format.LevelOrigin
import com.qtekfun.ultimatemahjong.engine.format.validation.LevelImport
import com.qtekfun.ultimatemahjong.engine.format.validation.LevelImportResult
import com.qtekfun.ultimatemahjong.engine.generate.GENERATOR_VERSION
import com.qtekfun.ultimatemahjong.engine.model.Board

/**
 * Whether the very same level can be had again, to play or to export (R-STAT-3). A path level is generated again from
 * its number, which gives the same board only with the same generator; other games kept their level.
 */
val GameRecord.canReplay: Boolean
    get() = if (mode == GameMode.Path) {
        pathLevel != null && generatorVersion == GENERATOR_VERSION
    } else {
        level != null
    }

/** The board kept with a game and where it came from, or null if none was kept or it cannot be read. */
fun GameRecord.keptLevel(): Pair<Board, LevelOrigin?>? {
    // The level was playable when it was recorded, so only its form is checked.
    val read = level?.let { LevelImport(solverBudget = 0).read(it) } as? LevelImportResult.Success
    return read?.levels?.single()?.let { it.board to it.document.origin }
}
