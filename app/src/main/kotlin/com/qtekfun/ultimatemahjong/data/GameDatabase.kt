// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.data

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
    val open: Boolean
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
@Database(entities = [SavedGameEntity::class], version = 1)
abstract class GameDatabase : RoomDatabase() {
    abstract fun savedGames(): SavedGameDao

    companion object {
        const val NAME = "ultimatemahjong.db"
    }
}

class RoomSavedGameStore(private val dao: SavedGameDao) : SavedGameStore {
    override suspend fun load(): SavedGame? = dao.find()?.let {
        SavedGame(it.level, it.history, it.redo, it.hintsUsed, it.undosUsed, it.activeMs, it.open)
    }

    override suspend fun save(game: SavedGame) = dao.upsert(
        SavedGameEntity(
            ONLY_ROW,
            game.level,
            game.history,
            game.redo,
            game.hintsUsed,
            game.undosUsed,
            game.activeMs,
            game.open
        )
    )

    override suspend fun clear() = dao.delete()
}
