// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private const val ONLY_ROW = 0
private const val FIRST_LEVEL = 1

@Dao
interface PathDao {
    @Query("SELECT * FROM path_progress WHERE id = 0")
    fun watchProgress(): Flow<PathProgressEntity?>

    @Query("SELECT * FROM path_progress WHERE id = 0")
    suspend fun progress(): PathProgressEntity?

    /** The latest level of the path first. */
    @Query("SELECT * FROM path_solved ORDER BY level DESC")
    fun watchSolved(): Flow<List<SolvedLevel>>

    @Upsert
    suspend fun upsert(progress: PathProgressEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(solved: SolvedLevel)

    @Query("DELETE FROM path_progress")
    suspend fun deleteProgress()

    @Query("DELETE FROM path_solved")
    suspend fun deleteSolved()

    /**
     * Winning a level moves the path on; a replay of an earlier one changes nothing (R-MODE-2, R-MODE-3). Neither does
     * a level the path has not reached, which the history can offer after a reset.
     */
    @Transaction
    suspend fun solve(level: Int, solvedAt: Long) {
        val before = progress()
        if (level > (before?.currentLevel ?: FIRST_LEVEL)) return
        upsert(
            PathProgressEntity(
                id = ONLY_ROW,
                currentLevel = maxOf(before?.currentLevel ?: FIRST_LEVEL, level + 1),
                highestSolved = maxOf(before?.highestSolved ?: 0, level)
            )
        )
        insert(SolvedLevel(level, solvedAt))
    }

    /** Back to the first level, with nothing solved (R-STAT-5). */
    @Transaction
    suspend fun reset() {
        deleteProgress()
        deleteSolved()
    }
}

/** Where the player is on the path (R-MODE-1), kept up to date. */
class PathProgress(dao: PathDao) {
    val currentLevel: Flow<Int> = dao.watchProgress().map { it?.currentLevel ?: FIRST_LEVEL }

    val solved: Flow<List<SolvedLevel>> = dao.watchSolved()
}

/** The history in the database. A won path level moves the path on in the same transaction. */
class RoomGameLog(private val database: GameDatabase) : GameLog {
    override suspend fun add(record: GameRecord) = database.withTransaction {
        database.gameRecords().insert(record)
        if (record.result == GameResult.Won && record.pathLevel != null) {
            database.path().solve(record.pathLevel, record.endedAt)
        }
    }
}
