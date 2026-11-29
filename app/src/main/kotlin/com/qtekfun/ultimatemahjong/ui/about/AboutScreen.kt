// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.qtekfun.ultimatemahjong.BuildConfig
import com.qtekfun.ultimatemahjong.R
import com.qtekfun.ultimatemahjong.ui.theme.LinkRow
import com.qtekfun.ultimatemahjong.ui.theme.ScreenHeader
import com.qtekfun.ultimatemahjong.ui.theme.SectionCard

internal const val SOURCE_URL = "https://github.com/qtekfun/UltimateMahjong"

/** Version, licence, credits and third-party software (R-UI-6). [onLicence] shows the full text of one. */
@Composable
internal fun AboutScreen(onBack: () -> Unit, onLicence: (Licence) -> Unit) {
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.safeDrawingPadding()) {
            ScreenHeader(stringResource(R.string.about_title), onBack, wide = true)
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AppCard()
                SourceCard(onLicence)
                CreditsCard(onLicence)
                LibrariesCard(onLicence)
            }
        }
    }
}

@Composable
private fun AppCard() {
    SectionCard(stringResource(R.string.app_name), oneWord = true) {
        Note(stringResource(R.string.about_version, BuildConfig.VERSION_NAME))
        Note(stringResource(R.string.about_summary))
    }
}

@Composable
private fun SourceCard(onLicence: (Licence) -> Unit) {
    val browser = LocalUriHandler.current
    SectionCard(stringResource(R.string.about_licence_title)) {
        Note(stringResource(R.string.about_licence_summary))
        LinkRow(
            stringResource(R.string.about_read_licence),
            { onLicence(Licence.Gpl3) },
            description = Licence.Gpl3.title
        )
        // A phone may have no browser; the address below can then be copied.
        LinkRow(stringResource(R.string.about_source), { runCatching { browser.openUri(SOURCE_URL) } })
        SelectionContainer { Note(SOURCE_URL) }
    }
}

@Composable
private fun CreditsCard(onLicence: (Licence) -> Unit) {
    SectionCard(stringResource(R.string.about_credits)) {
        Credit("KMahjongg", stringResource(R.string.about_kmahjongg))
        Credit("GNOME Mahjongg", stringResource(R.string.about_gnome_mahjongg))
        LinkRow(
            stringResource(R.string.about_font_name),
            { onLicence(Licence.Ofl) },
            description = stringResource(R.string.about_font)
        )
    }
}

@Composable
private fun LibrariesCard(onLicence: (Licence) -> Unit) {
    SectionCard(stringResource(R.string.about_third_party)) {
        val jetpack = Library(stringResource(R.string.about_library_jetpack), "Google", Licence.Apache2)
        (listOf(jetpack) + LIBRARIES).forEach { library ->
            LinkRow(
                library.name,
                { onLicence(library.licence) },
                description = stringResource(R.string.about_library_by, library.by, library.licence.title)
            )
        }
    }
}

@Composable
private fun Credit(name: String, text: String) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp)) {
        Text(name, style = MaterialTheme.typography.bodyLarge)
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun Note(text: String) {
    Text(text, Modifier.fillMaxWidth().padding(horizontal = 4.dp), style = MaterialTheme.typography.bodyMedium)
}
