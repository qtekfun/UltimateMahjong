// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.io

import androidx.compose.runtime.Composable
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.qtekfun.ultimatemahjong.data.Library
import com.qtekfun.ultimatemahjong.di.AppContainer

@Composable
internal fun importViewModel(container: AppContainer): ImportViewModel = viewModel(
    factory = viewModelFactory {
        initializer { ImportViewModel(container.documents, Library(container.imported, container.customLayouts)) }
    }
)

@Composable
internal fun restoreViewModel(container: AppContainer): RestoreViewModel = viewModel(
    factory = viewModelFactory { initializer { RestoreViewModel(container.documents, container.backup) } }
)

/** The export of the whole app: one for every screen. Call it outside the navigation graph. */
@Composable
internal fun exportViewModel(container: AppContainer): ExportViewModel = viewModel(
    factory = viewModelFactory {
        initializer {
            ExportViewModel(container.exports, container.exportCache, container.documents, createSavedStateHandle())
        }
    }
)
