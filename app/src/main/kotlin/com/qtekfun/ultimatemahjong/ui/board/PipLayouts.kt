// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

@file:Suppress("MagicNumber")

package com.qtekfun.ultimatemahjong.ui.board

/** Which colour of the theme a mark uses. */
internal enum class Ink { Blue, Green, Red }

/** A dot or a bamboo stick, centred at [x], [y] in a unit square stretched over the face. */
internal data class Pip(val x: Float, val y: Float, val ink: Ink)

private fun pip(x: Double, y: Double, ink: Ink) = Pip(x.toFloat(), y.toFloat(), ink)

private fun rows(xs: List<Double>, ys: List<Double>, ink: (row: Int) -> Ink) =
    ys.flatMapIndexed { row, y -> xs.map { pip(it, y, ink(row)) } }

/** The traditional arrangements of the dot tiles, D1 to D9. */
internal fun dotPips(rank: Int): List<Pip> = when (rank) {
    1 -> listOf(pip(0.5, 0.5, Ink.Red))

    2 -> listOf(pip(0.5, 0.27, Ink.Green), pip(0.5, 0.73, Ink.Blue))

    3 -> listOf(pip(0.22, 0.2, Ink.Blue), pip(0.5, 0.5, Ink.Red), pip(0.78, 0.8, Ink.Green))

    4 -> corners()

    5 -> corners() + pip(0.5, 0.5, Ink.Red)

    6 -> rows(listOf(0.28, 0.72), listOf(0.18)) { Ink.Green } +
        rows(listOf(0.28, 0.72), listOf(0.56, 0.82)) { Ink.Red }

    7 -> listOf(pip(0.2, 0.12, Ink.Green), pip(0.5, 0.23, Ink.Green), pip(0.8, 0.34, Ink.Green)) +
        rows(listOf(0.3, 0.7), listOf(0.62, 0.85)) { Ink.Red }

    8 -> rows(listOf(0.3, 0.7), listOf(0.13, 0.37, 0.63, 0.87)) { Ink.Blue }

    9 -> rows(listOf(0.18, 0.5, 0.82), listOf(0.17, 0.5, 0.83)) { listOf(Ink.Blue, Ink.Red, Ink.Green)[it] }

    else -> error("no dot tile of rank $rank")
}

private fun corners() = listOf(
    pip(0.28, 0.27, Ink.Blue),
    pip(0.72, 0.27, Ink.Green),
    pip(0.28, 0.73, Ink.Green),
    pip(0.72, 0.73, Ink.Blue)
)

/** Stick positions of the bamboo tiles B2 to B9; B1 has its own drawing. */
internal fun bambooPips(rank: Int): List<Pip> = when (rank) {
    2 -> listOf(pip(0.5, 0.27, Ink.Green), pip(0.5, 0.73, Ink.Blue))

    3 -> listOf(pip(0.5, 0.27, Ink.Blue), pip(0.28, 0.73, Ink.Green), pip(0.72, 0.73, Ink.Green))

    4 -> rows(listOf(0.28, 0.72), listOf(0.27, 0.73)) { listOf(Ink.Blue, Ink.Green)[it] }

    5 -> rows(listOf(0.2, 0.8), listOf(0.27, 0.73)) { listOf(Ink.Blue, Ink.Green)[it] } + pip(0.5, 0.5, Ink.Red)

    6 -> rows(listOf(0.2, 0.5, 0.8), listOf(0.27, 0.73)) { listOf(Ink.Green, Ink.Blue)[it] }

    7 -> listOf(pip(0.5, 0.17, Ink.Red)) +
        rows(listOf(0.2, 0.5, 0.8), listOf(0.5, 0.83)) { listOf(Ink.Green, Ink.Blue)[it] }

    8 -> rows(listOf(0.13, 0.38, 0.62, 0.87), listOf(0.27, 0.73)) { listOf(Ink.Green, Ink.Blue)[it] }

    9 -> rows(listOf(0.2, 0.8), listOf(0.17, 0.5, 0.83)) { Ink.Green } +
        rows(listOf(0.5), listOf(0.17, 0.5, 0.83)) { Ink.Red }

    else -> error("no stick arrangement for rank $rank")
}

/** Radius of a dot as a fraction of the face width. */
internal fun dotRadius(rank: Int): Float = when (rank) {
    1 -> 0.42f
    2 -> 0.22f
    3, 4 -> 0.2f
    5, 6 -> 0.18f
    7 -> 0.14f
    8 -> 0.135f
    else -> 0.155f
}

/** Width of a bamboo stick as a fraction of the face width. */
internal fun stickWidth(rank: Int): Float = when (rank) {
    2, 3 -> 0.2f
    4, 5 -> 0.18f
    8 -> 0.13f
    else -> 0.16f
}

/** Height of a bamboo stick as a fraction of the face height. */
internal fun stickHeight(rank: Int): Float = if (rank == 7 || rank == 9) 0.29f else 0.41f
