// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/*
 * The other tables of design §9.1. They are all part of version 2 of the schema, so that the features that fill them
 * need no migration of their own.
 */

/** A single row: where the player is on the path. */
@Entity(tableName = "path_progress")
data class PathProgressEntity(@PrimaryKey val id: Int, val currentLevel: Int, val highestSolved: Int)

/** A path level solved at least once; [solvedAt] is the first time, in milliseconds since the epoch. */
@Entity(tableName = "path_solved")
data class SolvedLevel(@PrimaryKey val level: Int, val solvedAt: Long)

@Entity(tableName = "imported_level")
data class ImportedLevelEntity(
    @PrimaryKey val id: String,
    val name: String,
    val json: String,
    val verified: Boolean,
    val importedAt: Long
)

@Entity(tableName = "custom_layout")
data class CustomLayoutEntity(@PrimaryKey val id: String, val name: String, val json: String)
