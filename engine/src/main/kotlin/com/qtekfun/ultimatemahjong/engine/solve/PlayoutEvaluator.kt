// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.solve

import com.qtekfun.ultimatemahjong.engine.model.Board
import com.qtekfun.ultimatemahjong.engine.rng.Pcg32
import com.qtekfun.ultimatemahjong.engine.rules.Topology

/** What a series of simulated games showed. */
data class PlayoutStats(val wins: Int, val playouts: Int, val meanBranching: Double, val steps: Long)

/** Plays simulated games on one board (design §6.1). Not thread safe: it reuses its buffers. */
class PlayoutEvaluator(board: Board, topology: Topology = Topology(board.layout)) {
    private val state = PlayState(topology, board.faces)
    private val moves = IntArray(state.maxMoves())
    private val unlocking = IntArray(moves.size)
    private var steps = 0L
    private var branches = 0L

    /** Half of the games use the random player and half the careful one; an odd game goes to the random player. */
    fun evaluate(playouts: Int, rng: Pcg32): PlayoutStats {
        require(playouts > 0) { "at least one playout: $playouts" }
        steps = 0
        branches = 0
        var wins = 0
        for (game in 0 until playouts) {
            if (play(careful = game % 2 == 1, rng)) wins++
        }
        val branching = if (steps == 0L) 0.0 else branches.toDouble() / steps
        return PlayoutStats(wins, playouts, branching, steps)
    }

    /** Plays one game to the end and reports whether it cleared the board. */
    internal fun play(careful: Boolean, rng: Pcg32): Boolean {
        state.reset()
        while (state.remaining > 0) {
            val count = state.matchableMoves(moves)
            if (count == 0) return false
            steps++
            branches += count
            val move = if (careful) carefulMove(count, rng) else moves[rng.nextInt(count)]
            state.remove(firstOf(move))
            state.remove(secondOf(move))
        }
        return true
    }

    /** A safe move if there is one, else a pair that opens something, else any pair. */
    private fun carefulMove(count: Int, rng: Pcg32): Int {
        val safe = state.safeMove()
        if (safe >= 0) return safe
        var useful = 0
        for (i in 0 until count) {
            val move = moves[i]
            if (state.blocksSomething(firstOf(move)) ||
                state.blocksSomething(secondOf(move))
            ) {
                unlocking[useful++] = move
            }
        }
        return if (useful > 0) unlocking[rng.nextInt(useful)] else moves[rng.nextInt(count)]
    }
}
