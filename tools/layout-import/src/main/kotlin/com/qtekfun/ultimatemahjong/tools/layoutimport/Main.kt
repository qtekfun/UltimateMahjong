// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.tools.layoutimport

import java.io.File
import kotlin.system.exitProcess

private const val USAGE = "usage: --source <kmahjongg checkout> --revision <commit> [--out <directory>]"
private const val DEFAULT_OUT = "app/src/main/assets/layouts/classic"

fun main(args: Array<String>) {
    val options = args.toList().chunked(2).filter { it.size == 2 }.associate { it[0] to it[1] }
    val source = options["--source"]
    val revision = options["--revision"]
    if (source == null || revision == null) {
        System.err.println(USAGE)
        exitProcess(2)
    }
    val report = importLayouts(File(source, "layouts"))
    writeAssets(report, revision, File(options["--out"] ?: DEFAULT_OUT))
    println("imported ${report.imported.size} layouts, skipped ${report.skipped.size}")
    report.skipped.forEach { (file, reason) -> println("  $file: $reason") }
}
