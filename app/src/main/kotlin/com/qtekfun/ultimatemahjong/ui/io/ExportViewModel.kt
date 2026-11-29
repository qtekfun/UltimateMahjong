// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.io

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qtekfun.ultimatemahjong.data.Documents
import com.qtekfun.ultimatemahjong.data.ExportCache
import com.qtekfun.ultimatemahjong.data.ExportFile
import com.qtekfun.ultimatemahjong.data.GameRecord
import com.qtekfun.ultimatemahjong.data.LevelExports
import com.qtekfun.ultimatemahjong.engine.format.LevelOrigin
import com.qtekfun.ultimatemahjong.engine.model.Board
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The name of the file waiting for the file picker, kept across process death. */
private const val PENDING = "export"

sealed interface ExportState {
    data object Idle : ExportState

    /** Preparing the file. [total] is 0 while there is nothing to count. */
    data class Working(val done: Int = 0, val total: Int = 0) : ExportState

    /** The file is written; the player chooses where it goes. */
    data class Ready(val file: File) : ExportState

    /** The level could not be made, or the file could not be written. */
    data object Failed : ExportState
}

/**
 * Exporting (R-EXP-1, R-EXP-2): the file is prepared first, then saved with the system file picker or handed to the
 * share sheet. Any screen can start it; [ExportDialogs] shows what comes next.
 */
class ExportViewModel(
    private val exports: LevelExports,
    private val cache: ExportCache,
    private val documents: Documents,
    private val saved: SavedStateHandle,
    private val background: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {
    private val mutableState = MutableStateFlow<ExportState>(ExportState.Idle)
    val state: StateFlow<ExportState> = mutableState.asStateFlow()

    private var job: Job? = null

    fun level(board: Board, origin: LevelOrigin?) = prepare { exports.level(board, origin) }

    /** A game of the history (R-STAT-3). */
    fun record(record: GameRecord) = prepare { exports.record(record) }

    /** Another file of the app, such as an imported level or a backup. */
    fun file(build: suspend LevelExports.() -> ExportFile?) = prepare { exports.build() }

    /** The path levels [from] to [to] as one pack called [name] (R-EXP-2). */
    fun pack(from: Int, to: Int, name: String) = prepare { report -> exports.pack(from, to, name, report) }

    /** Builds the file off the main thread. [build] may report how far it has got. */
    private fun prepare(build: suspend (report: (done: Int, total: Int) -> Unit) -> ExportFile?) {
        job?.cancel()
        mutableState.value = ExportState.Working()
        job = viewModelScope.launch {
            val file = withContext(background) {
                val export = build { done, total ->
                    // A dismissed export must not come back.
                    ensureActive()
                    mutableState.value = ExportState.Working(done, total)
                }
                export?.let(::keep)
            }
            mutableState.value = file?.let { ExportState.Ready(it) } ?: ExportState.Failed
        }
    }

    private fun keep(export: ExportFile): File? = try {
        cache.put(export)
    } catch (_: IOException) {
        null
    }

    /** Stops preparing, or closes the dialog. */
    fun dismiss() {
        job?.cancel()
        mutableState.value = ExportState.Idle
    }

    /** The file picker is about to open for [file]; its answer goes to [save]. */
    fun chooseDocument(file: File) {
        saved[PENDING] = file.name
        mutableState.value = ExportState.Idle
    }

    /** The document the player made, or null if the picker was left. */
    fun save(uri: Uri?) {
        val name = saved.remove<String>(PENDING) ?: return
        if (uri == null) return
        job = viewModelScope.launch {
            val written = withContext(background) {
                val file = cache.find(name)
                file != null && documents.write(uri, file.readText())
            }
            if (!written) mutableState.value = ExportState.Failed
        }
    }

    /** Neither the share sheet nor the file picker could be opened. */
    fun failed() {
        mutableState.value = ExportState.Failed
    }
}
