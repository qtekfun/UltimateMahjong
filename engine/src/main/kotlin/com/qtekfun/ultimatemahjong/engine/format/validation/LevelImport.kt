// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.format.validation

import com.qtekfun.ultimatemahjong.engine.format.LevelDocument
import com.qtekfun.ultimatemahjong.engine.format.PackDocument
import com.qtekfun.ultimatemahjong.engine.format.levelId
import com.qtekfun.ultimatemahjong.engine.model.Board
import com.qtekfun.ultimatemahjong.engine.solve.ExactSolver
import com.qtekfun.ultimatemahjong.engine.solve.NodeBudget
import com.qtekfun.ultimatemahjong.engine.solve.SolveResult

/**
 * A level that passed validation. [id] is computed from the board, whatever the file says. [verified] is false when the
 * solver ran out of budget before finding a solution. [alreadyImported] marks a duplicate, which the user may skip
 * (design §7.3 step 6).
 */
data class ImportedLevel(
    val id: String,
    val board: Board,
    val document: LevelDocument,
    val verified: Boolean,
    val alreadyImported: Boolean
)

sealed interface LevelImportResult {
    /** [packName] is null for a single level file or an unnamed pack. */
    data class Success(val levels: List<ImportedLevel>, val packName: String? = null) : LevelImportResult

    data class Rejected(val problem: ImportProblem) : LevelImportResult
}

/** Reads a level or pack file from an untrusted source (design §7.3). Slow for large files: not for the UI thread. */
class LevelImport(private val solverBudget: Int = NodeBudget.IMPORT) {
    private val versions = mapOf(
        LevelDocument.FORMAT to LevelDocument.VERSION,
        PackDocument.FORMAT to PackDocument.VERSION
    )

    /** [onLevel] is told before each level of a pack is checked; throwing from it stops the import. */
    fun read(
        text: String,
        existingIds: Set<String> = emptySet(),
        onLevel: (done: Int, total: Int) -> Unit = { _, _ -> }
    ): LevelImportResult {
        val header = when (val result = DocumentReader.header(text, versions)) {
            is Checked.Failed -> return LevelImportResult.Rejected(result.problem)
            is Checked.Passed -> result.value
        }
        return if (header.format == PackDocument.FORMAT) {
            when (val pack = DocumentReader.decode(header, PackDocument.serializer())) {
                is Checked.Failed -> LevelImportResult.Rejected(pack.problem)
                is Checked.Passed -> readPack(pack.value, existingIds, onLevel)
            }
        } else {
            when (val level = DocumentReader.decode(header, LevelDocument.serializer())) {
                is Checked.Failed -> LevelImportResult.Rejected(level.problem)
                is Checked.Passed -> readSingle(level.value, existingIds)
            }
        }
    }

    /**
     * The contents of a level file that was checked before, such as one the app stored, without checking it again; null
     * if it is not a level file.
     */
    fun document(text: String): LevelDocument? {
        val header = DocumentReader.header(text, mapOf(LevelDocument.FORMAT to LevelDocument.VERSION))
        val document = (header as? Checked.Passed)?.let {
            DocumentReader.decode(it.value, LevelDocument.serializer())
        }
        return (document as? Checked.Passed)?.value
    }

    private fun readSingle(document: LevelDocument, existingIds: Set<String>): LevelImportResult =
        when (val level = readLevel(document, existingIds)) {
            is Checked.Failed -> LevelImportResult.Rejected(level.problem)
            is Checked.Passed -> LevelImportResult.Success(listOf(level.value))
        }

    private fun readPack(
        pack: PackDocument,
        existingIds: Set<String>,
        onLevel: (done: Int, total: Int) -> Unit
    ): LevelImportResult {
        if (pack.levels.size !in 1..PackDocument.MAX_IMPORT_LEVELS) {
            return LevelImportResult.Rejected(ImportProblem.BadLevelCount(pack.levels.size))
        }
        val seen = existingIds.toMutableSet()
        val levels = mutableListOf<ImportedLevel>()
        val problem = pack.levels.withIndex().firstNotNullOfOrNull { (index, document) ->
            onLevel(index, pack.levels.size)
            when (val level = readPackLevel(document, seen)) {
                is Checked.Failed -> ImportProblem.InPack(index, level.problem)

                is Checked.Passed -> {
                    levels += level.value
                    seen += level.value.id
                    null
                }
            }
        }
        return problem?.let { LevelImportResult.Rejected(it) } ?: LevelImportResult.Success(levels, pack.name)
    }

    /** A level inside a pack states its own format and version. */
    private fun readPackLevel(document: LevelDocument, existingIds: Set<String>): Checked<ImportedLevel> = when {
        document.format != LevelDocument.FORMAT -> Checked.Failed(ImportProblem.UnknownFormat)

        document.formatVersion > LevelDocument.VERSION ->
            Checked.Failed(ImportProblem.NewerVersion(document.formatVersion))

        else -> readLevel(document, existingIds)
    }

    private fun readLevel(document: LevelDocument, existingIds: Set<String>): Checked<ImportedLevel> =
        when (val board = BoardChecks.board(document.board)) {
            is Checked.Failed -> board
            is Checked.Passed -> solvable(board.value, document, existingIds)
        }

    /** Steps 5 and 6. */
    private fun solvable(board: Board, document: LevelDocument, existingIds: Set<String>): Checked<ImportedLevel> {
        val result = ExactSolver(board).solve(solverBudget)
        if (result == SolveResult.Unsolvable) return Checked.Failed(ImportProblem.Unsolvable)
        val id = levelId(board)
        val level = ImportedLevel(
            id,
            board,
            document,
            result is SolveResult.Solvable,
            alreadyImported =
                id in existingIds
        )
        return Checked.Passed(level)
    }
}
