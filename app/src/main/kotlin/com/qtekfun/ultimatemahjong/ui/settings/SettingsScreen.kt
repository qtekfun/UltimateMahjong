// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.qtekfun.ultimatemahjong.R
import com.qtekfun.ultimatemahjong.data.AppSettings
import com.qtekfun.ultimatemahjong.data.ThemeMode
import com.qtekfun.ultimatemahjong.data.UNDO_LIMITS
import com.qtekfun.ultimatemahjong.data.UndoMode
import com.qtekfun.ultimatemahjong.ui.board.TileTheme
import com.qtekfun.ultimatemahjong.ui.theme.ChoiceGroup
import com.qtekfun.ultimatemahjong.ui.theme.LinkRow
import com.qtekfun.ultimatemahjong.ui.theme.ScreenHeader
import com.qtekfun.ultimatemahjong.ui.theme.SectionCard
import com.qtekfun.ultimatemahjong.ui.theme.SectionLabel
import com.qtekfun.ultimatemahjong.ui.theme.SwitchRow
import com.qtekfun.ultimatemahjong.ui.theme.contentWidth

/** From this width on, the cards go in two columns. */
private val TWO_COLUMNS = 720.dp

/** Changes the stored settings. */
internal typealias SettingsChange = ((AppSettings) -> AppSettings) -> Unit

/** The language and how to change it; it is not one of the stored settings. */
internal data class LanguageChoice(val current: AppLanguage, val onSelect: (AppLanguage) -> Unit)

/** Every setting of the app (design §9.1) and its language. Each change applies at once. */
// A screen takes what it shows and each way out of it; a holder would only move the list.
@Suppress("LongParameterList")
@Composable
internal fun SettingsScreen(
    settings: AppSettings,
    onChange: SettingsChange,
    language: LanguageChoice,
    onBack: () -> Unit,
    onAbout: () -> Unit,
    resets: Resets = Resets()
) {
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.safeDrawingPadding()) {
            ScreenHeader(stringResource(R.string.settings_title), onBack, wide = true)
            Cards(
                first = {
                    GameCard(settings, onChange)
                    TilesCard(settings, onChange)
                },
                second = {
                    AppearanceCard(settings, onChange, language)
                    SoundCard(settings, onChange)
                    ResetSection(resets)
                    SectionCard(stringResource(R.string.about_title)) {
                        LinkRow(
                            stringResource(R.string.settings_about),
                            onAbout,
                            description = stringResource(R.string.settings_about_description)
                        )
                    }
                }
            )
        }
    }
}

/** One scrolling list, in two columns where there is room. */
@Composable
private fun Cards(first: @Composable ColumnScope.() -> Unit, second: @Composable ColumnScope.() -> Unit) {
    val spacing = Arrangement.spacedBy(16.dp)
    val scroll = rememberScrollState()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= TWO_COLUMNS
        val scrolling = Modifier.fillMaxWidth().verticalScroll(scroll).padding(horizontal = 16.dp, vertical = 8.dp)
        if (wide) {
            Row(scrolling, horizontalArrangement = spacing) {
                Column(Modifier.weight(1f), spacing, Alignment.CenterHorizontally, first)
                Column(Modifier.weight(1f), spacing, Alignment.CenterHorizontally, second)
            }
        } else {
            Column(scrolling, spacing, Alignment.CenterHorizontally) {
                first()
                second()
            }
        }
    }
}

@Composable
private fun GameCard(settings: AppSettings, onChange: SettingsChange) {
    SectionCard(stringResource(R.string.settings_game)) {
        SectionLabel(stringResource(R.string.settings_undo))
        ChoiceGroup(
            UndoMode.entries,
            settings.undoMode,
            { mode -> onChange { it.copy(undoMode = mode) } },
            label = {
                stringResource(
                    when (it) {
                        UndoMode.Off -> R.string.settings_undo_off
                        UndoMode.Limited -> R.string.settings_undo_limited
                        UndoMode.Unlimited -> R.string.settings_undo_unlimited
                    }
                )
            }
        )
        if (settings.undoMode == UndoMode.Limited) {
            SectionLabel(stringResource(R.string.settings_undo_limit))
            ChoiceGroup(
                UNDO_LIMITS,
                settings.undoLimit,
                { limit -> onChange { it.copy(undoLimit = limit) } },
                label = { "$it" }
            )
        }
        SwitchRow(
            stringResource(R.string.settings_large_boards),
            settings.largeBoards,
            { on -> onChange { it.copy(largeBoards = on) } },
            description = stringResource(R.string.settings_large_boards_description)
        )
    }
}

@Composable
private fun TilesCard(settings: AppSettings, onChange: SettingsChange) {
    val style = settings.boardStyle
    SectionCard(stringResource(R.string.settings_tiles)) {
        TilePreview(style, Modifier.contentWidth())
        ChoiceGroup(
            TileTheme.entries,
            settings.tileTheme,
            { theme -> onChange { it.copy(tileTheme = theme) } },
            label = {
                stringResource(
                    when (it) {
                        TileTheme.Classic -> R.string.settings_tile_classic
                        TileTheme.Dark -> R.string.settings_tile_dark
                        TileTheme.HighContrast -> R.string.settings_tile_high_contrast
                    }
                )
            }
        )
        val forced = style.colors.forcedLabels
        SwitchRow(
            stringResource(R.string.settings_index_labels),
            // The stored choice is kept for the other themes.
            style.labelled,
            { on -> onChange { it.copy(indexLabels = on) } },
            description = stringResource(
                if (forced) R.string.settings_index_labels_forced else R.string.settings_index_labels_description
            ),
            enabled = !forced
        )
        SwitchRow(
            stringResource(R.string.settings_dim_blocked),
            settings.dimBlocked,
            { on -> onChange { it.copy(dimBlocked = on) } },
            description = stringResource(R.string.settings_dim_blocked_description)
        )
    }
}

@Composable
private fun AppearanceCard(settings: AppSettings, onChange: SettingsChange, language: LanguageChoice) {
    SectionCard(stringResource(R.string.settings_appearance)) {
        SectionLabel(stringResource(R.string.settings_theme_mode))
        ChoiceGroup(
            ThemeMode.entries,
            settings.themeMode,
            { mode -> onChange { it.copy(themeMode = mode) } },
            label = {
                stringResource(
                    when (it) {
                        ThemeMode.System -> R.string.settings_system
                        ThemeMode.Light -> R.string.settings_theme_light
                        ThemeMode.Dark -> R.string.settings_theme_dark
                    }
                )
            }
        )
        SwitchRow(
            stringResource(R.string.settings_dynamic_color),
            settings.dynamicColor,
            { on -> onChange { it.copy(dynamicColor = on) } },
            description = stringResource(R.string.settings_dynamic_color_description)
        )
        SectionLabel(stringResource(R.string.settings_language))
        ChoiceGroup(
            AppLanguage.entries,
            language.current,
            language.onSelect,
            label = {
                stringResource(
                    when (it) {
                        AppLanguage.System -> R.string.settings_system
                        AppLanguage.English -> R.string.language_english
                        AppLanguage.Spanish -> R.string.language_spanish
                    }
                )
            }
        )
    }
}

@Composable
private fun SoundCard(settings: AppSettings, onChange: SettingsChange) {
    SectionCard(stringResource(R.string.settings_sound)) {
        SwitchRow(
            stringResource(R.string.settings_tile_sound),
            settings.tileSound,
            { on -> onChange { it.copy(tileSound = on) } },
            description = stringResource(R.string.settings_tile_sound_description)
        )
        SwitchRow(
            stringResource(R.string.settings_haptics),
            settings.haptics,
            { on -> onChange { it.copy(haptics = on) } },
            description = stringResource(R.string.settings_haptics_description)
        )
    }
}
