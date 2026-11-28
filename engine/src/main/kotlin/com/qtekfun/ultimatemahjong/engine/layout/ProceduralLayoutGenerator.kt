// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.layout

import com.qtekfun.ultimatemahjong.engine.generate.RemovalOrderBuilder
import com.qtekfun.ultimatemahjong.engine.generate.RemovalWeights
import com.qtekfun.ultimatemahjong.engine.model.Layout
import com.qtekfun.ultimatemahjong.engine.model.Position
import com.qtekfun.ultimatemahjong.engine.rng.Pcg32
import com.qtekfun.ultimatemahjong.engine.rules.Topology
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class LayoutSpec(val tileCount: Int, val maxLayers: Int, val halfOffsets: Boolean)

private const val MAX_RETRIES = 20
private const val TILES_PER_LAYER_STEP = 8
private const val ASPECT = 0.65
private const val ROW_SHIFT_CHANCE = 0.25

/** Half-tile units per tile. */
private const val TILE = 2

/** How much each filled neighbour adds to the weight of a candidate cell. */
private const val NEIGHBOUR_WEIGHT = 2.0

/** A tile of the left half, in half-tile units from the mirror axis: [x] is its left edge and is at most -2. */
private data class Cell(val x: Int, val y: Int)

private val ORDER = compareBy<Cell>({ it.y }, { it.x })

private fun touches(a: Cell, b: Cell): Boolean {
    val dx = kotlin.math.abs(a.x - b.x)
    val dy = kotlin.math.abs(a.y - b.y)
    return (dx == 2 && dy < 2) || (dy == 2 && dx < 2)
}

private fun overlaps(a: Cell, b: Cell): Boolean = kotlin.math.abs(a.x - b.x) < 2 && kotlin.math.abs(a.y - b.y) < 2

/** Builds mirror-symmetric layouts where every raised tile rests on another (design §5.6). */
object ProceduralLayoutGenerator {
    fun generate(spec: LayoutSpec, rng: Pcg32): Layout {
        require(spec.tileCount >= 2 && spec.tileCount % 2 == 0) { "tile count must be even: ${spec.tileCount}" }
        // Forks are taken before the first attempt draws anything.
        val attempts = listOf(rng) + (1..MAX_RETRIES).map { rng.fork("layout-retry-$it") }
        return attempts.firstNotNullOf { attempt(spec, it) }
    }

    /** Tiles per layer, bottom first: each about half of the one below, all even. */
    internal fun layerSizes(tileCount: Int, maxLayers: Int): List<Int> {
        var possible = 0
        while ((TILES_PER_LAYER_STEP shl (possible + 1)) <= tileCount) possible++
        val layers = minOf(maxLayers, maxOf(1, possible))
        val weights = (1 shl layers) - 1
        val upper = (1 until layers).map { k -> tileCount * (1 shl (layers - 1 - k)) / weights / 2 * 2 }
        return listOf(tileCount - upper.sum()) + upper.filter { it > 0 }
    }

    /** A layout, or null if it is not valid or cannot be cleared. */
    private fun attempt(spec: LayoutSpec, rng: Pcg32): Layout? {
        val sizes = layerSizes(spec.tileCount, spec.maxLayers)
        val base = BaseLayer(sizes.first() / 2)
        base.grow(sizes.first() / 2, rng)

        val upper = mutableListOf<Set<Cell>>()
        var below: Set<Cell> = base.cells
        var shortfall = 0
        for (size in sizes.drop(1)) {
            val layer = upperLayer(below, size / 2, spec.halfOffsets, rng)
            shortfall += size / 2 - layer.size
            if (layer.isEmpty()) continue
            upper += layer
            below = layer
        }
        base.grow(shortfall, rng)

        val ground = if (spec.halfOffsets) shiftRows(base.cells, rng) else base.cells
        val layout = mirror(listOf(ground) + upper)
        return layout.takeIf { isUsable(it, rng.fork("check")) }
    }

    private fun isUsable(layout: Layout, rng: Pcg32): Boolean =
        LayoutValidation.check(layout, requireSupport = true) == null &&
            RemovalOrderBuilder(Topology(layout), RemovalWeights(distanceBias = 0.0, heightBias = 1.0))
                .build(rng) != null

    /** The bottom layer: a compact blob grown from the axis (Eden growth). */
    private class BaseLayer(halfCount: Int) {
        private val height = maxOf(1, sqrt(halfCount / ASPECT).roundToInt())
        private var width = (halfCount + height - 1) / height + 1
        val cells = linkedSetOf<Cell>()

        fun grow(count: Int, rng: Pcg32) {
            repeat(count) {
                if (cells.isEmpty()) {
                    cells += Cell(-TILE, height / TILE * TILE)
                } else {
                    var frontier = frontier()
                    while (frontier.isEmpty()) {
                        // The target rectangle is full: widen it away from the axis.
                        width++
                        frontier = frontier()
                    }
                    cells += pickCompact(frontier, cells, rng)
                }
            }
        }

        private fun frontier(): List<Cell> = cells
            .flatMap { listOf(Cell(it.x - 2, it.y), Cell(it.x + 2, it.y), Cell(it.x, it.y - 2), Cell(it.x, it.y + 2)) }
            .filter { it.x in -TILE * width..-TILE && it.y in 0 until TILE * height && it !in cells }
            .distinct()
            .sortedWith(ORDER)
    }

    /** Picks a cell, favouring those with more filled neighbours, which gives compact shapes. */
    private fun pickCompact(candidates: List<Cell>, filled: Collection<Cell>, rng: Pcg32): Cell {
        val weights = DoubleArray(candidates.size) { i ->
            1.0 + NEIGHBOUR_WEIGHT * filled.count { touches(candidates[i], it) }
        }
        return candidates[rng.nextWeighted(weights)]
    }

    /** Up to [count] tiles resting on [below], grown from the candidate nearest its centre. */
    private fun upperLayer(below: Set<Cell>, count: Int, halfOffsets: Boolean, rng: Pcg32): Set<Cell> {
        val peaks = if (halfOffsets) {
            below.filter { c ->
                listOf(Cell(c.x + 2, c.y), Cell(c.x, c.y + 2), Cell(c.x + 2, c.y + 2)).all { it in below }
            }.map { Cell(it.x + 1, it.y + 1) }
        } else {
            emptyList()
        }
        var open = (below + peaks).distinct().sortedWith(ORDER)
        val chosen = linkedSetOf<Cell>()
        while (chosen.size < count && open.isNotEmpty()) {
            val frontier = open.filter { candidate -> chosen.any { touches(candidate, it) } }
            val next = if (frontier.isEmpty()) nearestCentre(open, below) else pickCompact(frontier, chosen, rng)
            chosen += next
            open = open.filterNot { overlaps(it, next) }
        }
        return chosen
    }

    private fun nearestCentre(candidates: List<Cell>, below: Set<Cell>): Cell {
        // Coordinates are scaled by the number of cells to stay in integers.
        val sumX = below.sumOf { it.x.toLong() }
        val sumY = below.sumOf { it.y.toLong() }
        return candidates.minBy {
            val dx = it.x.toLong() * below.size - sumX
            val dy = it.y.toLong() * below.size - sumY
            dx * dx + dy * dy
        }
    }

    /** Moves some rows of the ground layer half a tile away from the axis. */
    private fun shiftRows(cells: Set<Cell>, rng: Pcg32): Set<Cell> {
        val shifted = cells.map { it.y }.distinct().sorted().filter { rng.nextDouble() < ROW_SHIFT_CHANCE }.toSet()
        return cells.map { if (it.y in shifted) Cell(it.x - 1, it.y) else it }.toSet()
    }

    /** Both halves, moved so that the smallest x and y are 0, in layer, row and column order. */
    private fun mirror(layers: List<Set<Cell>>): Layout {
        val positions = layers.flatMapIndexed { z, cells ->
            cells.flatMap { listOf(Position(it.x, it.y, z), Position(-it.x - 2, it.y, z)) }
        }
        val minX = positions.minOf { it.x }
        val minY = positions.minOf { it.y }
        return Layout(
            positions
                .map { Position(it.x - minX, it.y - minY, it.z) }
                .sortedWith(compareBy({ it.z }, { it.y }, { it.x }))
        )
    }
}
