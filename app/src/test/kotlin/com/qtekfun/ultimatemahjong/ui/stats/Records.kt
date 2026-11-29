// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.stats

import com.qtekfun.ultimatemahjong.data.GameMode
import com.qtekfun.ultimatemahjong.data.GameRecord
import com.qtekfun.ultimatemahjong.data.GameResult
import com.qtekfun.ultimatemahjong.engine.generate.GENERATOR_VERSION

private const val A_DAY = 86_400_000L
private const val NOVEMBER_2026 = 1_794_000_000_000L

/** A history entry ending on day [id], with no time, help or level kept. Tests copy in what else they need. */
internal fun aRecord(
    id: Long,
    mode: GameMode = GameMode.Free,
    difficulty: Int? = 5,
    result: GameResult = GameResult.Won,
    layoutId: String? = "procedural"
) = GameRecord(
    mode = mode,
    pathLevel = difficulty.takeIf { mode == GameMode.Path },
    difficulty = difficulty,
    generatorVersion = GENERATOR_VERSION,
    seed = null,
    layoutId = layoutId,
    tileCount = 4,
    startedAt = NOVEMBER_2026 + id * A_DAY,
    endedAt = NOVEMBER_2026 + id * A_DAY,
    activeMs = 0,
    hints = 0,
    undos = 0,
    result = result,
    level = null,
    id = id
)
