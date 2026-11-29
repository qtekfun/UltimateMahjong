// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.data

import com.qtekfun.ultimatemahjong.engine.format.AppInfo
import com.qtekfun.ultimatemahjong.engine.format.LevelDocument
import com.qtekfun.ultimatemahjong.engine.format.LevelJson
import com.qtekfun.ultimatemahjong.engine.format.LevelOrigin
import com.qtekfun.ultimatemahjong.engine.format.exportedLevel
import com.qtekfun.ultimatemahjong.engine.format.levelFileName
import com.qtekfun.ultimatemahjong.engine.format.parseSeed
import com.qtekfun.ultimatemahjong.engine.format.validation.LevelImport
import com.qtekfun.ultimatemahjong.engine.format.validation.LevelImportResult
import com.qtekfun.ultimatemahjong.engine.generate.GENERATOR_VERSION
import com.qtekfun.ultimatemahjong.engine.model.Board
import java.time.Instant
import java.time.temporal.ChronoUnit

/** A file ready to be saved or shared. */
data class ExportFile(val name: String, val text: String)

/** Builds the files that leave the app. [names] gives a level its display name. */
class LevelExports(
    private val levels: LevelSource,
    private val app: AppInfo,
    private val names: (LevelOrigin?) -> String,
    private val now: () -> Instant = Instant::now
) {
    /** The level on [board], as played. */
    fun level(board: Board, origin: LevelOrigin?): ExportFile {
        val document = document(board, origin)
        return ExportFile(levelFileName(document), LevelJson.encode(document))
    }

    /**
     * The level of a game in the history, or null if it cannot be made again: a damaged record, or a path level of
     * another generator version, which would now come out different. Slow for path levels: not for the main thread.
     */
    fun record(record: GameRecord): ExportFile? {
        val stored = record.level ?: return pathRecord(record)
        // The record is our own, so only its form is checked: the solver gets no budget.
        val read = LevelImport(solverBudget = 0).read(stored) as? LevelImportResult.Success
        return read?.levels?.singleOrNull()?.let { level(it.board, it.document.origin) }
    }

    private fun pathRecord(record: GameRecord): ExportFile? {
        val game = record.pathLevel
            ?.takeIf { it >= 1 && record.generatorVersion == GENERATOR_VERSION }
            ?.let { levels.resolve(NewGame.path(it)) }
            // A path level is the same everywhere; a record that disagrees is not one of ours.
            ?.takeIf { record.seed?.let(::parseSeed) == it.seed }
        return game?.let { level(levels.board(it), it.origin()) }
    }

    private fun document(board: Board, origin: LevelOrigin?): LevelDocument =
        exportedLevel(board, origin, names(origin), createdAt(), app)

    private fun createdAt(): String = now().truncatedTo(ChronoUnit.SECONDS).toString()
}
