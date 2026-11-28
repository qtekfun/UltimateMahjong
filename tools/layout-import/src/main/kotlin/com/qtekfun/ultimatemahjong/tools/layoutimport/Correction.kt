// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.tools.layoutimport

/** A known typo in an upstream file. [line] and [column] start at 1. */
data class Correction(val file: String, val line: Int, val column: Int, val wrong: String, val right: String)

/** Typos listed in docs/research/layouts.md; the owner chose to correct them here and keep the parser strict. */
val KNOWN_CORRECTIONS = listOf(
    Correction("castle", line = 45, column = 16, wrong = "32", right = "43"),
    Correction("castle", line = 62, column = 16, wrong = "32", right = "43"),
    Correction("crab", line = 45, column = 16, wrong = "32", right = "43")
)

/** Applies the corrections of [file] to [text]. Fails if the upstream file no longer has the expected typo. */
fun correct(file: String, text: String, corrections: List<Correction> = KNOWN_CORRECTIONS): String {
    val lines = text.split('\n').toMutableList()
    corrections.filter { it.file == file }.forEach { correction ->
        val line = lines[correction.line - 1]
        val start = correction.column - 1
        check(line.startsWith(correction.wrong, start)) {
            "$file line ${correction.line}: expected the typo ${correction.wrong}, update the correction list"
        }
        lines[correction.line - 1] = line.replaceRange(start, start + correction.wrong.length, correction.right)
    }
    return lines.joinToString("\n")
}
