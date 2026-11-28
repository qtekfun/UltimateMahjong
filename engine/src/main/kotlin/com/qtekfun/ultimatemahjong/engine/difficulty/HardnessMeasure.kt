// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.difficulty

import com.qtekfun.ultimatemahjong.engine.model.Board
import com.qtekfun.ultimatemahjong.engine.rng.Pcg32

/** Scores how hard a deal is; higher is harder. */
fun interface HardnessMeasure {
    fun score(board: Board, params: DifficultyParams, rng: Pcg32): Double
}

/** Placeholder until the playout evaluator exists (T4.1): every deal scores the same, so the first candidate wins. */
val STUB_HARDNESS = HardnessMeasure { _, _, _ -> 0.0 }
