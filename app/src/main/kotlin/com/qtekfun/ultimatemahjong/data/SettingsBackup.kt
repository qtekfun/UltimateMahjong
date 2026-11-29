// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The name of the language in a backup; the other names are the DataStore keys of design §9.1. */
private const val LANGUAGE = "language"

/** The settings as a backup carries them: names and values as text. */
interface SettingsBackup {
    suspend fun read(): Map<String, String>

    /** Replaces the settings with [values]; nothing changes if there are none. */
    suspend fun restore(values: Map<String, String>)
}

/**
 * The settings of DataStore and the language, which AppCompat keeps. [language] is its tag, empty to follow the system;
 * it is read and set on [main].
 */
class AppSettingsBackup(
    private val repository: SettingsRepository,
    private val language: () -> String,
    private val setLanguage: (tag: String) -> Unit,
    private val main: CoroutineDispatcher = Dispatchers.Main
) : SettingsBackup {
    override suspend fun read(): Map<String, String> {
        val tag = withContext(main) { language() }
        return repository.stored().asText() + (LANGUAGE to tag)
    }

    override suspend fun restore(values: Map<String, String>) {
        if (values.isEmpty()) return
        val settings = settingsOfText(values)
        repository.update { settings }.join()
        val tag = values[LANGUAGE] ?: return
        // Changing the language recreates the screen, so it is left alone if it is the same.
        withContext(main) { if (tag != language()) setLanguage(tag) }
    }
}
