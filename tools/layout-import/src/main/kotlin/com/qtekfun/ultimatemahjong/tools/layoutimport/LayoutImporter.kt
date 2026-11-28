// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.tools.layoutimport

import com.qtekfun.ultimatemahjong.engine.format.KmahjonggLayoutParser
import com.qtekfun.ultimatemahjong.engine.format.KmahjonggParseResult
import com.qtekfun.ultimatemahjong.engine.format.LayoutDocument
import com.qtekfun.ultimatemahjong.engine.format.LayoutJson
import com.qtekfun.ultimatemahjong.engine.format.toTriples
import com.qtekfun.ultimatemahjong.engine.generate.RemovalOrderBuilder
import com.qtekfun.ultimatemahjong.engine.generate.RemovalWeights
import com.qtekfun.ultimatemahjong.engine.layout.LayoutValidation
import com.qtekfun.ultimatemahjong.engine.model.Layout
import com.qtekfun.ultimatemahjong.engine.rng.Pcg32
import com.qtekfun.ultimatemahjong.engine.rng.fnv1a64
import com.qtekfun.ultimatemahjong.engine.rules.Topology
import java.io.File

private const val LICENSE = "GPL-2.0-or-later"
private const val PROJECT = "https://invent.kde.org/games/kmahjongg"

/** The author field of the `.desktop` files is a nickname for one contributor. */
private val AUTHOR_NAMES = mapOf("alchark" to "Alexey Charkov")

/** KMahjongg calls its turtle layout "Default"; design §7.5 and §10.1 call it Turtle. */
private val RENAMED = mapOf("default" to ("turtle" to mapOf("en" to "Turtle", "es" to "Tortuga")))

data class Imported(val document: LayoutDocument, val sourceFile: String, val author: String)

data class ImportReport(val imported: List<Imported>, val skipped: Map<String, String>)

/** Name and author from a `.desktop` file. Only these keys are read: the files also carry contact addresses. */
data class DesktopEntry(val names: Map<String, String>, val author: String) {
    companion object {
        fun parse(text: String): DesktopEntry {
            val values = text.lines()
                .filter { '=' in it }
                .associate { it.substringBefore('=').trim() to it.substringAfter('=').trim() }
            val english = requireNotNull(values["Name"]) { "missing Name" }
            val names = linkedMapOf("en" to english)
            values["Name[es]"]?.let { names["es"] = it }
            val author = values["Author"] ?: "KDE Games team"
            return DesktopEntry(names, AUTHOR_NAMES[author] ?: author)
        }
    }
}

/** Design §8.2: a layout must get a removal order at least once with the default weights. */
fun canBeDealt(layout: Layout, name: String): Boolean {
    val builder = RemovalOrderBuilder(Topology(layout), RemovalWeights(distanceBias = 0.0, heightBias = 1.0))
    return builder.build(Pcg32(fnv1a64(name))) != null
}

fun layoutId(fileName: String): String = fileName.lowercase().replace(Regex("[^a-z0-9_]+"), "-")

/** Reads every `.layout` file of [directory] with its `.desktop` file. Results are sorted by id. */
fun importLayouts(directory: File): ImportReport {
    val files = requireNotNull(directory.listFiles { file -> file.extension == "layout" }) {
        "not a directory: $directory"
    }
    val imported = mutableListOf<Imported>()
    val skipped = sortedMapOf<String, String>()
    for (file in files.sortedBy { it.name }) {
        val stem = file.nameWithoutExtension
        val desktop = File(directory, "$stem.desktop")
        val result = KmahjonggLayoutParser.parse(correct(stem, file.readText()))
        when {
            !desktop.isFile -> skipped[file.name] = "no .desktop file"

            result !is KmahjonggParseResult.Success -> skipped[file.name] = result.toString()

            else -> {
                // Imported layouts may have floating tiles, so support is not required (design §5.5).
                val problem = LayoutValidation.check(Layout(result.positions), requireSupport = false)
                if (problem != null) {
                    skipped[file.name] = problem.toString()
                } else if (!canBeDealt(Layout(result.positions), stem)) {
                    skipped[file.name] = "no removal order found"
                } else {
                    imported += toImported(file.name, stem, DesktopEntry.parse(desktop.readText()), result)
                }
            }
        }
    }
    val ids = imported.map { it.document.id }
    check(ids.size == ids.toSet().size) { "duplicate layout ids" }
    return ImportReport(imported.sortedBy { it.document.id }, skipped)
}

private fun toImported(
    fileName: String,
    stem: String,
    desktop: DesktopEntry,
    result: KmahjonggParseResult.Success
): Imported {
    val renamed = RENAMED[stem]
    val document = LayoutDocument(
        format = LayoutDocument.FORMAT,
        formatVersion = LayoutDocument.VERSION,
        id = renamed?.first ?: layoutId(stem),
        name = renamed?.second ?: desktop.names,
        source = "KMahjongg $fileName",
        license = LICENSE,
        attribution = "${desktop.author}, KMahjongg ($PROJECT)",
        positions = result.positions.toTriples()
    )
    return Imported(document, fileName, desktop.author)
}

/** Replaces the contents of [directory] with one JSON file per layout and NOTICE.md. */
fun writeAssets(report: ImportReport, revision: String, directory: File) {
    directory.mkdirs()
    directory.listFiles { file -> file.extension == "json" }.orEmpty().forEach { it.delete() }
    report.imported.forEach {
        File(directory, "${it.document.id}.json").writeText(LayoutJson.encode(it.document))
    }
    File(directory, "NOTICE.md").writeText(notice(report, revision))
}

private fun notice(report: ImportReport, revision: String): String = buildString {
    appendLine("# Classic layouts")
    appendLine()
    appendLine("Converted from KMahjongg (<$PROJECT>, revision `$revision`, folder `layouts/`) by")
    appendLine("`tools/layout-import`. The layout files carry no licence header of their own; they are used under the")
    appendLine("licence of the KMahjongg project, $LICENSE. Copyright belongs to their authors, credited below.")
    appendLine()
    val corrected = KNOWN_CORRECTIONS.map { "`${it.file}.layout`" }.distinct().joinToString(" and ")
    appendLine("Modified: quarter-mark typos were corrected in $corrected. Positions are otherwise unchanged.")
    appendLine("`default.layout` is named Turtle.")
    appendLine()
    appendLine("| Layout | Source file | Credited author | Licence |")
    appendLine("|---|---|---|---|")
    report.imported.forEach {
        appendLine("| `${it.document.id}` | `${it.sourceFile}` | ${it.author} | $LICENSE |")
    }
}
