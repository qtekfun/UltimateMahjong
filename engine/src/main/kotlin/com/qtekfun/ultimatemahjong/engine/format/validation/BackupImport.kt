// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.format.validation

import com.qtekfun.ultimatemahjong.engine.format.BackupDocument
import com.qtekfun.ultimatemahjong.engine.format.BackupGame
import com.qtekfun.ultimatemahjong.engine.format.BackupPath
import com.qtekfun.ultimatemahjong.engine.format.LevelDocument
import com.qtekfun.ultimatemahjong.engine.format.LevelOrigin
import com.qtekfun.ultimatemahjong.engine.format.levelId
import com.qtekfun.ultimatemahjong.engine.format.parseSeed
import com.qtekfun.ultimatemahjong.engine.layout.LayoutValidation
import com.qtekfun.ultimatemahjong.engine.model.Board
import com.qtekfun.ultimatemahjong.engine.model.Layout

/** The highest path level a backup may speak of; far beyond any real one, and safe to count past. */
private const val MAX_PATH_LEVEL = 1_000_000_000
private const val MAX_GAMES = 100_000
private const val MAX_LEVELS = 10_000
private const val MAX_LAYOUTS = 1_000

private val GAME_MODES = setOf("path", "free", "imported")
private val GAME_RESULTS = setOf("won", "noPairs", "exited")

/** The part of a backup that has something wrong. */
enum class BackupSection { Path, Games, Levels, Layouts }

/** A game of the history that passed validation; [board] and [origin] are those of its level, if it has one. */
data class BackedUpGame(val game: BackupGame, val board: Board?, val origin: LevelOrigin?)

data class BackedUpLevel(
    val id: String,
    val board: Board,
    val name: String,
    val origin: LevelOrigin?,
    val verified: Boolean,
    val importedAt: String?
)

data class BackedUpLayout(val layout: Layout, val name: String)

/** The contents of a backup, all of it checked. */
data class Backup(
    val settings: Map<String, String>,
    val path: BackupPath,
    val games: List<BackedUpGame>,
    val levels: List<BackedUpLevel>,
    val layouts: List<BackedUpLayout>
)

sealed interface BackupImportResult {
    data class Success(val backup: Backup) : BackupImportResult

    data class Rejected(val problem: ImportProblem) : BackupImportResult
}

/** Only for a value known to have passed. */
private fun <T> Checked<T>.value(): T = (this as Checked.Passed<T>).value

/**
 * Reads a backup from an untrusted source (design §7.4). A backup replaces the data of the app, so one wrong entry
 * refuses all of it. Slow: not for the UI thread.
 */
object BackupImport {
    /** Whether [text] is small enough in values to be read back. */
    fun fits(text: String): Boolean =
        DocumentReader.header(text, mapOf(BackupDocument.FORMAT to BackupDocument.VERSION)) is Checked.Passed

    fun read(text: String): BackupImportResult {
        val header = DocumentReader.header(text, mapOf(BackupDocument.FORMAT to BackupDocument.VERSION))
        val document = when (header) {
            is Checked.Failed -> header
            is Checked.Passed -> DocumentReader.decode(header.value, BackupDocument.serializer())
        }
        return when (document) {
            is Checked.Failed -> BackupImportResult.Rejected(document.problem)
            is Checked.Passed -> read(document.value)
        }
    }

    private fun read(document: BackupDocument): BackupImportResult {
        val path = path(document.path)
        val games = section(BackupSection.Games, document.games, MAX_GAMES, ::game)
        val levels = section(BackupSection.Levels, document.imported, MAX_LEVELS, ::level)
        val layouts = section(BackupSection.Layouts, document.customLayouts, MAX_LAYOUTS) { layout ->
            layout(layout.positions, layout.name["en"])
        }
        val failed = listOf(path, games, levels, layouts).filterIsInstance<Checked.Failed>().firstOrNull()
        return if (failed != null) {
            BackupImportResult.Rejected(failed.problem)
        } else {
            BackupImportResult.Success(
                Backup(
                    settings = document.settings,
                    path = document.path,
                    games = games.value(),
                    levels = levels.value().distinctBy { it.id },
                    layouts = layouts.value().distinctBy { KmahjonggImport.id(it.layout) }
                )
            )
        }
    }

    /** Every entry of a list, or the first problem with where it is. */
    private fun <S, T> section(
        section: BackupSection,
        entries: List<S>,
        limit: Int,
        read: (S) -> Checked<T>
    ): Checked<List<T>> {
        if (entries.size > limit) return Checked.Failed(ImportProblem.InBackup(section, limit, ImportProblem.TooLarge))
        val values = ArrayList<T>(entries.size)
        val problem = entries.withIndex().firstNotNullOfOrNull { (index, entry) ->
            when (val checked = read(entry)) {
                is Checked.Failed -> ImportProblem.InBackup(section, index, checked.problem)

                is Checked.Passed -> {
                    values += checked.value
                    null
                }
            }
        }
        return problem?.let { Checked.Failed(it) } ?: Checked.Passed(values)
    }

    private fun path(path: BackupPath): Checked<BackupPath> {
        val levels = 1..MAX_PATH_LEVEL
        val progress = path.currentLevel in levels && path.highestSolved in 0..MAX_PATH_LEVEL
        val seen = mutableSetOf<Int>()
        val wrong = path.solved.indexOfFirst { it.level !in levels || it.solvedAt < 0 || !seen.add(it.level) }
        return if (progress && wrong < 0) {
            Checked.Passed(path)
        } else {
            Checked.Failed(ImportProblem.InBackup(BackupSection.Path, wrong.coerceAtLeast(0), ImportProblem.Malformed))
        }
    }

    private fun game(game: BackupGame): Checked<BackedUpGame> {
        val text = game.level
        return when {
            !plausible(game) -> Checked.Failed(ImportProblem.Malformed)
            text == null -> Checked.Passed(BackedUpGame(game, null, null))
            else -> gameLevel(game, text)
        }
    }

    private fun gameLevel(game: BackupGame, text: String): Checked<BackedUpGame> {
        val document = LevelImport().document(text) ?: return Checked.Failed(ImportProblem.Malformed)
        return when (val board = BoardChecks.board(document.board)) {
            is Checked.Failed -> board
            is Checked.Passed -> Checked.Passed(BackedUpGame(game, board.value, cleanOrigin(document.origin)))
        }
    }

    private fun plausible(game: BackupGame): Boolean {
        val named = game.mode in GAME_MODES && game.result in GAME_RESULTS
        val counted = game.tileCount in LayoutValidation.MIN_TILES..LayoutValidation.MAX_TILES &&
            minOf(game.activeMs, game.startedAt, game.endedAt) >= 0 &&
            minOf(game.hints, game.undos) >= 0
        val numbers = listOfNotNull(game.pathLevel, game.difficulty, game.generatorVersion).all { it >= 1 } &&
            (game.pathLevel ?: 1) <= MAX_PATH_LEVEL
        val texts = (game.seed == null || parseSeed(game.seed) != null) &&
            cleanOrigin(LevelOrigin(type = "custom", layout = game.layoutId))?.layout == game.layoutId
        return named && counted && numbers && texts
    }

    private fun level(document: LevelDocument): Checked<BackedUpLevel> = when {
        document.format != LevelDocument.FORMAT -> Checked.Failed(ImportProblem.UnknownFormat)

        document.formatVersion > LevelDocument.VERSION ->
            Checked.Failed(ImportProblem.NewerVersion(document.formatVersion))

        // The solver is not run again: a level that was kept passed it, and its mark says how.
        else -> when (val board = BoardChecks.board(document.board)) {
            is Checked.Failed -> board

            is Checked.Passed -> Checked.Passed(
                BackedUpLevel(
                    id = levelId(board.value),
                    board = board.value,
                    name = cleanName(document.name),
                    origin = cleanOrigin(document.origin),
                    verified = document.verified ?: false,
                    importedAt = document.createdAt
                )
            )
        }
    }

    private fun layout(positions: List<List<Int>>, name: String?): Checked<BackedUpLayout> =
        when (val layout = BoardChecks.layout(positions)) {
            is Checked.Failed -> layout

            // The same rules as a layout file: one the generator cannot clear must not get in.
            is Checked.Passed -> if (KmahjonggImport.check(layout.value) == null) {
                Checked.Passed(BackedUpLayout(layout.value, cleanName(name)))
            } else {
                Checked.Failed(ImportProblem.Unsolvable)
            }
        }
}
