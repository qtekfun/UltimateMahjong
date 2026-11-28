// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.format

import com.qtekfun.ultimatemahjong.engine.model.Position

/** Result of parsing a KMahjongg `.layout` file. Line and column numbers start at 1. */
sealed interface KmahjonggParseResult {
    /** Positions sorted by layer, then row, then column. */
    data class Success(val positions: List<Position>) : KmahjonggParseResult

    sealed interface Failure : KmahjonggParseResult

    /** The first line is not a known format identifier. */
    data object UnknownFormat : Failure

    /** A `w`, `h` or `d` line without a number in the allowed range. */
    data class InvalidDimension(val line: Int) : Failure

    /** A version 1.1 file that lacks a `w`, `h` or `d` line. */
    data object MissingDimension : Failure

    /** The grid does not hold exactly width × height × depth characters. */
    data class WrongGridSize(val expected: Int, val actual: Int) : Failure

    /** The quarter at this place does not match the tile that starts above or left of it. */
    data class InconsistentQuarter(val line: Int, val column: Int, val expected: Char, val found: Char?) : Failure

    /** A `2`, `3` or `4` that belongs to no tile. */
    data class StrayQuarter(val line: Int, val column: Int, val found: Char) : Failure
}

/**
 * Strict parser for KMahjongg layout files, versions 1.0 and 1.1 (design §8.1). The input may come from a user file, so
 * every problem is reported as a value and grid sizes are bounded.
 */
object KmahjonggLayoutParser {
    private const val MAGIC_1_0 = "kmahjongg-layout-v1.0"
    private const val MAGIC_1_1 = "kmahjongg-layout-v1.1"
    private const val MAX_SIDE = 256
    private const val MAX_DEPTH = 16
    private const val DIMENSIONS = 3
    private const val TILE_START = '1'
    private const val QUARTERS = "1234"

    private data class Row(val line: Int, val text: String)

    private data class Size(val width: Int, val height: Int, val depth: Int) {
        val cells = width * height * depth
    }

    fun parse(text: String): KmahjonggParseResult {
        val lines = text.removePrefix("\uFEFF").lines().map { it.trimEnd() }
        val version = lines.first()
        if (version != MAGIC_1_0 && version != MAGIC_1_1) return KmahjonggParseResult.UnknownFormat
        return try {
            KmahjonggParseResult.Success(readTiles(readGrid(version, lines)))
        } catch (rejected: Rejected) {
            rejected.failure
        }
    }

    /** Stops parsing at the first problem; never leaves [parse]. */
    private class Rejected(val failure: KmahjonggParseResult.Failure) : RuntimeException()

    private fun reject(failure: KmahjonggParseResult.Failure): Nothing = throw Rejected(failure)

    private fun readGrid(version: String, lines: List<String>): Grid {
        val dimensions = mutableMapOf<Char, Int>()
        val rows = mutableListOf<Row>()
        lines.forEachIndexed { index, line ->
            val isContent = index > 0 && line.isNotEmpty() && !line.startsWith('#')
            if (isContent && version == MAGIC_1_1 && line.first() in "whd") {
                dimensions[line.first()] = readDimension(line, index + 1)
            } else if (isContent) {
                rows += Row(index + 1, line)
            }
        }

        val size = if (version == MAGIC_1_0) {
            Size(width = 32, height = 16, depth = 5)
        } else {
            if (dimensions.size < DIMENSIONS) reject(KmahjonggParseResult.MissingDimension)
            Size(dimensions.getValue('w'), dimensions.getValue('h'), dimensions.getValue('d'))
        }
        val actual = rows.sumOf { it.text.length }
        if (actual != size.cells) reject(KmahjonggParseResult.WrongGridSize(size.cells, actual))
        return Grid(size, rows)
    }

    private fun readDimension(line: String, number: Int): Int {
        val limit = if (line.first() == 'd') MAX_DEPTH else MAX_SIDE
        return line.drop(1).toIntOrNull()?.takeIf { it in 1..limit }
            ?: reject(KmahjonggParseResult.InvalidDimension(number))
    }

    /** Index order is layer, row, column, so the resulting positions are sorted that way. */
    private fun readTiles(grid: Grid): List<Position> {
        val claimed = BooleanArray(grid.size.cells)
        val positions = mutableListOf<Position>()
        for (index in claimed.indices) {
            val char = grid.cells[index]
            if (!claimed[index] && char in QUARTERS) {
                if (char != TILE_START) {
                    val (line, column) = grid.locate(index)
                    reject(KmahjonggParseResult.StrayQuarter(line, column, char))
                }
                positions += claimTile(grid, claimed, index)
            }
        }
        return positions
    }

    private fun claimTile(grid: Grid, claimed: BooleanArray, index: Int): Position {
        val size = grid.size
        val x = index % size.width
        val y = index / size.width % size.height
        claimed[index] = true
        for ((dx, dy, expected) in OTHER_QUARTERS) {
            val inside = x + dx < size.width && y + dy < size.height
            val other = index + dx + dy * size.width
            if (!inside || claimed[other] || grid.cells[other] != expected) {
                // Outside the grid there is no character to point at, so report the start of the tile.
                val (line, column) = grid.locate(if (inside) other else index)
                val found = if (inside) grid.cells[other] else null
                reject(KmahjonggParseResult.InconsistentQuarter(line, column, expected, found))
            }
            claimed[other] = true
        }
        return Position(x, y, index / (size.width * size.height))
    }

    private data class Quarter(val dx: Int, val dy: Int, val mark: Char)

    private val OTHER_QUARTERS = listOf(Quarter(1, 0, '2'), Quarter(0, 1, '4'), Quarter(1, 1, '3'))

    /** The concatenated grid, able to map an index back to its place in the file. */
    private class Grid(val size: Size, private val rows: List<Row>) {
        val cells: String = rows.joinToString("") { it.text }

        fun locate(index: Int): Pair<Int, Int> {
            var start = 0
            val row = rows.first { row ->
                val found = index < start + row.text.length
                if (!found) start += row.text.length
                found
            }
            return row.line to index - start + 1
        }
    }
}
