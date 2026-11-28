// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.tools.bench

import java.io.File
import kotlin.system.exitProcess

private const val USAGE = "usage: --from <d> --to <d> --samples <n> [--out <directory>]"
private const val DEFAULT_OUT = "build/bench"

fun main(args: Array<String>) {
    val options = args.toList().chunked(2).filter { it.size == 2 }.associate { it[0] to it[1] }
    val from = options["--from"]?.toIntOrNull()
    val to = options["--to"]?.toIntOrNull()
    val samples = options["--samples"]?.toIntOrNull()
    val valid = from != null && from >= 1 && to != null && to >= from && samples != null && samples >= 1
    if (!valid) {
        System.err.println(USAGE)
        exitProcess(2)
    }
    warmUp()
    val levels =
        measureLevels(requireNotNull(from)..requireNotNull(to), requireNotNull(samples)) {
            println("difficulty $it measured")
        }
    val solver = measureSolver()
    val summaries = summarise(levels)
    val regressions = regressions(summaries)

    val out = File(options["--out"] ?: DEFAULT_OUT).apply { mkdirs() }
    File(out, "report.csv").writeText(csv(levels))
    File(out, "report.md").writeText(markdown(summaries, levels, solver, regressions))
    println("report written to ${out.path}")
    if (regressions.isNotEmpty()) {
        System.err.println("hardness is not monotonic: ${regressions.joinToString()}")
        exitProcess(1)
    }
}
