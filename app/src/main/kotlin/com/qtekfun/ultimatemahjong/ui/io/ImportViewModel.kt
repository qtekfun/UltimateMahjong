// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.io

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qtekfun.ultimatemahjong.data.CUSTOM_PREFIX
import com.qtekfun.ultimatemahjong.data.CustomLayouts
import com.qtekfun.ultimatemahjong.data.Documents
import com.qtekfun.ultimatemahjong.data.Library
import com.qtekfun.ultimatemahjong.data.ReadResult
import com.qtekfun.ultimatemahjong.engine.format.LevelOrigin
import com.qtekfun.ultimatemahjong.engine.format.validation.ImportProblem
import com.qtekfun.ultimatemahjong.engine.format.validation.ImportedLevel
import com.qtekfun.ultimatemahjong.engine.format.validation.KmahjonggImport
import com.qtekfun.ultimatemahjong.engine.format.validation.KmahjonggImportResult
import com.qtekfun.ultimatemahjong.engine.format.validation.LayoutFileProblem
import com.qtekfun.ultimatemahjong.engine.format.validation.LevelImport
import com.qtekfun.ultimatemahjong.engine.format.validation.LevelImportResult
import com.qtekfun.ultimatemahjong.engine.format.validation.cleanName
import com.qtekfun.ultimatemahjong.engine.model.Board
import com.qtekfun.ultimatemahjong.engine.solve.NodeBudget
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The largest level or pack file read: well above a pack of the 2000 levels that are accepted. */
internal const val MAX_LEVEL_FILE_BYTES = 16 * 1024 * 1024

/** The largest layout file read: twice the largest grid the parser accepts. */
internal const val MAX_LAYOUT_FILE_BYTES = 2 * 1024 * 1024

private const val LAYOUT_SUFFIX = ".layout"

/** Why a file was not imported. */
sealed interface ImportFailure {
    data object Unreadable : ImportFailure

    data object FileTooLarge : ImportFailure

    data class Invalid(val problem: ImportProblem) : ImportFailure

    /** A KMahjongg layout file. */
    data class Layout(val problem: LayoutFileProblem) : ImportFailure
}

sealed interface ImportState {
    data object Idle : ImportState

    /** Checking the file. [total] is 0 while there is nothing to count. */
    data class Working(val done: Int = 0, val total: Int = 0) : ImportState

    data class Failed(val failure: ImportFailure) : ImportState

    /** [duplicates] of the levels are imported already, and the player says what to do with them. */
    data class Duplicates(
        val levels: List<ImportedLevel>,
        val packName: String?,
        val existing: Set<String>,
        val duplicates: Int
    ) : ImportState

    data class Done(val added: Int, val skipped: Int, val unverified: Int) : ImportState

    data class LayoutAdded(val tiles: Int) : ImportState
}

/**
 * Importing level, pack and layout files (R-EXP-4, R-EXP-5). The files come from anywhere: nothing in them is trusted.
 */
class ImportViewModel(
    private val documents: Documents,
    private val library: Library,
    private val background: CoroutineDispatcher = Dispatchers.Default,
    private val solverBudget: Int = NodeBudget.IMPORT
) : ViewModel() {
    private val mutableState = MutableStateFlow<ImportState>(ImportState.Idle)
    val state: StateFlow<ImportState> = mutableState.asStateFlow()

    private var job: Job? = null

    /** The document chosen in the file picker, or null if the picker was left. */
    fun levels(uri: Uri?) {
        if (uri == null) return
        run {
            when (val read = withContext(background) { documents.read(uri, MAX_LEVEL_FILE_BYTES) }) {
                ReadResult.Unreadable -> ImportState.Failed(ImportFailure.Unreadable)
                ReadResult.TooLarge -> ImportState.Failed(ImportFailure.FileTooLarge)
                is ReadResult.Text -> check(read.text)
            }
        }
    }

    private suspend fun check(text: String): ImportState {
        val existing = library.levels.ids()
        val result = withContext(background) {
            LevelImport(solverBudget).read(text, existing) { done, total ->
                // Cancelling stops between two levels.
                ensureActive()
                mutableState.value = ImportState.Working(done, total)
            }
        }
        return when (result) {
            is LevelImportResult.Rejected -> ImportState.Failed(ImportFailure.Invalid(result.problem))

            is LevelImportResult.Success -> {
                val duplicates = result.levels.map { it.id }.distinct().count { it in existing }
                if (duplicates > 0) {
                    ImportState.Duplicates(result.levels, result.packName, existing, duplicates)
                } else {
                    keep(result.levels, result.packName, emptySet())
                }
            }
        }
    }

    /** Adds the levels, replacing those already imported if [replace]. */
    fun duplicates(replace: Boolean) {
        val question = state.value as? ImportState.Duplicates ?: return
        run { keep(question.levels, question.packName, if (replace) emptySet() else question.existing) }
    }

    private suspend fun keep(levels: List<ImportedLevel>, packName: String?, skip: Set<String>): ImportState {
        val distinct = levels.distinctBy { it.id }
        val kept = distinct.filterNot { it.id in skip }
        library.levels.add(kept, packName)
        return ImportState.Done(kept.size, distinct.size - kept.size, kept.count { !it.verified })
    }

    /** A KMahjongg layout file chosen in the file picker, or null if the picker was left. */
    fun layout(uri: Uri?) {
        if (uri != null) run { importLayout(documents, library.layouts, uri, background) }
    }

    /** There is no file picker to choose from. */
    fun unavailable() {
        mutableState.value = ImportState.Failed(ImportFailure.Unreadable)
    }

    /** Stops the import, or closes its dialog. */
    fun dismiss() {
        job?.cancel()
        mutableState.value = ImportState.Idle
    }

    /** Deletes an imported level, or a custom layout if [id] names one. */
    fun delete(id: String) {
        viewModelScope.launch {
            if (id.startsWith(CUSTOM_PREFIX)) library.layouts.delete(id) else library.levels.delete(id)
        }
    }

    /** Hands the deal of an imported level to [play]. */
    fun open(id: String, play: (Board, LevelOrigin) -> Unit) {
        viewModelScope.launch {
            val level = withContext(background) { library.levels.open(id) }
            level?.let { play(it.first, it.second) }
        }
    }

    private fun run(work: suspend () -> ImportState) {
        job?.cancel()
        mutableState.value = ImportState.Working()
        job = viewModelScope.launch { mutableState.value = work() }
    }
}

/** Reads, checks and keeps a KMahjongg layout file (design §8). */
private suspend fun importLayout(
    documents: Documents,
    layouts: CustomLayouts,
    uri: Uri,
    background: CoroutineDispatcher
): ImportState {
    val (read, file) = withContext(background) { documents.read(uri, MAX_LAYOUT_FILE_BYTES) to documents.name(uri) }
    return when (read) {
        ReadResult.Unreadable -> ImportState.Failed(ImportFailure.Unreadable)

        ReadResult.TooLarge -> ImportState.Failed(ImportFailure.FileTooLarge)

        is ReadResult.Text -> when (val result = withContext(background) { KmahjonggImport.read(read.text) }) {
            is KmahjonggImportResult.Rejected -> ImportState.Failed(ImportFailure.Layout(result.problem))

            is KmahjonggImportResult.Success -> {
                // The layout is called like its file.
                layouts.add(result.layout, cleanName(file?.removeSuffix(LAYOUT_SUFFIX)))
                ImportState.LayoutAdded(result.layout.size)
            }
        }
    }
}
