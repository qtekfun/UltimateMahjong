// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.io

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.qtekfun.ultimatemahjong.R
import com.qtekfun.ultimatemahjong.data.ClassicLayout
import com.qtekfun.ultimatemahjong.data.ImportedItem
import com.qtekfun.ultimatemahjong.engine.format.isPackRange
import com.qtekfun.ultimatemahjong.ui.free.LayoutPreview
import com.qtekfun.ultimatemahjong.ui.free.displayName
import com.qtekfun.ultimatemahjong.ui.theme.LargeButton
import com.qtekfun.ultimatemahjong.ui.theme.ScreenHeader
import com.qtekfun.ultimatemahjong.ui.theme.SectionCard
import com.qtekfun.ultimatemahjong.ui.theme.contentWidth

/** The test tag of the scrolling list of the screen. */
const val FILES_LIST_TAG = "files"

private const val LEVEL_DIGITS = 9

/** What the screen of imports and exports can do. */
data class FilesActions(
    val back: () -> Unit,
    val importLevels: () -> Unit,
    val importLayout: () -> Unit,
    val exportPack: (from: Int, to: Int) -> Unit,
    val play: (id: String) -> Unit,
    val export: (id: String) -> Unit,
    val delete: (id: String) -> Unit,
    val backup: () -> Unit,
    val restore: () -> Unit
)

/**
 * Importing, exporting packs, the Imported list and the custom layouts (R-EXP-2, R-EXP-4, R-EXP-5). [imported] is null
 * while it is being read.
 */
@Composable
fun FilesScreen(
    imported: List<ImportedItem>?,
    actions: FilesActions,
    modifier: Modifier = Modifier,
    layouts: List<ClassicLayout> = emptyList()
) {
    Surface(modifier.fillMaxSize()) {
        Column(Modifier.safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            ScreenHeader(stringResource(R.string.files_title), actions.back)
            LazyColumn(
                Modifier.fillMaxSize().testTag(FILES_LIST_TAG),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                item(key = "import") { Import(actions) }
                item(key = "pack") { Pack(actions.exportPack) }
                if (imported != null) importedLevels(imported, actions)
                customLayouts(layouts, actions.delete)
                item(key = "backup") { BackupCard(actions) }
            }
        }
    }
}

@Composable
private fun Import(actions: FilesActions) {
    SectionCard(stringResource(R.string.files_import_title)) {
        Text(stringResource(R.string.files_import_help))
        LargeButton(stringResource(R.string.files_import_levels), actions.importLevels, prominent = false)
        Text(stringResource(R.string.files_import_layout_help))
        LargeButton(stringResource(R.string.files_import_layout), actions.importLayout, prominent = false)
    }
}

@Composable
private fun BackupCard(actions: FilesActions) {
    SectionCard(stringResource(R.string.files_backup_title)) {
        Text(stringResource(R.string.files_backup_help))
        LargeButton(stringResource(R.string.files_backup_export), actions.backup, prominent = false)
        LargeButton(stringResource(R.string.files_backup_restore), actions.restore, prominent = false)
    }
}

@Composable
private fun Pack(export: (from: Int, to: Int) -> Unit) {
    var fromText by rememberSaveable { mutableStateOf("1") }
    var toText by rememberSaveable { mutableStateOf("10") }
    val from = fromText.toIntOrNull()
    val to = toText.toIntOrNull()
    val valid = from != null && to != null && isPackRange(from, to)
    SectionCard(stringResource(R.string.files_pack_title)) {
        Text(stringResource(if (valid) R.string.files_pack_help else R.string.files_pack_error))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LevelField(stringResource(R.string.files_pack_from), fromText, !valid, Modifier.weight(1f)) {
                fromText = it
            }
            LevelField(stringResource(R.string.files_pack_to), toText, !valid, Modifier.weight(1f)) { toText = it }
        }
        LargeButton(
            stringResource(R.string.files_pack_export),
            { if (from != null && to != null) export(from, to) },
            prominent = false,
            enabled = valid
        )
    }
}

@Composable
private fun LevelField(
    label: String,
    value: String,
    isError: Boolean,
    modifier: Modifier = Modifier,
    change: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = { text -> change(text.filter { it in '0'..'9' }.take(LEVEL_DIGITS)) },
        modifier = modifier.semantics { contentDescription = label },
        label = { Text(label) },
        singleLine = true,
        isError = isError,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
    )
}

private fun LazyListScope.importedLevels(imported: List<ImportedItem>, actions: FilesActions) {
    item(key = "imported") {
        Text(
            stringResource(R.string.files_imported_title),
            Modifier.contentWidth().semantics { heading() },
            style = MaterialTheme.typography.titleLarge
        )
    }
    if (imported.isEmpty()) {
        item(key = "empty") { Text(stringResource(R.string.files_imported_empty), Modifier.contentWidth()) }
    }
    // The ids of levels never clash with the keys above.
    items(imported, key = { it.id }) { Level(it, actions) }
}

@Composable
private fun Level(level: ImportedItem, actions: FilesActions) {
    val name = level.name.ifEmpty { stringResource(R.string.files_imported_unnamed) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    Card(
        Modifier.contentWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp)) {
            Text(name, style = MaterialTheme.typography.titleMedium)
            val details = listOfNotNull(
                pluralStringResource(R.plurals.tile_count, level.tileCount, level.tileCount),
                level.difficulty?.let { stringResource(R.string.files_difficulty, it) }
            )
            Text(details.joinToString(" · "), color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (!level.verified) {
                Text(stringResource(R.string.files_unverified), style = MaterialTheme.typography.bodySmall)
            }
            Row {
                TextButton(onClick = { actions.play(level.id) }) { Text(stringResource(R.string.files_play)) }
                TextButton(onClick = { actions.export(level.id) }) { Text(stringResource(R.string.files_export)) }
                TextButton(onClick = { confirmDelete = true }) { Text(stringResource(R.string.files_delete)) }
            }
        }
    }
    if (confirmDelete) {
        ConfirmDelete(name, { actions.delete(level.id) }) { confirmDelete = false }
    }
}

/** Nothing is shown while there are none. */
private fun LazyListScope.customLayouts(layouts: List<ClassicLayout>, delete: (id: String) -> Unit) {
    if (layouts.isEmpty()) return
    item(key = "layouts") {
        Text(
            stringResource(R.string.files_layouts_title),
            Modifier.contentWidth().semantics { heading() },
            style = MaterialTheme.typography.titleLarge
        )
    }
    items(layouts, key = { it.id }) { CustomLayout(it, delete) }
}

@Composable
private fun CustomLayout(layout: ClassicLayout, delete: (id: String) -> Unit) {
    val name = layout.displayName()
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    Card(
        Modifier.contentWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LayoutPreview(layout.layout, Modifier.size(width = 96.dp, height = 72.dp))
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleMedium)
                Text(
                    pluralStringResource(R.plurals.tile_count, layout.layout.size, layout.layout.size),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = { confirmDelete = true }) { Text(stringResource(R.string.files_delete)) }
        }
    }
    if (confirmDelete) {
        ConfirmDelete(name, { delete(layout.id) }) { confirmDelete = false }
    }
}

@Composable
private fun ConfirmDelete(name: String, delete: () -> Unit, close: () -> Unit) {
    AlertDialog(
        onDismissRequest = close,
        text = { Text(stringResource(R.string.files_delete_question, name)) },
        confirmButton = {
            TextButton(onClick = {
                close()
                delete()
            }) { Text(stringResource(R.string.files_delete)) }
        },
        dismissButton = { TextButton(onClick = close) { Text(stringResource(R.string.game_cancel)) } }
    )
}
