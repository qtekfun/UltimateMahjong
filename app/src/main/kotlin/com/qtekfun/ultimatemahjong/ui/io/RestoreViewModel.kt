// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.io

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qtekfun.ultimatemahjong.data.BackupStore
import com.qtekfun.ultimatemahjong.data.Documents
import com.qtekfun.ultimatemahjong.data.ReadResult
import com.qtekfun.ultimatemahjong.engine.format.BackupDocument
import com.qtekfun.ultimatemahjong.engine.format.validation.Backup
import com.qtekfun.ultimatemahjong.engine.format.validation.BackupImport
import com.qtekfun.ultimatemahjong.engine.format.validation.BackupImportResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface RestoreState {
    data object Idle : RestoreState

    data object Reading : RestoreState

    data class Failed(val failure: ImportFailure) : RestoreState

    /** The file is good; replacing the data needs the player to say so. */
    data class Confirm(val backup: Backup) : RestoreState

    /** The data is being replaced; this cannot be stopped half way. */
    data object Restoring : RestoreState

    data object Done : RestoreState
}

/** Restoring a backup (R-EXP-6): read and check it all, ask, then replace. */
class RestoreViewModel(
    private val documents: Documents,
    private val store: BackupStore,
    private val background: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {
    private val mutableState = MutableStateFlow<RestoreState>(RestoreState.Idle)
    val state: StateFlow<RestoreState> = mutableState.asStateFlow()

    private var reading: Job? = null

    /** The document chosen in the file picker, or null if the picker was left. */
    fun open(uri: Uri?) {
        if (uri == null || state.value == RestoreState.Restoring) return
        reading?.cancel()
        mutableState.value = RestoreState.Reading
        reading = viewModelScope.launch { mutableState.value = withContext(background) { check(uri) } }
    }

    private fun check(uri: Uri): RestoreState = when (val read = documents.read(uri, BackupDocument.MAX_BYTES)) {
        ReadResult.Unreadable -> RestoreState.Failed(ImportFailure.Unreadable)

        ReadResult.TooLarge -> RestoreState.Failed(ImportFailure.FileTooLarge)

        is ReadResult.Text -> when (val result = BackupImport.read(read.text)) {
            is BackupImportResult.Rejected -> RestoreState.Failed(ImportFailure.Invalid(result.problem))
            is BackupImportResult.Success -> RestoreState.Confirm(result.backup)
        }
    }

    /** There is no file picker to choose from. */
    fun unavailable() {
        mutableState.value = RestoreState.Failed(ImportFailure.Unreadable)
    }

    fun confirm() {
        val backup = (state.value as? RestoreState.Confirm)?.backup ?: return
        mutableState.value = RestoreState.Restoring
        viewModelScope.launch {
            withContext(background) { store.restore(backup) }
            mutableState.value = RestoreState.Done
        }
    }

    /** Stops reading, or closes the dialog. A restore under way goes on. */
    fun dismiss() {
        if (state.value == RestoreState.Restoring) return
        reading?.cancel()
        mutableState.value = RestoreState.Idle
    }
}
