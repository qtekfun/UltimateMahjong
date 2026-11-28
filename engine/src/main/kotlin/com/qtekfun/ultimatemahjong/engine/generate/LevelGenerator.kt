// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.generate

import com.qtekfun.ultimatemahjong.engine.difficulty.DifficultyCurve
import com.qtekfun.ultimatemahjong.engine.difficulty.DifficultyParams
import com.qtekfun.ultimatemahjong.engine.difficulty.Hardness
import com.qtekfun.ultimatemahjong.engine.difficulty.HardnessMeasure
import com.qtekfun.ultimatemahjong.engine.difficulty.PLAYOUT_HARDNESS
import com.qtekfun.ultimatemahjong.engine.layout.LayoutSpec
import com.qtekfun.ultimatemahjong.engine.layout.ProceduralLayoutGenerator
import com.qtekfun.ultimatemahjong.engine.model.Board
import com.qtekfun.ultimatemahjong.engine.model.Layout
import com.qtekfun.ultimatemahjong.engine.rng.Pcg32
import com.qtekfun.ultimatemahjong.engine.rules.TilePair
import com.qtekfun.ultimatemahjong.engine.rules.Topology
import kotlin.math.abs

/**
 * Identifies the generator's output. Any change that alters the level produced for some seed and difficulty must raise
 * it and update the golden tests in the same change.
 */
const val GENERATOR_VERSION = 3

private const val LAYOUT_RETRIES = 20

/** Playouts of the first screening, and how many candidates go on to the full measurement (design §6.4). */
internal const val SCREENING_PLAYOUTS = 32
internal const val FINALISTS = 4

data class LevelRequest(
    val seed: Long,
    val difficulty: Int,
    val largeBoards: Boolean = false,
    /** A classic or custom layout, or null for a procedural one. Its own tile count is used. */
    val layout: Layout? = null
)

/** [order] clears the board, which proves the deal solvable. */
data class GeneratedLevel(val board: Board, val order: List<TilePair>, val hardness: Hardness)

private data class Candidate(val level: GeneratedLevel, val rng: Pcg32)

/** Generates the level of a request, always the same for the same input (design §5.1). */
class LevelGenerator(private val measure: HardnessMeasure = PLAYOUT_HARDNESS) {
    /** Throws [IllegalStateException] if the layout of the request cannot be cleared. */
    fun generate(request: LevelRequest): GeneratedLevel {
        val params = DifficultyCurve.params(request.difficulty, request.largeBoards)
        val rng = Pcg32(request.seed)
        val fixed = request.layout
        val layouts = if (fixed != null) {
            sequenceOf(fixed)
        } else {
            val spec = LayoutSpec(params.tileCount, params.maxLayers, params.halfOffsets)
            (0..LAYOUT_RETRIES).asSequence().map { retry ->
                val label = if (retry == 0) "layout" else "layout-retry-$retry"
                ProceduralLayoutGenerator.generate(spec, rng.fork(label))
            }
        }
        return checkNotNull(layouts.firstNotNullOfOrNull { bestCandidate(it, params, rng) }) {
            "no solvable deal for this layout"
        }
    }

    /**
     * Screens every candidate cheaply, measures the best few in full and returns the one closest to the target, the
     * earliest one on ties. Null if no candidate could be built.
     */
    private fun bestCandidate(layout: Layout, params: DifficultyParams, rng: Pcg32): GeneratedLevel? {
        val topology = Topology(layout)
        val builder = RemovalOrderBuilder(topology, RemovalWeights(params.distanceBias, params.heightBias))
        val faceWeights = FaceWeights(params.similarity, params.tokenSpread)

        fun measured(board: Board, playouts: Int, playoutRng: Pcg32) =
            measure.measure(board, topology, playouts, params.similarity, playoutRng)

        fun distance(level: GeneratedLevel) = abs(level.hardness.score - params.targetScore)

        val screened = (0 until params.candidates).mapNotNull { index ->
            val candidateRng = rng.fork("candidate-$index")
            builder.build(candidateRng.fork("order"))?.let { order ->
                val board = Board(layout, FaceAssigner.assign(order, faceWeights, candidateRng.fork("faces")))
                val hardness = measured(board, SCREENING_PLAYOUTS, candidateRng.fork("screen"))
                Candidate(GeneratedLevel(board, order, hardness), candidateRng)
            }
        }
        // Both sorts are stable, so ties keep the order of the candidates.
        return screened
            .sortedBy { distance(it.level) }
            .take(FINALISTS)
            .sortedBy { screened.indexOf(it) }
            .map { it.level.copy(hardness = measured(it.level.board, params.playouts, it.rng.fork("measure"))) }
            .minByOrNull { distance(it) }
    }
}
