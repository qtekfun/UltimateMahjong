// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong

import android.app.Application
import com.qtekfun.ultimatemahjong.di.AppContainer

class UltimateMahjongApp : Application() {
    val container by lazy { AppContainer(this) }
}
