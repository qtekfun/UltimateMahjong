// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.format.validation

import com.qtekfun.ultimatemahjong.engine.layout.LayoutProblem
import com.qtekfun.ultimatemahjong.engine.model.Face

/** Why a file was rejected, in the order of design §7.3. Indices refer to the arrays in the file. */
sealed interface ImportProblem {
    data object NotJson : ImportProblem

    /** More in the file than can be read on a phone. */
    data object TooLarge : ImportProblem

    data object UnknownFormat : ImportProblem

    /** "Made with a newer version". */
    data class NewerVersion(val version: Int) : ImportProblem

    /** A known format with missing or wrongly typed fields. */
    data object Malformed : ImportProblem

    data class SizeMismatch(val positions: Int, val tiles: Int) : ImportProblem

    /** A position that is not a triple of numbers. */
    data class BadPosition(val index: Int) : ImportProblem

    /** Tile count, range, duplicate or overlap. */
    data class BadLayout(val problem: LayoutProblem) : ImportProblem

    data class UnknownFace(val index: Int, val face: String) : ImportProblem

    data class UnpairedFace(val face: Face) : ImportProblem

    /**
     * An odd number of flowers. The tile count is even, so an odd number of seasons never comes alone: it is reported
     * through the class that is odd with it.
     */
    data object UnpairedFlowers : ImportProblem

    /** "This level cannot be solved". */
    data object Unsolvable : ImportProblem

    data class BadLevelCount(val count: Int) : ImportProblem

    /** The first invalid entry of a backup. */
    data class InBackup(val section: BackupSection, val index: Int, val problem: ImportProblem) : ImportProblem

    /** The first invalid level of a pack. */
    data class InPack(val level: Int, val problem: ImportProblem) : ImportProblem
}
