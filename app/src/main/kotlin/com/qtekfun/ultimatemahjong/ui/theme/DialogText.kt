// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.theme

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** The message of a dialog. A dialog does not scroll by itself, and with a large font a message may not fit. */
@Composable
fun DialogText(text: String) {
    Text(text, Modifier.verticalScroll(rememberScrollState()))
}
