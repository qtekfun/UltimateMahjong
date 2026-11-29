// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.qtekfun.ultimatemahjong.ui.theme.ScreenHeader
import com.qtekfun.ultimatemahjong.ui.theme.contentWidth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal const val LICENCE_TAG = "licence-text"

/** The full text of a bundled [licence]. */
@Composable
internal fun LicenceScreen(licence: Licence, onBack: () -> Unit) {
    val assets = LocalContext.current.assets
    val text by produceState(emptyList<String>(), licence) {
        value = withContext(Dispatchers.IO) {
            paragraphs(assets.open("licenses/${licence.asset}").bufferedReader().use { it.readText() })
        }
    }
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            ScreenHeader(licence.title, onBack, wide = true)
            LazyColumn(
                Modifier.fillMaxSize().testTag(LICENCE_TAG),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                items(text) { Text(it, Modifier.contentWidth(), style = MaterialTheme.typography.bodySmall) }
            }
        }
    }
}
