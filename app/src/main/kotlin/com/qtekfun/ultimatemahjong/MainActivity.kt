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
import com.qtekfun.ultimatemahjong.engine.rules.GameAction
import com.qtekfun.ultimatemahjong.ui.game.GameActions
import com.qtekfun.ultimatemahjong.ui.game.GameScreen
import com.qtekfun.ultimatemahjong.ui.game.GameUiState
import com.qtekfun.ultimatemahjong.ui.game.GameViewModel
import com.qtekfun.ultimatemahjong.ui.start.StartScreen
import com.qtekfun.ultimatemahjong.ui.theme.UltimateMahjongTheme

class MainActivity : ComponentActivity() {
    private val container get() = (application as UltimateMahjongApp).container

    internal val game: GameViewModel by viewModels {
        viewModelFactory { initializer { GameViewModel(container.levels, autosave = container.autosave) } }
    }

    override fun onResume() {
        super.onResume()
        game.setScreenResumed(true)
    }

    override fun onPause() {
        game.setScreenResumed(false)
        super.onPause()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val actions = GameActions(
            tap = game::tap,
            hint = game::hint,
            undo = { game.act(GameAction.Undo) },
            redo = { game.act(GameAction.Redo) },
            restart = { game.act(GameAction.Restart) },
            exit = game::exit
        )
        setContent {
            UltimateMahjongTheme {
                val state by game.state.collectAsStateWithLifecycle()
                val idle = state as? GameUiState.Idle
                if (idle != null) {
                    StartScreen(
                        onStart = { difficulty, layoutId ->
                            game.newGame(NewGame(difficulty, container.newSeed(), layoutId))
                        },
                        onContinue = game::resume.takeIf { idle.canContinue }
                    )
                } else {
                    GameScreen(state, actions)
                }
            }
        }
    }
}
