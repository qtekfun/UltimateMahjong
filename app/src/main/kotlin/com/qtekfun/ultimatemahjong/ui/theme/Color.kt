// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

@file:Suppress("MagicNumber")

package com.qtekfun.ultimatemahjong.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/** The felt tables are made of, a shade deeper in the dark theme. */
internal val FeltLight = Color(0xFF1F5C46)
internal val FeltDark = Color(0xFF17412F)

/*
 * The app's own colours, used when dynamic colour is off: jade green, the ivory of the tiles and a touch of the red
 * of the dragon.
 */
internal val JadeLightColors = lightColorScheme(
    primary = Color(0xFF1F6A4F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFAEF1CF),
    onPrimaryContainer = Color(0xFF00513A),
    inversePrimary = Color(0xFF8BD6B4),
    secondary = Color(0xFF4D6357),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD0E8D9),
    onSecondaryContainer = Color(0xFF364B40),
    tertiary = Color(0xFF8F4A40),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDAD4),
    onTertiaryContainer = Color(0xFF72342A),
    background = Color(0xFFFBF8F0),
    onBackground = Color(0xFF1B1C18),
    surface = Color(0xFFFBF8F0),
    onSurface = Color(0xFF1B1C18),
    surfaceVariant = Color(0xFFDEE5DB),
    onSurfaceVariant = Color(0xFF424943),
    surfaceTint = Color(0xFF1F6A4F),
    inverseSurface = Color(0xFF30312C),
    inverseOnSurface = Color(0xFFF2F0E8),
    outline = Color(0xFF727972),
    outlineVariant = Color(0xFFC2C9C0),
    surfaceBright = Color(0xFFFBF8F0),
    surfaceDim = Color(0xFFDBDAD1),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF5F2EA),
    surfaceContainer = Color(0xFFEFEDE4),
    surfaceContainerHigh = Color(0xFFE9E7DF),
    surfaceContainerHighest = Color(0xFFE4E2D9)
)

internal val JadeDarkColors = darkColorScheme(
    primary = Color(0xFF8BD6B4),
    onPrimary = Color(0xFF003827),
    primaryContainer = Color(0xFF00513A),
    onPrimaryContainer = Color(0xFFAEF1CF),
    inversePrimary = Color(0xFF1F6A4F),
    secondary = Color(0xFFB4CCBE),
    onSecondary = Color(0xFF20352A),
    secondaryContainer = Color(0xFF364B40),
    onSecondaryContainer = Color(0xFFD0E8D9),
    tertiary = Color(0xFFFFB4A8),
    onTertiary = Color(0xFF561E16),
    tertiaryContainer = Color(0xFF72342A),
    onTertiaryContainer = Color(0xFFFFDAD4),
    background = Color(0xFF111411),
    onBackground = Color(0xFFE1E3DD),
    surface = Color(0xFF111411),
    onSurface = Color(0xFFE1E3DD),
    surfaceVariant = Color(0xFF414942),
    onSurfaceVariant = Color(0xFFC1C9C0),
    surfaceTint = Color(0xFF8BD6B4),
    inverseSurface = Color(0xFFE1E3DD),
    inverseOnSurface = Color(0xFF2E312E),
    outline = Color(0xFF8B938B),
    outlineVariant = Color(0xFF414942),
    surfaceBright = Color(0xFF373A36),
    surfaceDim = Color(0xFF111411),
    surfaceContainerLowest = Color(0xFF0C0F0C),
    surfaceContainerLow = Color(0xFF191C19),
    surfaceContainer = Color(0xFF1D201D),
    surfaceContainerHigh = Color(0xFF282B27),
    surfaceContainerHighest = Color(0xFF323632)
)
