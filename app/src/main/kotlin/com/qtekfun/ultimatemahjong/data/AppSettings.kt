// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.data

import com.qtekfun.ultimatemahjong.engine.rules.UndoPolicy
import com.qtekfun.ultimatemahjong.ui.board.BoardStyle
import com.qtekfun.ultimatemahjong.ui.board.TileTheme

/** How much undo there is (R-HELP-3). */
enum class UndoMode { Off, Limited, Unlimited }

/** Light or dark, as the system says or chosen by hand (R-UI-1). */
enum class ThemeMode {
    System,
    Light,
    Dark;

    fun isDark(systemIsDark: Boolean): Boolean = when (this) {
        System -> systemIsDark
        Light -> false
        Dark -> true
    }
}

/** The undos per game that can be chosen when undo is limited. */
@Suppress("MagicNumber") // The choices of R-HELP-3 themselves.
val UNDO_LIMITS = listOf(1, 3, 5, 10)

private const val DEFAULT_UNDO_LIMIT = 3

/** Every setting of design §9.1, with its default. The language is kept by the system, not here. */
data class AppSettings(
    val undoMode: UndoMode = UndoMode.Unlimited,
    val undoLimit: Int = DEFAULT_UNDO_LIMIT,
    val tileTheme: TileTheme = TileTheme.Classic,
    val indexLabels: Boolean = false,
    val dimBlocked: Boolean = false,
    /** Free mode may use boards beyond 144 tiles (R-MODE-7). */
    val largeBoards: Boolean = false,
    /** No sound by default (R-AA-4). */
    val tileSound: Boolean = false,
    val haptics: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.System,
    val dynamicColor: Boolean = false
) {
    val undoPolicy: UndoPolicy
        get() = when (undoMode) {
            UndoMode.Off -> UndoPolicy.Off
            UndoMode.Limited -> UndoPolicy.Limited(undoLimit)
            UndoMode.Unlimited -> UndoPolicy.Unlimited
        }

    val boardStyle: BoardStyle get() = BoardStyle(tileTheme, indexLabels, dimBlocked)
}
