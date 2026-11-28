// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.solve

import com.qtekfun.ultimatemahjong.engine.model.Board
import com.qtekfun.ultimatemahjong.engine.model.TileSet
import com.qtekfun.ultimatemahjong.engine.rules.TilePair
import com.qtekfun.ultimatemahjong.engine.rules.Topology
import com.qtekfun.ultimatemahjong.engine.rules.matchablePairs

sealed interface SolveResult {
    /** [path] clears the position when played in order. */
    data class Solvable(val path: List<TilePair>) : SolveResult

    data object Unsolvable : SolveResult

    /** The node budget ran out first. */
    data object Unknown : SolveResult
}

/** Budgets are counted in nodes, never in time, so that every device reaches the same answer (design §4). */
object NodeBudget {
    /** For hints; meant to stay within 300 ms on a phone. Calibrated in Phase 4 and 5. */
    const val HINT = 200_000

    /** For checking an imported level. */
    const val IMPORT = 2_000_000
}

private const val MIN_MEMO_LOG2 = 8
private const val MAX_MEMO_LOG2 = 18

/** Depth-first search for a way to clear a position (design §6.3). Not thread safe. */
class ExactSolver(private val board: Board, private val topology: Topology = Topology(board.layout)) {
    private val state = PlayState(topology, board.faces)
    private val buffer = IntArray(state.maxMoves())

    /** Nodes visited by the last call to [solve]. */
    var nodes = 0
        private set

    fun solve(nodeBudget: Int, present: TileSet = TileSet.full(board.size)): SolveResult {
        require(present.capacity == board.size) { "position of another board" }
        val search = Search(present.copy(), nodeBudget)
        val found = search.run()
        nodes = minOf(search.visited, nodeBudget)
        return when {
            found -> SolveResult.Solvable(search.path.map { TilePair.of(firstOf(it), secondOf(it)) })
            search.exhausted -> SolveResult.Unknown
            else -> SolveResult.Unsolvable
        }
    }

    /**
     * The pair to suggest (R-HELP-1): the first move of a solution if one is found within the budget, otherwise the
     * matchable pair with the lowest indices. Null if nothing can be played.
     */
    fun hint(present: TileSet, nodeBudget: Int = NodeBudget.HINT): TilePair? {
        val result = solve(nodeBudget, present)
        return (result as? SolveResult.Solvable)?.path?.firstOrNull()
            ?: topology.matchablePairs(board.faces, present).firstOrNull()
    }

    private inner class Search(private val present: TileSet, private val budget: Int) {
        val path = ArrayList<Int>(board.size / 2)
        var visited = 0
        val exhausted get() = visited > budget
        private val losing = LosingStates(memoLog2(budget))

        init {
            state.reset()
            for (tile in 0 until board.size) {
                if (tile !in present) state.remove(tile)
            }
        }

        fun run(): Boolean {
            if (++visited > budget) return false
            val mark = path.size
            var safe = state.safeMove()
            while (safe >= 0) {
                play(safe)
                safe = state.safeMove()
            }
            val solved = state.remaining == 0 || branch()
            if (!solved) undoTo(mark)
            return solved
        }

        private fun branch(): Boolean {
            val hash = present.hash64()
            if (hash in losing) return false
            val solved = orderedMoves().any { tryMove(it) }
            // A state is only known to be losing if every move was explored to the end.
            if (!solved && !exhausted) losing.add(hash)
            return solved
        }

        private fun tryMove(move: Int): Boolean {
            if (exhausted) return false
            val mark = path.size
            play(move)
            val solved = run()
            if (!solved) undoTo(mark)
            return solved
        }

        /** Moves that take high tiles and open much are tried first. */
        private fun orderedMoves(): IntArray {
            val count = state.matchableMoves(buffer)
            return buffer.copyOf(count)
                .sortedByDescending { priority(firstOf(it)) + priority(secondOf(it)) }
                .toIntArray()
        }

        private fun priority(tile: Int): Int =
            board.layout.positions[tile].z * 2 + if (state.blocksSomething(tile)) 1 else 0

        private fun play(move: Int) {
            state.remove(firstOf(move))
            state.remove(secondOf(move))
            present.remove(firstOf(move))
            present.remove(secondOf(move))
            path += move
        }

        private fun undoTo(length: Int) {
            while (path.size > length) {
                val move = path.removeAt(path.lastIndex)
                state.restore(secondOf(move))
                state.restore(firstOf(move))
                present.add(firstOf(move))
                present.add(secondOf(move))
            }
        }
    }

    private fun memoLog2(budget: Int): Int {
        var log2 = MIN_MEMO_LOG2
        while (log2 < MAX_MEMO_LOG2 && (1 shl log2) < budget) log2++
        return log2
    }
}
