// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.format.validation

import com.qtekfun.ultimatemahjong.engine.format.LayoutDocument
import com.qtekfun.ultimatemahjong.engine.model.Layout

sealed interface LayoutImportResult {
    data class Success(val layout: Layout, val document: LayoutDocument) : LayoutImportResult

    data class Rejected(val problem: ImportProblem) : LayoutImportResult
}

/** Reads a layout file (design §7.5): bundled assets, custom layouts and backups. */
object LayoutImport {
    fun read(text: String): LayoutImportResult {
        val header = DocumentReader.header(text, mapOf(LayoutDocument.FORMAT to LayoutDocument.VERSION))
        val document = when (header) {
            is Checked.Failed -> header
            is Checked.Passed -> DocumentReader.decode(header.value, LayoutDocument.serializer())
        }
        return when (document) {
            is Checked.Failed -> LayoutImportResult.Rejected(document.problem)

            is Checked.Passed -> when (val layout = BoardChecks.layout(document.value.positions)) {
                is Checked.Failed -> LayoutImportResult.Rejected(layout.problem)
                is Checked.Passed -> LayoutImportResult.Success(layout.value, document.value)
            }
        }
    }
}
