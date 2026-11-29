// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.io

import android.content.res.Resources
import com.qtekfun.ultimatemahjong.R
import com.qtekfun.ultimatemahjong.engine.format.KmahjonggParseResult
import com.qtekfun.ultimatemahjong.engine.format.validation.BackupSection
import com.qtekfun.ultimatemahjong.engine.format.validation.ImportProblem
import com.qtekfun.ultimatemahjong.engine.format.validation.LayoutFileProblem
import com.qtekfun.ultimatemahjong.engine.layout.LayoutProblem

/** A face id quoted from a file is shown only this far. */
private const val QUOTED = 12

/*
 * The message of every way a file can be refused (design §7.3). They name the rule that failed and, where it helps,
 * which tile, position or level of the file, counting from 1.
 */

internal fun Resources.message(failure: ImportFailure): String = when (failure) {
    ImportFailure.Unreadable -> getString(R.string.import_unreadable)
    ImportFailure.FileTooLarge -> getString(R.string.import_file_too_large)
    is ImportFailure.Invalid -> message(failure.problem)
    is ImportFailure.Layout -> message(failure.problem)
}

internal fun Resources.message(problem: LayoutFileProblem): String = when (problem) {
    is LayoutFileProblem.Unparsable -> message(problem.failure)
    is LayoutFileProblem.Invalid -> message(problem.problem)
    is LayoutFileProblem.TooManyTiles -> getString(R.string.problem_layout_tiles, problem.count)
    LayoutFileProblem.CannotBeDealt -> getString(R.string.problem_layout_undealable)
}

private fun Resources.message(failure: KmahjonggParseResult.Failure): String = when (failure) {
    KmahjonggParseResult.UnknownFormat -> getString(R.string.problem_layout_format)

    is KmahjonggParseResult.InvalidDimension -> getString(R.string.problem_layout_dimension, failure.line)

    KmahjonggParseResult.MissingDimension -> getString(R.string.problem_layout_no_dimension)

    is KmahjonggParseResult.WrongGridSize ->
        getString(R.string.problem_layout_grid, failure.expected, failure.actual)

    is KmahjonggParseResult.InconsistentQuarter ->
        getString(R.string.problem_layout_quarter, failure.line, failure.column)

    is KmahjonggParseResult.StrayQuarter -> getString(R.string.problem_layout_stray, failure.line, failure.column)
}

// A flat list with one branch for each problem; splitting it would only hide which are covered.
@Suppress("CyclomaticComplexMethod")
internal fun Resources.message(problem: ImportProblem): String = when (problem) {
    ImportProblem.NotJson -> getString(R.string.problem_not_json)

    ImportProblem.TooLarge -> getString(R.string.problem_too_large)

    ImportProblem.UnknownFormat -> getString(R.string.problem_unknown_format)

    is ImportProblem.NewerVersion -> getString(R.string.problem_newer_version)

    ImportProblem.Malformed -> getString(R.string.problem_malformed)

    is ImportProblem.SizeMismatch -> getString(R.string.problem_size_mismatch, problem.positions, problem.tiles)

    is ImportProblem.BadPosition -> getString(R.string.problem_bad_position, problem.index + 1)

    is ImportProblem.BadLayout -> message(problem.problem)

    is ImportProblem.UnknownFace ->
        getString(R.string.problem_unknown_face, problem.index + 1, problem.face.take(QUOTED))

    is ImportProblem.UnpairedFace -> getString(R.string.problem_unpaired_face, problem.face.id)

    ImportProblem.UnpairedFlowers -> getString(R.string.problem_unpaired_flowers)

    ImportProblem.Unsolvable -> getString(R.string.problem_unsolvable)

    is ImportProblem.BadLevelCount -> getString(R.string.problem_level_count, problem.count)

    is ImportProblem.InPack -> getString(R.string.problem_in_pack, problem.level + 1, message(problem.problem))

    is ImportProblem.InBackup -> getString(
        R.string.problem_in_backup,
        getString(title(problem.section)),
        problem.index + 1,
        message(problem.problem)
    )
}

private fun title(section: BackupSection): Int = when (section) {
    BackupSection.Path -> R.string.backup_section_path
    BackupSection.Games -> R.string.backup_section_games
    BackupSection.Levels -> R.string.files_imported_title
    BackupSection.Layouts -> R.string.files_layouts_title
}

internal fun Resources.message(problem: LayoutProblem): String = when (problem) {
    is LayoutProblem.BadTileCount -> getString(R.string.problem_tile_count, problem.count)

    is LayoutProblem.OutOfRange -> getString(R.string.problem_out_of_range, problem.index + 1)

    is LayoutProblem.DuplicatePosition ->
        getString(R.string.problem_duplicate_position, problem.first + 1, problem.second + 1)

    is LayoutProblem.SameLayerOverlap -> getString(R.string.problem_overlap, problem.first + 1, problem.second + 1)

    is LayoutProblem.Unsupported -> getString(R.string.problem_unsupported, problem.index + 1)
}
