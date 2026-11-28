// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.data

import android.content.res.AssetManager
import com.qtekfun.ultimatemahjong.engine.format.validation.LayoutImport
import com.qtekfun.ultimatemahjong.engine.format.validation.LayoutImportResult
import com.qtekfun.ultimatemahjong.engine.generate.LevelGenerator
import com.qtekfun.ultimatemahjong.engine.generate.LevelRequest
import com.qtekfun.ultimatemahjong.engine.model.Board
import com.qtekfun.ultimatemahjong.engine.model.Layout

/** What the player asked to play. A null [layoutId] means a procedural layout. */
data class NewGame(val difficulty: Int, val seed: Long, val layoutId: String? = null)

/** Produces the deal of a new game. Slow: call it off the main thread. */
fun interface LevelSource {
    fun board(game: NewGame): Board
}

/** Generates levels, reading classic layouts from the bundled assets. */
class GeneratedLevels(private val assets: AssetManager) : LevelSource {
    override fun board(game: NewGame): Board {
        val layout = game.layoutId?.let(::classicLayout)
        val request = LevelRequest(seed = game.seed, difficulty = game.difficulty, layout = layout)
        return LevelGenerator().generate(request).board
    }

    private fun classicLayout(id: String): Layout {
        val text = assets.open("layouts/classic/$id.json").bufferedReader().use { it.readText() }
        return (LayoutImport.read(text) as LayoutImportResult.Success).layout
    }
}
