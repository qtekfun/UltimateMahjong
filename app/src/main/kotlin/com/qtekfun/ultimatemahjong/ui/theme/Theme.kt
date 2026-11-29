// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.qtekfun.ultimatemahjong.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

/**
 * The theme of the whole app (R-UI-1): Material 3 Expressive, light or dark with the system, in the app's own jade
 * colours. With [dynamicColor] the colours of the wallpaper apply instead, which minSdk 31 always offers. The
 * parameters are there for the settings of Phase 9.
 */
@Composable
fun UltimateMahjongTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && darkTheme -> dynamicDarkColorScheme(context)
        dynamicColor -> dynamicLightColorScheme(context)
        darkTheme -> JadeDarkColors
        else -> JadeLightColors
    }
    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        // The standard scheme: things settle without bouncing, to keep the app calm.
        motionScheme = MotionScheme.standard(),
        shapes = AppShapes,
        typography = AppTypography,
        content = content
    )
}
