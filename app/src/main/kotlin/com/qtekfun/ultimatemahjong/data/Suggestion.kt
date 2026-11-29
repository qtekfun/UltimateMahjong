// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.data

import com.qtekfun.ultimatemahjong.engine.difficulty.FreeOutcome
import com.qtekfun.ultimatemahjong.engine.difficulty.SUGGESTION_GAMES
import com.qtekfun.ultimatemahjong.engine.difficulty.suggestedDifficulty
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/** The difficulty suggested for free mode (R-STAT-4), kept up to date with the history and the path. */
fun suggestions(records: GameRecordDao, path: PathDao): Flow<Int> =
    combine(records.watchFreeOutcomes(SUGGESTION_GAMES), path.watchProgress()) { games, progress ->
        suggestedDifficulty(
            games.map { FreeOutcome(it.difficulty!!, it.result == GameResult.Won, it.hints, it.undos) },
            progress?.currentLevel
        )
    }.distinctUntilChanged()
