// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.tools.bench

import com.qtekfun.ultimatemahjong.engine.difficulty.DifficultyCurve
import com.qtekfun.ultimatemahjong.engine.difficulty.Hardness
import com.qtekfun.ultimatemahjong.engine.difficulty.HardnessMeasure
import com.qtekfun.ultimatemahjong.engine.difficulty.PLAYOUT_HARDNESS
import com.qtekfun.ultimatemahjong.engine.generate.LevelGenerator
import com.qtekfun.ultimatemahjong.engine.generate.LevelRequest
import com.qtekfun.ultimatemahjong.engine.generate.PathLevels
import com.qtekfun.ultimatemahjong.engine.model.Board
import com.qtekfun.ultimatemahjong.engine.model.TileSet
import com.qtekfun.ultimatemahjong.engine.rng.Pcg32
import com.qtekfun.ultimatemahjong.engine.rng.shuffle
import com.qtekfun.ultimatemahjong.engine.solve.ExactSolver
import com.qtekfun.ultimatemahjong.engine.solve.NodeBudget
import com.qtekfun.ultimatemahjong.engine.solve.SolveResult

private const val NANOS_PER_MILLI = 1_000_000.0
private const val SEEDS_PER_DIFFICULTY = 1000
private const val WARM_UP_LEVELS = 20
private const val WARM_UP_STEP = 3
private const val MILLIS_PER_SECOND = 1000
private const val SOLVER_BOARDS = 20
private const val SOLVER_DIFFICULTY = 40

/** Used where only the board matters, not its difficulty. */
private val NO_HARDNESS = Hardness(score = 0.0, successRate = 0.0, meanBranching = 0.0, wins = 0, playouts = 1)

/** One generated level. [hintSolved] says whether the solver found a solution within the hint budget. */
data class LevelRecord(
    val difficulty: Int,
    val sample: Int,
    val tiles: Int,
    val layers: Int,
    val score: Double,
    val target: Double,
    val successRate: Double,
    val branching: Double,
    /** Moves simulated while choosing among the candidates. */
    val operations: Long,
    val millis: Double,
    val hintSolved: Boolean,
    val hintMillis: Double
)

data class SolverSpeed(val nodes: Long, val millis: Double) {
    val nodesPerSecond: Long get() = if (millis > 0) (nodes * MILLIS_PER_SECOND / millis).toLong() else 0
}

/** Runs the generator a few times so that timings do not include class loading and compilation. */
fun warmUp() {
    repeat(WARM_UP_LEVELS) {
        LevelGenerator().generate(
            LevelRequest(
                seed = it.toLong(),
                difficulty =
                    it * WARM_UP_STEP + 1
            )
        )
    }
}

fun measureLevels(difficulties: IntRange, samples: Int, progress: (Int) -> Unit = {}): List<LevelRecord> =
    difficulties.flatMap { difficulty ->
        (0 until samples).map { measureLevel(difficulty, it) }.also { progress(difficulty) }
    }

private fun measureLevel(difficulty: Int, sample: Int): LevelRecord {
    var operations = 0L
    val counting = HardnessMeasure { board, topology, playouts, similarity, rng ->
        PLAYOUT_HARDNESS.measure(board, topology, playouts, similarity, rng).also { operations += it.steps }
    }
    val seed = PathLevels.seed(difficulty * SEEDS_PER_DIFFICULTY + sample)
    val start = System.nanoTime()
    val level = LevelGenerator(counting).generate(LevelRequest(seed = seed, difficulty = difficulty))
    val millis = (System.nanoTime() - start) / NANOS_PER_MILLI

    val solver = ExactSolver(level.board)
    val hintStart = System.nanoTime()
    val result = solver.solve(NodeBudget.HINT)
    val hintMillis = (System.nanoTime() - hintStart) / NANOS_PER_MILLI
    return LevelRecord(
        difficulty = difficulty,
        sample = sample,
        tiles = level.board.size,
        layers = level.board.layout.positions.maxOf { it.z } + 1,
        score = level.hardness.score,
        target = DifficultyCurve.params(difficulty).targetScore,
        successRate = level.hardness.successRate,
        branching = level.hardness.meanBranching,
        operations = operations,
        millis = millis,
        hintSolved = result is SolveResult.Solvable,
        hintMillis = hintMillis
    )
}

/**
 * Solver speed on boards with their faces shuffled. Those are often unsolvable, so the search visits many nodes, unlike
 * on generated deals.
 */
fun measureSolver(): SolverSpeed {
    var nodes = 0L
    var nanos = 0L
    repeat(SOLVER_BOARDS) { index ->
        val level = LevelGenerator { _, _, _, _, _ -> NO_HARDNESS }
            .generate(LevelRequest(seed = index.toLong(), difficulty = SOLVER_DIFFICULTY))
        val faces = level.board.faces.toMutableList()
        Pcg32(index.toLong()).shuffle(faces)
        val solver = ExactSolver(Board(level.board.layout, faces))
        val start = System.nanoTime()
        solver.solve(NodeBudget.HINT, TileSet.full(level.board.size))
        nanos += System.nanoTime() - start
        nodes += solver.nodes
    }
    return SolverSpeed(nodes, nanos / NANOS_PER_MILLI)
}
