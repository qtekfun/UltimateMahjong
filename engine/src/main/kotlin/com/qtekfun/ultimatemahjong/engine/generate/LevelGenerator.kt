// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.generate

import com.qtekfun.ultimatemahjong.engine.difficulty.DifficultyCurve
import com.qtekfun.ultimatemahjong.engine.difficulty.DifficultyParams
import com.qtekfun.ultimatemahjong.engine.difficulty.HardnessMeasure
import com.qtekfun.ultimatemahjong.engine.difficulty.STUB_HARDNESS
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
const val GENERATOR_VERSION = 1

private const val LAYOUT_RETRIES = 20

data class LevelRequest(
    val seed: Long,
    val difficulty: Int,
    val largeBoards: Boolean = false,
    /** A classic or custom layout, or null for a procedural one. Its own tile count is used. */
    val layout: Layout? = null
)

/** [order] clears the board, which proves the deal solvable. */
data class GeneratedLevel(val board: Board, val order: List<TilePair>, val score: Double)

/** Generates the level of a request, always the same for the same input (design §5.1). */
class LevelGenerator(private val hardness: HardnessMeasure = STUB_HARDNESS) {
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

    /** The candidate whose score is closest to the target, the earliest one on ties; null if none could be built. */
    private fun bestCandidate(layout: Layout, params: DifficultyParams, rng: Pcg32): GeneratedLevel? {
        val builder = RemovalOrderBuilder(Topology(layout), RemovalWeights(params.distanceBias, params.heightBias))
        val faceWeights = FaceWeights(params.similarity, params.tokenSpread)
        var best: GeneratedLevel? = null
        for (candidate in 0 until params.candidates) {
            val candidateRng = rng.fork("candidate-$candidate")
            val order = builder.build(candidateRng.fork("order")) ?: continue
            val board = Board(layout, FaceAssigner.assign(order, faceWeights, candidateRng.fork("faces")))
            val score = hardness.score(board, params, candidateRng.fork("measure"))
            if (best == null || abs(score - params.targetScore) < abs(best.score - params.targetScore)) {
                best = GeneratedLevel(board, order, score)
            }
        }
        return best
    }
}
