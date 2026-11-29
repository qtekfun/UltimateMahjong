// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import com.qtekfun.ultimatemahjong.data.AppSettings
import com.qtekfun.ultimatemahjong.data.SettingsRepository
import com.qtekfun.ultimatemahjong.ui.about.AboutScreen
import com.qtekfun.ultimatemahjong.ui.about.Licence
import com.qtekfun.ultimatemahjong.ui.about.LicenceScreen

private enum class Page { Settings, About, Licence }

/** The settings and what hangs from them, as one destination: [onClose] goes back to where it was opened. */
@Composable
fun SettingsFlow(settings: AppSettings, repository: SettingsRepository, resets: Resets, onClose: () -> Unit) {
    var page by rememberSaveable { mutableStateOf(Page.Settings) }
    var licence by rememberSaveable { mutableStateOf(Licence.Gpl3) }
    // Keeps where each page was scrolled to while another one is shown.
    val pages = rememberSaveableStateHolder()
    val back = {
        when (page) {
            Page.Settings -> onClose()
            Page.About -> page = Page.Settings
            Page.Licence -> page = Page.About
        }
    }
    BackHandler(onBack = back)
    pages.SaveableStateProvider(page) {
        when (page) {
            Page.Settings -> SettingsScreen(
                settings = settings,
                onChange = { repository.update(it) },
                language = LanguageChoice(PerAppLanguage.get(), PerAppLanguage::set),
                onBack = back,
                onAbout = { page = Page.About },
                resets = resets
            )

            Page.About -> AboutScreen(back) {
                licence = it
                page = Page.Licence
            }

            Page.Licence -> LicenceScreen(licence, back)
        }
    }
}
