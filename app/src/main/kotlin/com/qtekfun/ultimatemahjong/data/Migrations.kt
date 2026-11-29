// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Version 1 had only the saved game, which is kept. Version 2 adds when it started and whether its seed was typed, and
 * every other table of design §9.1.
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        listOf(
            "ALTER TABLE `saved_game` ADD COLUMN `startedAt` INTEGER NOT NULL DEFAULT 0",
            "ALTER TABLE `saved_game` ADD COLUMN `typedSeed` INTEGER NOT NULL DEFAULT 0",
            "CREATE TABLE IF NOT EXISTS `game_record` (`mode` TEXT NOT NULL, `pathLevel` INTEGER, " +
                "`difficulty` INTEGER, `generatorVersion` INTEGER, `seed` TEXT, `layoutId` TEXT, " +
                "`tileCount` INTEGER NOT NULL, `startedAt` INTEGER NOT NULL, `endedAt` INTEGER NOT NULL, " +
                "`activeMs` INTEGER NOT NULL, `hints` INTEGER NOT NULL, `undos` INTEGER NOT NULL, " +
                "`result` TEXT NOT NULL, `level` TEXT, `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL)",
            "CREATE TABLE IF NOT EXISTS `path_progress` (`id` INTEGER NOT NULL, `currentLevel` INTEGER NOT NULL, " +
                "`highestSolved` INTEGER NOT NULL, PRIMARY KEY(`id`))",
            "CREATE TABLE IF NOT EXISTS `path_solved` (`level` INTEGER NOT NULL, `solvedAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`level`))",
            "CREATE TABLE IF NOT EXISTS `imported_level` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, " +
                "`json` TEXT NOT NULL, `verified` INTEGER NOT NULL, `importedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
            "CREATE TABLE IF NOT EXISTS `custom_layout` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, " +
                "`json` TEXT NOT NULL, PRIMARY KEY(`id`))"
        ).forEach(db::execSQL)
    }
}
