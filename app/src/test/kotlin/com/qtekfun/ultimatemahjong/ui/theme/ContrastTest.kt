// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.qtekfun.ultimatemahjong.ui.board.TileTheme
import com.qtekfun.ultimatemahjong.ui.game.GLASS
import com.qtekfun.ultimatemahjong.ui.game.IVORY
import org.junit.Assert.assertEquals
import org.junit.Test

/** WCAG 2.2: text needs 4.5 to 1; large shapes and outlines 3 to 1. */
private const val TEXT = 4.5f
private const val SHAPE = 3f

/** The contrast ratio of two opaque colours. */
private fun ratio(a: Color, b: Color): Float {
    val light = maxOf(a.luminance(), b.luminance())
    val dark = minOf(a.luminance(), b.luminance())
    return (light + 0.05f) / (dark + 0.05f)
}

private data class Colours(val name: String, val front: Color, val back: Color, val least: Float)

private fun assertContrast(pairs: List<Colours>) {
    val failing = pairs.filter { ratio(it.front, it.back) < it.least }
        .map { "${it.name}: ${ratio(it.front, it.back)} < ${it.least}" }
    assertEquals(emptyList<String>(), failing)
}

private fun ColorScheme.pairs(theme: String): List<Colours> {
    fun text(name: String, front: Color, back: Color) = Colours("$theme $name", front, back, TEXT)
    val surfaces = listOf(
        "surface" to surface,
        "surfaceContainer" to surfaceContainer,
        "surfaceContainerHighest" to surfaceContainerHighest
    )
    return surfaces.flatMap { (name, back) ->
        listOf(
            text("onSurface on $name", onSurface, back),
            text("onSurfaceVariant on $name", onSurfaceVariant, back)
        )
    } + listOf(
        // Text buttons and titles in the main colour.
        text("primary on surface", primary, surface),
        text("primary on surfaceContainer", primary, surfaceContainer),
        text("onPrimary on primary", onPrimary, primary),
        text("onPrimaryContainer on primaryContainer", onPrimaryContainer, primaryContainer),
        text("onSecondaryContainer on secondaryContainer", onSecondaryContainer, secondaryContainer),
        Colours("$theme outline on surface", outline, surface, SHAPE)
    )
}

// covers R-UI-5
class ContrastTest {
    @Test
    fun theTextOfTheAppIsReadableInBothThemes() {
        assertContrast(JadeLightColors.pairs("light") + JadeDarkColors.pairs("dark"))
    }

    @Test
    fun theArtworkOfEveryTileThemeStandsOutFromItsFace() {
        assertContrast(
            TileTheme.entries.flatMap { theme ->
                val colors = theme.colors
                listOf(colors.body, colors.bodyShade).flatMap { body ->
                    listOf(
                        // Also the index labels.
                        Colours("$theme ink", colors.ink, body, TEXT),
                        Colours("$theme blue", colors.blue, body, TEXT),
                        Colours("$theme green", colors.green, body, TEXT),
                        Colours("$theme red", colors.red, body, TEXT)
                    )
                }
            }
        )
    }

    /** The cloth under the middle of the light, with the lightest thread of its weave: the hardest place to read. */
    private fun lit(felt: Color) = if (felt ==
        Color.Black
    ) {
        felt
    } else {
        lerp(lerp(felt, Color.White, 0.07f), Color.White, 0.13f)
    }

    @Test
    fun theWritingOfTheTableButtonsIsReadableOnEveryFelt() {
        assertContrast(
            TileTheme.entries.flatMap { theme ->
                listOf(lit(theme.colors.feltCenter), theme.colors.feltEdge).map { felt ->
                    // The buttons are translucent: what is read against is the glass over the cloth.
                    Colours("$theme table button", IVORY, GLASS.compositeOver(felt), TEXT)
                }
            }
        )
    }

    @Test
    fun tilesStandOutFromTheFelt() {
        assertContrast(
            TileTheme.entries.map { theme ->
                val colors = theme.colors
                // The dark tiles are told from their dark felt by their light edge.
                val edge = if (theme == TileTheme.Dark) colors.edge else colors.body
                Colours("$theme tile on felt", edge, colors.feltCenter, SHAPE)
            }
        )
    }

    /** Selection and hint also lift or pulse; their outline still has to be seen against the felt around it. */
    @Test
    fun theMarksStandOutFromTheFelt() {
        assertContrast(
            TileTheme.entries.flatMap { theme ->
                val colors = theme.colors
                listOf(colors.feltCenter, colors.feltEdge).map { felt ->
                    Colours("$theme selection", colors.selection, felt, SHAPE)
                }
            }
        )
    }

    @Test
    fun theHighContrastMarksStandOutFromTheTileToo() {
        val colors = TileTheme.HighContrast.colors
        assertContrast(
            listOf(
                Colours("selection on body", colors.selection, colors.body, 2.5f),
                Colours("hint on body", colors.hint, colors.body, SHAPE),
                Colours("hint on felt", colors.hint, colors.feltCenter, SHAPE)
            )
        )
    }
}
