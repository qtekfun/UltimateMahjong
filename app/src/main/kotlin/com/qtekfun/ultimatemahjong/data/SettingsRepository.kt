// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.qtekfun.ultimatemahjong.ui.board.TileTheme
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private object Keys {
    val undoMode = stringPreferencesKey("undoMode")
    val undoLimit = intPreferencesKey("undoLimit")
    val tileTheme = stringPreferencesKey("tileTheme")
    val indexLabels = booleanPreferencesKey("indexLabels")
    val dimBlocked = booleanPreferencesKey("dimBlocked")
    val largeBoards = booleanPreferencesKey("largeBoards")
    val tileSound = booleanPreferencesKey("tileSound")
    val haptics = booleanPreferencesKey("haptics")
    val themeMode = stringPreferencesKey("themeMode")
    val dynamicColor = booleanPreferencesKey("dynamicColor")
}

/* The stored values of the enums. They are kept apart from the Kotlin names, which may change. */
private val UNDO_MODES = mapOf(UndoMode.Off to "OFF", UndoMode.Limited to "LIMITED", UndoMode.Unlimited to "UNLIMITED")
private val TILE_THEMES = mapOf(
    TileTheme.Classic to "CLASSIC",
    TileTheme.Dark to "DARK",
    TileTheme.HighContrast to "HIGH_CONTRAST"
)
private val THEME_MODES = mapOf(ThemeMode.System to "SYSTEM", ThemeMode.Light to "LIGHT", ThemeMode.Dark to "DARK")

private fun <T> Map<T, String>.valueOf(stored: String?, otherwise: T): T =
    entries.firstOrNull { it.value == stored }?.key ?: otherwise

/** Missing and unknown values give the default. */
internal fun Preferences.toSettings(): AppSettings {
    val defaults = AppSettings()
    return AppSettings(
        undoMode = UNDO_MODES.valueOf(this[Keys.undoMode], defaults.undoMode),
        undoLimit = this[Keys.undoLimit]?.takeIf { it in UNDO_LIMITS } ?: defaults.undoLimit,
        tileTheme = TILE_THEMES.valueOf(this[Keys.tileTheme], defaults.tileTheme),
        indexLabels = this[Keys.indexLabels] ?: defaults.indexLabels,
        dimBlocked = this[Keys.dimBlocked] ?: defaults.dimBlocked,
        largeBoards = this[Keys.largeBoards] ?: defaults.largeBoards,
        tileSound = this[Keys.tileSound] ?: defaults.tileSound,
        haptics = this[Keys.haptics] ?: defaults.haptics,
        themeMode = THEME_MODES.valueOf(this[Keys.themeMode], defaults.themeMode),
        dynamicColor = this[Keys.dynamicColor] ?: defaults.dynamicColor
    )
}

private fun MutablePreferences.write(settings: AppSettings) {
    this[Keys.undoMode] = UNDO_MODES.getValue(settings.undoMode)
    this[Keys.undoLimit] = settings.undoLimit
    this[Keys.tileTheme] = TILE_THEMES.getValue(settings.tileTheme)
    this[Keys.indexLabels] = settings.indexLabels
    this[Keys.dimBlocked] = settings.dimBlocked
    this[Keys.largeBoards] = settings.largeBoards
    this[Keys.tileSound] = settings.tileSound
    this[Keys.haptics] = settings.haptics
    this[Keys.themeMode] = THEME_MODES.getValue(settings.themeMode)
    this[Keys.dynamicColor] = settings.dynamicColor
}

/** The settings by their DataStore keys, as text, which is how a backup writes them. */
internal fun AppSettings.asText(): Map<String, String> = mutablePreferencesOf()
    .apply { write(this@asText) }
    .asMap()
    .entries.associate { (key, value) -> key.name to value.toString() }

/** The settings of [values], written by [asText]. Missing, unknown and damaged values give the default. */
internal fun settingsOfText(values: Map<String, String>): AppSettings {
    val preferences = mutablePreferencesOf()
    for (key in listOf(Keys.undoMode, Keys.tileTheme, Keys.themeMode)) {
        values[key.name]?.let { preferences[key] = it }
    }
    values[Keys.undoLimit.name]?.toIntOrNull()?.let { preferences[Keys.undoLimit] = it }
    val switches = listOf(
        Keys.indexLabels,
        Keys.dimBlocked,
        Keys.largeBoards,
        Keys.tileSound,
        Keys.haptics,
        Keys.dynamicColor
    )
    for (key in switches) {
        values[key.name]?.toBooleanStrictOrNull()?.let { preferences[key] = it }
    }
    return preferences.toSettings()
}

/** The settings of the app, kept in DataStore Preferences. */
class SettingsRepository(private val store: DataStore<Preferences>, private val scope: CoroutineScope) {
    /** Null only until the file has been read. A file that cannot be read gives the defaults. */
    val settings: StateFlow<AppSettings?> = store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it.toSettings() }
        .stateIn(scope, SharingStarted.Eagerly, null)

    /** The settings as they are stored now. */
    suspend fun stored(): AppSettings = store.data.first().toSettings()

    /** Applies [change] to the stored settings. */
    fun update(change: (AppSettings) -> AppSettings): Job = scope.launch {
        store.edit { it.write(change(it.toSettings())) }
    }
}
