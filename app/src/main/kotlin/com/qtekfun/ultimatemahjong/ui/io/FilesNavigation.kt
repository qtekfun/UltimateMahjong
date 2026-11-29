// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.io

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalResources
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.qtekfun.ultimatemahjong.R
import com.qtekfun.ultimatemahjong.di.AppContainer
import com.qtekfun.ultimatemahjong.ui.Routes
import com.qtekfun.ultimatemahjong.ui.game.GameViewModel

/**
 * Any type: file managers and mail apps name the type of a level file in different ways. What it holds is checked
 * after it is read.
 */
private val ANY_TYPE = arrayOf("*/*")

/** The screen of imports and exports, wired to the app. */
internal fun NavGraphBuilder.files(
    nav: NavHostController,
    game: GameViewModel,
    container: AppContainer,
    export: ExportViewModel
) = composable(Routes.FILES) { FilesDestination(nav, game, container, export) }

@Composable
private fun FilesDestination(
    nav: NavHostController,
    game: GameViewModel,
    container: AppContainer,
    export: ExportViewModel
) {
    val import = importViewModel(container)
    val state by import.state.collectAsStateWithLifecycle()
    val imported by container.imported.items.collectAsStateWithLifecycle(null)
    val layouts by container.customLayouts.all.collectAsStateWithLifecycle(emptyList())
    val levelPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument(), import::levels)
    val layoutPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument(), import::layout)
    val restore = restoreViewModel(container)
    val restoring by restore.state.collectAsStateWithLifecycle()
    val backupPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument(), restore::open)
    val resources = LocalResources.current
    val choose = { picker: ActivityResultLauncher<Array<String>> ->
        try {
            picker.launch(ANY_TYPE)
        } catch (_: ActivityNotFoundException) {
            // A device without a file picker has nothing to import from.
            import.unavailable()
        }
    }
    FilesScreen(
        imported,
        FilesActions(
            back = { nav.popBackStack(Routes.HOME, inclusive = false) },
            importLevels = { choose(levelPicker) },
            importLayout = { choose(layoutPicker) },
            exportPack = { from, to ->
                export.pack(from, to, resources.getString(R.string.files_pack_name, from, to))
            },
            play = { id -> import.open(id) { board, origin -> game.play(board, origin) } },
            export = { id -> export.file { container.imported.file(id)?.let { stored(it) } } },
            delete = import::delete,
            backup = { export.file { container.backup.export() } },
            restore = {
                try {
                    backupPicker.launch(ANY_TYPE)
                } catch (_: ActivityNotFoundException) {
                    restore.unavailable()
                }
            }
        ),
        layouts = layouts
    )
    ImportDialogs(state, import::duplicates, import::dismiss)
    RestoreDialogs(restoring, restore::confirm, restore::dismiss)
}
