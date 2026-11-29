// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.qtekfun.ultimatemahjong.ui.AppNavigation
import com.qtekfun.ultimatemahjong.ui.game.GameViewModel
import com.qtekfun.ultimatemahjong.ui.theme.UltimateMahjongTheme

/** An AppCompatActivity only for the per-app language of Android 12; everything on screen is Compose. */
class MainActivity : AppCompatActivity() {
    private val container get() = (application as UltimateMahjongApp).container

    internal val game: GameViewModel by viewModels {
        viewModelFactory { initializer { GameViewModel(container.levels, autosave = container.autosave) } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val stored by container.settings.settings.collectAsStateWithLifecycle()
            // Nothing is drawn for the instant it takes to read them, so that no wrong theme flashes by.
            val settings = stored ?: return@setContent
            val dark = settings.themeMode.isDark(isSystemInDarkTheme())
            SystemBars(dark)
            LaunchedEffect(settings.undoPolicy) { game.undoPolicy = settings.undoPolicy }
            UltimateMahjongTheme(darkTheme = dark, dynamicColor = settings.dynamicColor) {
                AppNavigation(game, container, settings)
            }
        }
    }

    /** The icons of the system bars follow the theme of the app, which may not be that of the system. */
    @Composable
    private fun SystemBars(dark: Boolean) {
        LaunchedEffect(dark) {
            val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
            enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
        }
    }
}
