// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine

import com.qtekfun.ultimatemahjong.engine.format.validation.LayoutImport
import com.qtekfun.ultimatemahjong.engine.format.validation.LayoutImportResult
import com.qtekfun.ultimatemahjong.engine.model.Layout
import java.io.File

/** The classic layouts bundled with the app, by id. */
val classicLayouts: Map<String, Layout> by lazy {
    File("../app/src/main/assets/layouts/classic")
        .listFiles { file -> file.extension == "json" }!!
        .sortedBy { it.name }
        .associate {
            it.nameWithoutExtension to (LayoutImport.read(it.readText()) as LayoutImportResult.Success).layout
        }
}
