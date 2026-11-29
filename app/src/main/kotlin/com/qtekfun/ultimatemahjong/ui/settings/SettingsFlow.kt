// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import com.qtekfun.ultimatemahjong.data.AppSettings
import com.qtekfun.ultimatemahjong.data.SettingsRepository

/** The settings and what hangs from them, as one destination: [onClose] goes back to where it was opened. */
@Composable
fun SettingsFlow(settings: AppSettings, repository: SettingsRepository, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    SettingsScreen(
        settings = settings,
        onChange = { repository.update(it) },
        language = LanguageChoice(PerAppLanguage.get(), PerAppLanguage::set),
        onBack = onClose
    )
}
