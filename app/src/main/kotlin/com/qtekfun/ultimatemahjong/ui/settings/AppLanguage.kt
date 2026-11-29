// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.settings

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

/** The language of the app (R-UI-4). [tag] is empty to follow the system. */
enum class AppLanguage(val tag: String) {
    System(""),
    English("en"),
    Spanish("es");

    companion object {
        /** The language of a list of tags such as "es-ES,en". Anything else follows the system. */
        fun of(tags: String): AppLanguage {
            val first = tags.substringBefore(',').substringBefore('-')
            return entries.firstOrNull { it != System && it.tag == first } ?: System
        }
    }
}

/**
 * The per-app language of AppCompat: Android 13 keeps it itself, and lists it in the system settings too; on Android 12
 * AppCompat keeps it. Changing it recreates the activity.
 */
internal object PerAppLanguage {
    fun get(): AppLanguage = AppLanguage.of(AppCompatDelegate.getApplicationLocales().toLanguageTags())

    fun set(language: AppLanguage) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language.tag))
    }
}
