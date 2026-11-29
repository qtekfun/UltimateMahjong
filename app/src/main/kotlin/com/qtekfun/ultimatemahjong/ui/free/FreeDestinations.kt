// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.free

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.qtekfun.ultimatemahjong.data.ClassicLayout
import com.qtekfun.ultimatemahjong.data.ClassicLayouts
import com.qtekfun.ultimatemahjong.di.AppContainer
import com.qtekfun.ultimatemahjong.ui.Routes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The free mode setup and its list of classic layouts, sharing the [setup]. [play] starts the game it describes. */
internal fun NavGraphBuilder.freeMode(
    nav: NavHostController,
    setup: MutableState<FreeSetup>,
    container: AppContainer,
    play: (FreeSetup) -> Unit
) {
    val layouts = container.classicLayouts
    composable(Routes.FREE) {
        var choices by setup
        val suggested by container.suggestedDifficulty.collectAsStateWithLifecycle(null)
        // The suggestion is preselected until the player chooses a difficulty (R-MODE-4).
        val shown = choices.suggesting(suggested)
        val chosen by produceState<ClassicLayout?>(null, choices.layoutId) {
            value = choices.layoutId?.let { withContext(Dispatchers.IO) { layouts.read(it) } }
        }
        FreeSetupScreen(
            setup = shown,
            layout = chosen,
            actions = FreeSetupActions(
                change = { choices = it },
                chooseLayout = { nav.navigate(Routes.LAYOUTS) { launchSingleTop = true } },
                play = { play(shown) },
                back = { nav.popBackStack(Routes.HOME, inclusive = false) }
            ),
            suggested = suggested
        )
    }
    composable(Routes.LAYOUTS) {
        var choices by setup
        val all by allLayouts(layouts)
        LayoutPickerScreen(
            layouts = all,
            chosen = choices.layoutId,
            onChoose = {
                choices = choices.copy(layoutId = it)
                nav.popBackStack(Routes.FREE, inclusive = false)
            },
            onBack = { nav.popBackStack(Routes.FREE, inclusive = false) }
        )
    }
}

@Composable
private fun allLayouts(layouts: ClassicLayouts) = produceState<List<ClassicLayout>?>(null, layouts) {
    value = withContext(Dispatchers.IO) { layouts.all }
}
