// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.data

import android.content.res.AssetManager
import com.qtekfun.ultimatemahjong.engine.format.validation.LayoutImport
import com.qtekfun.ultimatemahjong.engine.format.validation.LayoutImportResult
import com.qtekfun.ultimatemahjong.engine.generate.LevelGenerator
import com.qtekfun.ultimatemahjong.engine.generate.LevelRequest
import com.qtekfun.ultimatemahjong.engine.generate.PathLevels
import com.qtekfun.ultimatemahjong.engine.model.Board
import com.qtekfun.ultimatemahjong.engine.model.Layout

/** What the player asked to play. A null [layoutId] means a procedural layout. */
data class NewGame(
    val difficulty: Int,
    val seed: Long,
    val layoutId: String? = null,
    val pathLevel: Int? = null,
    /** Whether the player typed the seed. */
    val typedSeed: Boolean = false,
    /** Whether procedural boards may go beyond 144 tiles (R-MODE-7). Never on the path. */
    val largeBoards: Boolean = false
) {
    companion object {
        /** Level [level] of the path. Its layout is filled in by [LevelSource.resolve]. */
        fun path(level: Int) = NewGame(difficulty = level, seed = PathLevels.seed(level), pathLevel = level)
    }
}

/** Produces the deal of a new game. Slow: call it off the main thread. */
fun interface LevelSource {
    fun board(game: NewGame): Board

    /** Completes a choice with what only the source knows: the classic layout of a path level, if it has one. */
    fun resolve(game: NewGame): NewGame = game
}

/** One of the bundled layouts. [names] are by language code and always include "en". */
data class ClassicLayout(val id: String, val names: Map<String, String>, val layout: Layout) {
    fun name(language: String): String = names[language] ?: names["en"] ?: id
}

private const val CLASSIC_FOLDER = "layouts/classic"

/** The bundled layouts, read from the assets. Reading them all is slow: do it off the main thread. */
class ClassicLayouts(private val assets: AssetManager) {
    val all: List<ClassicLayout> by lazy {
        assets.list(CLASSIC_FOLDER).orEmpty()
            .filter { it.endsWith(".json") }
            .sorted()
            .map { read(it.removeSuffix(".json")) }
    }

    fun read(id: String): ClassicLayout {
        val text = assets.open("$CLASSIC_FOLDER/$id.json").bufferedReader().use { it.readText() }
        val read = LayoutImport.read(text) as LayoutImportResult.Success
        return ClassicLayout(id, read.document.name, read.layout)
    }
}

/** Generates levels, with classic layouts from [layouts]. */
class GeneratedLevels(
    private val layouts: ClassicLayouts,
    private val custom: (layoutId: String) -> Layout? = { null }
) : LevelSource {
    /** Throws [IllegalStateException] if the layout asked for is gone or cannot be dealt. */
    override fun board(game: NewGame): Board {
        val layout = game.layoutId?.let { id ->
            if (id.startsWith(CUSTOM_PREFIX)) {
                checkNotNull(custom(id)) { "no such layout: $id" }
            } else {
                layouts.read(id).layout
            }
        }
        val request = LevelRequest(game.seed, game.difficulty, game.largeBoards, layout)
        return LevelGenerator().generate(request).board
    }

    override fun resolve(game: NewGame): NewGame {
        val number = game.pathLevel ?: return game
        val level = PathLevels.level(number, layouts.all.associate { it.id to it.layout })
        return game.copy(
            difficulty = level.request.difficulty,
            seed = level.request.seed,
            layoutId = level.classicLayoutId
        )
    }
}
