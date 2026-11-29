// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.game

import com.qtekfun.ultimatemahjong.data.GameAutosave
import com.qtekfun.ultimatemahjong.data.GameRecord
import com.qtekfun.ultimatemahjong.data.SavedGame
import com.qtekfun.ultimatemahjong.data.SavedGameStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

internal class MemoryStore : SavedGameStore {
    var saved: SavedGame? = null
    val records = mutableListOf<GameRecord>()

    /** An autosave that writes here at once. */
    fun autosave() = GameAutosave(this, CoroutineScope(Dispatchers.Unconfined), records::add)

    override suspend fun load() = saved

    override suspend fun save(game: SavedGame) {
        saved = game
    }

    override suspend fun clear() {
        saved = null
    }
}
