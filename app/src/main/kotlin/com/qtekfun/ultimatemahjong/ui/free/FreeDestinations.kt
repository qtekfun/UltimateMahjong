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

/** The free mode setup and its list of layouts, sharing the [setup]. [play] starts the game it describes. */
internal fun NavGraphBuilder.freeMode(
    nav: NavHostController,
    setup: MutableState<FreeSetup>,
    container: AppContainer,
    play: (FreeSetup) -> Unit
) {
    val layouts = LayoutShelves(container.classicLayouts, container.customLayouts)
    composable(Routes.FREE) {
        var choices by setup
        val suggested by container.suggestedDifficulty.collectAsStateWithLifecycle(null)
        // The suggestion is preselected until the player chooses a difficulty (R-MODE-4).
        val shown = choices.suggesting(suggested)
        val chosen by produceState<ClassicLayout?>(null, choices.layoutId) {
            val id = choices.layoutId
            value = id?.let { withContext(Dispatchers.IO) { layouts.find(it) } }
            // A custom layout that has been deleted is no longer a choice.
            if (id != null && value == null) choices = choices.copy(layoutId = null)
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
        val all by allLayouts(layouts.classic)
        val custom by layouts.custom.all.collectAsStateWithLifecycle(emptyList())
        LayoutPickerScreen(
            layouts = all?.let { custom + it },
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
