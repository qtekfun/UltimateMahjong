// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.qtekfun.ultimatemahjong.ui.AppNavigation
import com.qtekfun.ultimatemahjong.ui.game.GameViewModel
import com.qtekfun.ultimatemahjong.ui.theme.UltimateMahjongTheme

class MainActivity : ComponentActivity() {
    private val container get() = (application as UltimateMahjongApp).container

    internal val game: GameViewModel by viewModels {
        viewModelFactory { initializer { GameViewModel(container.levels, autosave = container.autosave) } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            UltimateMahjongTheme {
                AppNavigation(game, container.path, container::newSeed)
            }
        }
    }
}
