// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.data

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.qtekfun.ultimatemahjong.engine.format.BoardData
import com.qtekfun.ultimatemahjong.engine.format.LevelDocument
import com.qtekfun.ultimatemahjong.engine.format.LevelJson
import com.qtekfun.ultimatemahjong.engine.format.LevelOrigin
import com.qtekfun.ultimatemahjong.engine.format.validation.BackedUpLevel
import com.qtekfun.ultimatemahjong.engine.format.validation.ImportedLevel
import com.qtekfun.ultimatemahjong.engine.format.validation.LevelImport
import com.qtekfun.ultimatemahjong.engine.format.validation.LevelImportResult
import com.qtekfun.ultimatemahjong.engine.format.validation.cleanName
import com.qtekfun.ultimatemahjong.engine.format.validation.cleanOrigin
import com.qtekfun.ultimatemahjong.engine.model.Board
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

/** How the origin of a game played from the Imported list says its mode. */
const val IMPORTED_MODE = "imported"

@Dao
interface ImportedLevelDao {
    /** The latest import first, and the levels of one import in their order. */
    @Query("SELECT * FROM imported_level ORDER BY importedAt DESC, rowid")
    fun watch(): Flow<List<ImportedLevelEntity>>

    @Query("SELECT id FROM imported_level")
    suspend fun ids(): List<String>

    @Query("SELECT * FROM imported_level WHERE id = :id")
    suspend fun find(id: String): ImportedLevelEntity?

    @Upsert
    suspend fun upsert(levels: List<ImportedLevelEntity>)

    @Query("DELETE FROM imported_level WHERE id = :id")
    suspend fun delete(id: String)
}

/** Everything the player has imported. */
class Library(val levels: ImportedLevels, val layouts: CustomLayouts)

/** One entry of the Imported list. [name] is empty for a level that came without one. */
data class ImportedItem(
    val id: String,
    val name: String,
    val tileCount: Int,
    val difficulty: Int?,
    val verified: Boolean
)

/** [level] as it is kept: rebuilt from its board, with nothing of the file that the app does not use. */
internal fun importedEntity(level: BackedUpLevel, importedAt: Long): ImportedLevelEntity {
    val document = LevelDocument(
        format = LevelDocument.FORMAT,
        formatVersion = LevelDocument.VERSION,
        id = level.id,
        name = level.name,
        origin = level.origin ?: LevelOrigin(type = IMPORTED_MODE),
        board = BoardData.of(level.board)
    )
    return ImportedLevelEntity(level.id, level.name, LevelJson.encode(document), level.verified, importedAt)
}

/** The levels the player has imported (R-EXP-4). */
class ImportedLevels(private val dao: ImportedLevelDao, private val clock: () -> Long = System::currentTimeMillis) {
    val items: Flow<List<ImportedItem>> = dao.watch()
        .map { entities -> entities.mapNotNull(::item) }
        .flowOn(Dispatchers.Default)

    suspend fun ids(): Set<String> = dao.ids().toSet()

    /** Keeps [levels], which passed validation; one with the id of a level already kept takes its place. */
    suspend fun add(levels: List<ImportedLevel>, packName: String?) {
        val now = clock()
        val pack = cleanName(packName)
        dao.upsert(
            levels.mapIndexed { index, level ->
                val name = cleanName(level.document.name)
                    .ifEmpty { if (pack.isEmpty()) "" else "$pack ${index + 1}" }
                val origin = cleanOrigin(level.document.origin)
                importedEntity(BackedUpLevel(level.id, level.board, name, origin, level.verified, null), now)
            }
        )
    }

    suspend fun delete(id: String) = dao.delete(id)

    /** The level file kept for [id]. */
    suspend fun file(id: String): String? = dao.find(id)?.json

    /**
     * The deal of [id] and the origin its game has. A game of an imported level is never a path level, so that it moves
     * nothing on. Null if the level is gone or damaged.
     */
    suspend fun open(id: String): Pair<Board, LevelOrigin>? {
        val text = file(id) ?: return null
        val read = LevelImport(solverBudget = 0).read(text) as? LevelImportResult.Success
        return read?.levels?.singleOrNull()?.let {
            val origin = it.document.origin ?: LevelOrigin(type = IMPORTED_MODE)
            it.board to origin.copy(mode = IMPORTED_MODE, pathLevel = null)
        }
    }

    private fun item(entity: ImportedLevelEntity): ImportedItem? = LevelImport().document(entity.json)?.let {
        ImportedItem(entity.id, entity.name, it.board.tiles.size, it.origin?.difficulty, entity.verified)
    }
}
