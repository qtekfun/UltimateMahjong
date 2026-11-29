// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.about

/** A licence whose full text is bundled with the app, under `assets/licenses/`. Licence names are not translated. */
enum class Licence(val title: String, val asset: String) {
    Gpl3("GPL-3.0-or-later", "GPL-3.0.txt"),
    Apache2("Apache-2.0", "Apache-2.0.txt"),
    Bsd3Protobuf("BSD-3-Clause", "BSD-3-Clause-protobuf.txt"),
    Ofl("SIL OFL 1.1", "OFL.txt")
}

/** Software of others that is part of the app. */
internal data class Library(val name: String, val by: String, val licence: Licence)

/**
 * Everything on the release runtime classpath, grouped by publisher. Written by hand: look at
 * `./gradlew :app:dependencies --configuration releaseRuntimeClasspath` when a dependency is added. The Jetpack entry,
 * named after its string resource, is listed apart.
 */
internal val LIBRARIES = listOf(
    Library("Kotlin standard library, annotations", "JetBrains", Licence.Apache2),
    Library("kotlinx.coroutines, kotlinx.serialization, atomicfu", "JetBrains", Licence.Apache2),
    Library("Okio", "Square", Licence.Apache2),
    Library("Protocol Buffers (inside DataStore)", "Google", Licence.Bsd3Protobuf),
    Library("Guava ListenableFuture", "Google", Licence.Apache2),
    Library("JSpecify", "The JSpecify Authors", Licence.Apache2)
)

private val NEW_ITEM = Regex("""^(\*|\d+\.|\d+\)|[a-z]\))\s.*""")

/**
 * The paragraphs of a licence text, without its hard line breaks, so that it wraps to the width of the screen. A blank
 * line or the start of a list item begins a new one.
 */
internal fun paragraphs(text: String): List<String> {
    val result = mutableListOf<String>()
    val current = mutableListOf<String>()

    fun close() {
        if (current.isNotEmpty()) result += current.joinToString(" ")
        current.clear()
    }

    text.lineSequence().map { it.trim() }.forEach { line ->
        if (line.isEmpty() || NEW_ITEM.matches(line)) close()
        if (line.isNotEmpty()) current += line
    }
    close()
    return result
}
