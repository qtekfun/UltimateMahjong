// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.di

import android.content.Context
import com.qtekfun.ultimatemahjong.data.GeneratedLevels
import com.qtekfun.ultimatemahjong.data.LevelSource
import java.security.SecureRandom

/** The objects shared by the screens, wired by hand. */
class AppContainer(context: Context) {
    val levels: LevelSource = GeneratedLevels(context.applicationContext.assets)

    /** Seeds of free games. The engine itself never reads a random source. */
    private val random = SecureRandom()

    fun newSeed(): Long = random.nextLong()
}
