// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.data

import androidx.room.withTransaction
import com.qtekfun.ultimatemahjong.engine.format.AppInfo
import com.qtekfun.ultimatemahjong.engine.format.BackupDocument
import com.qtekfun.ultimatemahjong.engine.format.BackupGame
import com.qtekfun.ultimatemahjong.engine.format.BackupJson
import com.qtekfun.ultimatemahjong.engine.format.BackupPath
import com.qtekfun.ultimatemahjong.engine.format.BackupSolved
import com.qtekfun.ultimatemahjong.engine.format.validation.BackedUpGame
import com.qtekfun.ultimatemahjong.engine.format.validation.Backup
import com.qtekfun.ultimatemahjong.engine.format.validation.BackupImport
import com.qtekfun.ultimatemahjong.engine.format.validation.LayoutImport
import com.qtekfun.ultimatemahjong.engine.format.validation.LayoutImportResult
import com.qtekfun.ultimatemahjong.engine.format.validation.LevelImport
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeParseException

private val MODES = mapOf(GameMode.Path to "path", GameMode.Free to "free", GameMode.Imported to "imported")
private val RESULTS = mapOf(GameResult.Won to "won", GameResult.NoPairs to "noPairs", GameResult.Exited to "exited")

/** All the data of the app as one file, and back (R-EXP-6, design §7.4). */
class BackupStore(
    private val database: GameDatabase,
    private val settings: SettingsBackup,
    private val app: AppInfo,
    private val now: () -> Instant = Instant::now
) {
    /** The backup file, or null if there is so much that it could not be read back. */
    suspend fun export(): ExportFile? {
        val created = now()
        val values = settings.read()
        // One transaction, so that the parts agree with each other.
        val document = database.withTransaction { document(created, values) }
        val text = BackupJson.encode(document)
        if (text.encodeToByteArray().size > BackupDocument.MAX_BYTES || !BackupImport.fits(text)) return null
        val day = created.atZone(ZoneOffset.UTC).toLocalDate()
        return ExportFile("ultimatemahjong-backup-$day.json", text)
    }

    /** Replaces the data of the app with [backup], all of it or nothing. The game in progress stays. */
    suspend fun restore(backup: Backup) {
        database.withTransaction { replace(database.backup(), backup) }
        settings.restore(backup.settings)
    }

    private suspend fun document(created: Instant, values: Map<String, String>): BackupDocument {
        val dao = database.backup()
        val progress = dao.progress()
        return BackupDocument(
            format = BackupDocument.FORMAT,
            formatVersion = BackupDocument.VERSION,
            createdAt = created.toString(),
            app = app,
            settings = values,
            path = BackupPath(
                currentLevel = progress?.currentLevel ?: 1,
                highestSolved = progress?.highestSolved ?: 0,
                solved = dao.solved().map { BackupSolved(it.level, it.solvedAt) }
            ),
            games = dao.games().map(::backedUp),
            imported = dao.imported().mapNotNull { entity ->
                LevelImport().document(entity.json)?.copy(
                    name = entity.name,
                    createdAt = Instant.ofEpochMilli(entity.importedAt).toString(),
                    verified = entity.verified
                )
            },
            customLayouts = dao.layouts().mapNotNull {
                (LayoutImport.read(it.json) as? LayoutImportResult.Success)?.document
            }
        )
    }

    private fun backedUp(record: GameRecord) = BackupGame(
        mode = MODES.getValue(record.mode),
        pathLevel = record.pathLevel,
        difficulty = record.difficulty,
        generatorVersion = record.generatorVersion,
        seed = record.seed,
        layoutId = record.layoutId,
        tileCount = record.tileCount,
        startedAt = record.startedAt,
        endedAt = record.endedAt,
        activeMs = record.activeMs,
        hints = record.hints,
        undos = record.undos,
        result = RESULTS.getValue(record.result),
        level = record.level
    )

    private suspend fun replace(dao: BackupDao, backup: Backup) {
        dao.deleteGames()
        dao.deleteProgress()
        dao.deleteSolved()
        dao.deleteImported()
        dao.deleteLayouts()
        dao.insertGames(backup.games.map(::record))
        val path = backup.path
        if (path.currentLevel > 1 || path.highestSolved > 0) {
            dao.insertProgress(PathProgressEntity(0, path.currentLevel, path.highestSolved))
        }
        dao.insertSolved(path.solved.map { SolvedLevel(it.level, it.solvedAt) })
        dao.insertImported(backup.levels.map { importedEntity(it, millis(it.importedAt)) })
        dao.insertLayouts(backup.layouts.map { customLayoutEntity(it.layout, it.name) })
    }

    private fun record(backedUp: BackedUpGame): GameRecord {
        val game = backedUp.game
        return GameRecord(
            mode = MODES.entries.first { it.value == game.mode }.key,
            pathLevel = game.pathLevel,
            difficulty = game.difficulty,
            generatorVersion = game.generatorVersion,
            seed = game.seed,
            layoutId = game.layoutId,
            tileCount = game.tileCount,
            startedAt = game.startedAt,
            endedAt = game.endedAt,
            activeMs = game.activeMs,
            hints = game.hints,
            undos = game.undos,
            result = RESULTS.entries.first { it.value == game.result }.key,
            // Written anew from what was checked.
            level = backedUp.board?.let { levelFile(it, backedUp.origin) }
        )
    }

    private fun millis(instant: String?): Long = try {
        instant?.let { Instant.parse(it).toEpochMilli() } ?: now().toEpochMilli()
    } catch (_: DateTimeParseException) {
        now().toEpochMilli()
    } catch (_: ArithmeticException) {
        now().toEpochMilli()
    }
}
