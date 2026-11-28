// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.qtekfun.ultimatemahjong.data.NewGame
import com.qtekfun.ultimatemahjong.ui.game.GameActions
import com.qtekfun.ultimatemahjong.ui.game.GameScreen
import com.qtekfun.ultimatemahjong.ui.game.GameUiState
import com.qtekfun.ultimatemahjong.ui.game.GameViewModel
import com.qtekfun.ultimatemahjong.ui.start.StartScreen
import com.qtekfun.ultimatemahjong.ui.theme.UltimateMahjongTheme

class MainActivity : ComponentActivity() {
    private val container get() = (application as UltimateMahjongApp).container

    private val game: GameViewModel by viewModels {
        viewModelFactory { initializer { GameViewModel(container.levels) } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val actions = GameActions(game::tap, game::hint, game::undo, game::redo, game::restart, game::exit)
        setContent {
            UltimateMahjongTheme {
                val state by game.state.collectAsStateWithLifecycle()
                if (state == GameUiState.Idle) {
                    StartScreen(onStart = { difficulty, layoutId ->
                        game.newGame(NewGame(difficulty, container.newSeed(), layoutId))
                    })
                } else {
                    GameScreen(state, actions)
                }
            }
        }
    }
}
