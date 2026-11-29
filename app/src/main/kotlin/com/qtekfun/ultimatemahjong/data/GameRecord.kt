// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import com.qtekfun.ultimatemahjong.engine.format.LevelOrigin
import com.qtekfun.ultimatemahjong.engine.rules.GameState
import com.qtekfun.ultimatemahjong.engine.rules.GameStatus
import kotlinx.coroutines.flow.Flow

/** How a game was started. */
enum class GameMode { Path, Free, Imported }

/** How a game ended. [NoPairs]: it was given up with no matchable pair left. */
enum class GameResult { Won, NoPairs, Exited }

/** When a game ran: wall clock times in milliseconds since the epoch, and the time actively spent on it. */
data class PlayTime(val startedAt: Long, val endedAt: Long, val activeMs: Long)

/**
 * One finished or abandoned game (R-STAT-1). [level] is a level file that replays free and imported games; a path level
 * is generated again from its number.
 */
@Entity(tableName = "game_record")
data class GameRecord(
    val mode: GameMode,
    val pathLevel: Int?,
    val difficulty: Int?,
    val generatorVersion: Int?,
    /** Hexadecimal, as in level files. */
    val seed: String?,
    /** "procedural", "classic:<id>" or "custom:<id>". */
    val layoutId: String?,
    val tileCount: Int,
    val startedAt: Long,
    val endedAt: Long,
    val activeMs: Long,
    val hints: Int,
    val undos: Int,
    val result: GameResult,
    val level: String?,
    @PrimaryKey(autoGenerate = true) val id: Long = 0
) {
    companion object {
        fun of(game: GameState, origin: LevelOrigin?, time: PlayTime, result: GameResult): GameRecord {
            val mode = when (origin?.mode) {
                "path" -> GameMode.Path
                "imported" -> GameMode.Imported
                else -> GameMode.Free
            }
            return GameRecord(
                mode = mode,
                pathLevel = origin?.pathLevel,
                difficulty = origin?.difficulty,
                generatorVersion = origin?.generatorVersion,
                seed = origin?.seed,
                layoutId = origin?.layout,
                tileCount = game.deal.board.size,
                startedAt = time.startedAt,
                endedAt = time.endedAt,
                activeMs = time.activeMs,
                hints = game.hintsUsed,
                undos = game.undosUsed,
                result = result,
                level = if (mode == GameMode.Path) null else levelFile(game.deal.board, origin)
            )
        }
    }
}

/**
 * The result of giving up this game, or null if nothing was ever done in it, in which case there is no game to speak
 * of. A solved game cannot be given up.
 */
fun GameState.abandonedAs(): GameResult? {
    val untouched = history.isEmpty() && redo.isEmpty() && hintsUsed == 0 && undosUsed == 0
    return when {
        untouched || status == GameStatus.Won -> null
        status == GameStatus.Stuck -> GameResult.NoPairs
        else -> GameResult.Exited
    }
}

@Dao
interface GameRecordDao {
    @Insert
    suspend fun insert(record: GameRecord)

    /** The oldest game first. */
    @Query("SELECT * FROM game_record ORDER BY endedAt, id")
    suspend fun all(): List<GameRecord>

    /** The latest game first, kept up to date. */
    @Query("SELECT * FROM game_record ORDER BY endedAt DESC, id DESC")
    fun watchAll(): Flow<List<GameRecord>>

    /** The latest [limit] free games that ended solved or with no pair left (design §9.3), the latest first. */
    @Query(
        "SELECT * FROM game_record WHERE mode = 'Free' AND result IN ('Won', 'NoPairs') AND difficulty IS NOT NULL " +
            "ORDER BY endedAt DESC, id DESC LIMIT :limit"
    )
    fun watchFreeOutcomes(limit: Int): Flow<List<GameRecord>>

    /** Resets the statistics (R-STAT-5). */
    @Query("DELETE FROM game_record")
    suspend fun deleteAll()
}

/** Keeps the history of games. */
fun interface GameLog {
    suspend fun add(record: GameRecord)
}
