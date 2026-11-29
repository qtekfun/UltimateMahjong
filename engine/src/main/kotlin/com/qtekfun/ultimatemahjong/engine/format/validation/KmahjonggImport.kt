// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.format.validation

import com.qtekfun.ultimatemahjong.engine.difficulty.DifficultyCurve
import com.qtekfun.ultimatemahjong.engine.format.KmahjonggLayoutParser
import com.qtekfun.ultimatemahjong.engine.format.KmahjonggParseResult
import com.qtekfun.ultimatemahjong.engine.generate.RemovalOrderBuilder
import com.qtekfun.ultimatemahjong.engine.generate.RemovalWeights
import com.qtekfun.ultimatemahjong.engine.layout.LayoutProblem
import com.qtekfun.ultimatemahjong.engine.layout.LayoutValidation
import com.qtekfun.ultimatemahjong.engine.model.Layout
import com.qtekfun.ultimatemahjong.engine.rng.Pcg32
import com.qtekfun.ultimatemahjong.engine.rules.Topology
import java.security.MessageDigest

private const val ID_LENGTH = 16
private const val ALL_WEIGHTS_AT_TOP = 100

/** The difficulties whose weights a layout is tried with: the easiest, and one where every weight is at its top. */
private val TRIED_DIFFICULTIES = listOf(1, ALL_WEIGHTS_AT_TOP)

/** Why a KMahjongg layout file cannot be used. */
sealed interface LayoutFileProblem {
    /** Not a layout file, or one whose grid is wrong. */
    data class Unparsable(val failure: KmahjonggParseResult.Failure) : LayoutFileProblem

    data class Invalid(val problem: LayoutProblem) : LayoutFileProblem

    data class TooManyTiles(val count: Int) : LayoutFileProblem

    /** No solvable deal can be built on it: tiles would always be left blocked. */
    data object CannotBeDealt : LayoutFileProblem
}

sealed interface KmahjonggImportResult {
    data class Success(val layout: Layout) : KmahjonggImportResult

    data class Rejected(val problem: LayoutFileProblem) : KmahjonggImportResult
}

/** Reads a KMahjongg layout file from an untrusted source (design §8). Slow: not for the UI thread. */
object KmahjonggImport {
    /** Two full tile sets, the largest board the app deals (R-MODE-7). */
    const val MAX_TILES = 288

    fun read(text: String): KmahjonggImportResult {
        val problem: LayoutFileProblem?
        return when (val parsed = KmahjonggLayoutParser.parse(text)) {
            is KmahjonggParseResult.Failure -> KmahjonggImportResult.Rejected(LayoutFileProblem.Unparsable(parsed))

            is KmahjonggParseResult.Success -> {
                val layout = Layout(parsed.positions)
                problem = check(layout)
                if (problem == null) {
                    KmahjonggImportResult.Success(layout)
                } else {
                    KmahjonggImportResult.Rejected(problem)
                }
            }
        }
    }

    /** The first reason [layout] cannot be a custom layout, or null. */
    fun check(layout: Layout): LayoutFileProblem? {
        if (layout.size > MAX_TILES) return LayoutFileProblem.TooManyTiles(layout.size)
        // Imported layouts may have floating tiles (design §5.5).
        val invalid = LayoutValidation.check(layout, requireSupport = false)?.let(LayoutFileProblem::Invalid)
        return invalid ?: LayoutFileProblem.CannotBeDealt.takeUnless { canBeDealt(layout) }
    }

    /** A layout the generator cannot clear would stop every game on it (design §8.2). */
    private fun canBeDealt(layout: Layout): Boolean {
        val topology = Topology(layout)
        return TRIED_DIFFICULTIES.all { difficulty ->
            val params = DifficultyCurve.params(difficulty)
            val weights = RemovalWeights(params.distanceBias, params.heightBias)
            RemovalOrderBuilder(topology, weights).build(Pcg32(difficulty.toLong())) != null
        }
    }

    /** The id of a custom layout: it depends only on where the tiles lie. */
    fun id(layout: Layout): String {
        val canonical = layout.positions.sortedWith(compareBy({ it.z }, { it.y }, { it.x }))
            .joinToString("") { "${it.z},${it.y},${it.x};" }
        val digest = MessageDigest.getInstance("SHA-256").digest(canonical.encodeToByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(ID_LENGTH)
    }
}
