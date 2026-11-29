// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.data

import com.qtekfun.ultimatemahjong.engine.format.AppInfo
import com.qtekfun.ultimatemahjong.engine.format.LevelDocument
import com.qtekfun.ultimatemahjong.engine.format.LevelJson
import com.qtekfun.ultimatemahjong.engine.format.LevelOrigin
import com.qtekfun.ultimatemahjong.engine.format.exportedLevel
import com.qtekfun.ultimatemahjong.engine.format.exportedPack
import com.qtekfun.ultimatemahjong.engine.format.isPackRange
import com.qtekfun.ultimatemahjong.engine.format.levelFileName
import com.qtekfun.ultimatemahjong.engine.format.packFileName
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
    fun level(board: Board, origin: LevelOrigin?): ExportFile = file(document(board, origin))

    /**
     * The level of a game in the history, or null if it cannot be made again: a damaged record, or a path level of
     * another generator version, which would now come out different. Slow for path levels: not for the main thread.
     */
    fun record(record: GameRecord): ExportFile? {
        val kept = record.level
        return if (kept != null) stored(kept) else pathRecord(record)
    }

    /** A level file the app keeps, such as an imported level, with its own name if it has one. */
    fun stored(text: String): ExportFile? {
        // It was checked when it was kept, so only its form is read again: the solver gets no budget.
        val read = LevelImport(solverBudget = 0).read(text) as? LevelImportResult.Success
        return read?.levels?.singleOrNull()?.let {
            file(document(it.board, it.document.origin, it.document.name?.ifEmpty { null }))
        }
    }

    /**
     * The path levels [from] to [to] as one pack (R-EXP-2). [report] is told before each level is generated; throwing
     * from it stops the work. Slow: not for the main thread.
     */
    fun pack(from: Int, to: Int, name: String, report: (done: Int, total: Int) -> Unit): ExportFile {
        require(isPackRange(from, to)) { "not a range of path levels: $from to $to" }
        val total = to - from + 1
        val documents = (0 until total).map { index ->
            report(index, total)
            val game = levels.resolve(NewGame.path(from + index))
            document(levels.board(game), game.origin())
        }
        val pack = exportedPack(documents, name, createdAt(), app)
        return ExportFile(packFileName(from, to), LevelJson.encode(pack))
    }

    private fun pathRecord(record: GameRecord): ExportFile? {
        val game = record.pathLevel
            ?.takeIf { it >= 1 && record.generatorVersion == GENERATOR_VERSION }
            ?.let { levels.resolve(NewGame.path(it)) }
            // A path level is the same everywhere; a record that disagrees is not one of ours.
            ?.takeIf { record.seed?.let(::parseSeed) == it.seed }
        return game?.let { level(levels.board(it), it.origin()) }
    }

    private fun file(document: LevelDocument) = ExportFile(levelFileName(document), LevelJson.encode(document))

    private fun document(board: Board, origin: LevelOrigin?, name: String? = null): LevelDocument =
        exportedLevel(board, origin, name ?: names(origin), createdAt(), app)

    private fun createdAt(): String = now().truncatedTo(ChronoUnit.SECONDS).toString()
}
