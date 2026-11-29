// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Writes the game and the history in the order the changes happen. [scope] outlives the screens, so a write is not
 * cancelled by leaving the game.
 */
class GameAutosave(
    private val store: SavedGameStore,
    private val scope: CoroutineScope,
    private val log: GameLog = GameLog {}
) {
    // Fair: writers get it in the order they asked.
    private val lock = Mutex()

    suspend fun load(): SavedGame? = lock.withLock { store.load() }

    fun save(game: SavedGame) = write { store.save(game) }

    fun clear() = write { store.clear() }

    fun record(record: GameRecord) = write { log.add(record) }

    private fun write(change: suspend () -> Unit) {
        scope.launch { lock.withLock { change() } }
    }
}
