// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

/**
 * Everything a backup reads and replaces (R-EXP-6). The saved game is not part of a backup (design §7.4). Kept apart
 * from the other queries, so that a new table is hard to forget here.
 */
@Dao
// One query for each table and thing done with it: splitting the interface would hide a missing one.
@Suppress("TooManyFunctions")
interface BackupDao {
    @Query("SELECT * FROM game_record ORDER BY endedAt, id")
    suspend fun games(): List<GameRecord>

    @Query("SELECT * FROM path_progress WHERE id = 0")
    suspend fun progress(): PathProgressEntity?

    @Query("SELECT * FROM path_solved ORDER BY level")
    suspend fun solved(): List<SolvedLevel>

    /** In the order they were added, which the Imported list keeps within one import. */
    @Query("SELECT * FROM imported_level ORDER BY importedAt, rowid")
    suspend fun imported(): List<ImportedLevelEntity>

    @Query("SELECT * FROM custom_layout ORDER BY id")
    suspend fun layouts(): List<CustomLayoutEntity>

    @Query("DELETE FROM game_record")
    suspend fun deleteGames()

    @Query("DELETE FROM path_progress")
    suspend fun deleteProgress()

    @Query("DELETE FROM path_solved")
    suspend fun deleteSolved()

    @Query("DELETE FROM imported_level")
    suspend fun deleteImported()

    @Query("DELETE FROM custom_layout")
    suspend fun deleteLayouts()

    @Insert
    suspend fun insertGames(games: List<GameRecord>)

    @Insert
    suspend fun insertProgress(progress: PathProgressEntity)

    @Insert
    suspend fun insertSolved(solved: List<SolvedLevel>)

    @Insert
    suspend fun insertImported(levels: List<ImportedLevelEntity>)

    @Insert
    suspend fun insertLayouts(layouts: List<CustomLayoutEntity>)
}
