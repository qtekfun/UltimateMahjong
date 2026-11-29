// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.free

import com.qtekfun.ultimatemahjong.data.CUSTOM_PREFIX
import com.qtekfun.ultimatemahjong.data.ClassicLayout
import com.qtekfun.ultimatemahjong.data.ClassicLayouts
import com.qtekfun.ultimatemahjong.data.CustomLayouts

/** The layouts a free game can be played on: those of the app and those the player imported. */
internal class LayoutShelves(val classic: ClassicLayouts, val custom: CustomLayouts) {
    /** Slow: not for the main thread. */
    fun find(id: String): ClassicLayout? = if (id.startsWith(CUSTOM_PREFIX)) custom.find(id) else classic.read(id)
}
