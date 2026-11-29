// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.data

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Upsert

/** There is never more than one saved game. */
private const val ONLY_ROW = 0

@Entity(tableName = "saved_game")
data class SavedGameEntity(
    @PrimaryKey val id: Int,
    val level: String,
    val history: String,
    val redo: String,
    val hintsUsed: Int,
    val undosUsed: Int,
    val activeMs: Long,
    val open: Boolean,
    @ColumnInfo(defaultValue = "0") val startedAt: Long,
    @ColumnInfo(defaultValue = "0") val typedSeed: Boolean
)

@Dao
interface SavedGameDao {
    @Query("SELECT * FROM saved_game WHERE id = 0")
    suspend fun find(): SavedGameEntity?

    @Upsert
    suspend fun upsert(game: SavedGameEntity)

    @Query("DELETE FROM saved_game")
    suspend fun delete()
}

/** Schema changes need an explicit, tested migration (design §9.1). The schema is exported to app/schemas/. */
@Database(
    entities = [
        SavedGameEntity::class,
        GameRecord::class,
        PathProgressEntity::class,
        SolvedLevel::class,
        ImportedLevelEntity::class,
        CustomLayoutEntity::class
    ],
    version = 2
)
abstract class GameDatabase : RoomDatabase() {
    abstract fun savedGames(): SavedGameDao

    abstract fun gameRecords(): GameRecordDao

    abstract fun path(): PathDao

    abstract fun importedLevels(): ImportedLevelDao

    abstract fun customLayouts(): CustomLayoutDao

    abstract fun backup(): BackupDao

    companion object {
        const val NAME = "ultimatemahjong.db"
    }
}

class RoomSavedGameStore(private val dao: SavedGameDao) : SavedGameStore {
    override suspend fun load(): SavedGame? = dao.find()?.let {
        SavedGame(
            level = it.level,
            history = it.history,
            redo = it.redo,
            hintsUsed = it.hintsUsed,
            undosUsed = it.undosUsed,
            activeMs = it.activeMs,
            open = it.open,
            startedAt = it.startedAt,
            typedSeed = it.typedSeed
        )
    }

    override suspend fun save(game: SavedGame) = dao.upsert(
        SavedGameEntity(
            id = ONLY_ROW,
            level = game.level,
            history = game.history,
            redo = game.redo,
            hintsUsed = game.hintsUsed,
            undosUsed = game.undosUsed,
            activeMs = game.activeMs,
            open = game.open,
            startedAt = game.startedAt,
            typedSeed = game.typedSeed
        )
    )

    override suspend fun clear() = dao.delete()
}
