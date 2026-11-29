// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.game

/** What the player can do on the game screen. */
data class GameActions(
    val tap: (Int) -> Unit,
    val hint: () -> Unit,
    val undo: () -> Unit,
    val redo: () -> Unit,
    val restart: () -> Unit,
    val exit: () -> Unit,
    val export: () -> Unit = {}
)
