// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.format

import com.qtekfun.ultimatemahjong.engine.model.Board
import java.security.MessageDigest
import kotlinx.serialization.Serializable

private const val ID_LENGTH = 16
private const val SEED_PREFIX = "0x"
private const val HEX = 16

@Serializable
data class AppInfo(val name: String, val version: String)

/** Where a level came from (design §7.1). Non-generator origins leave the generator fields out. */
@Serializable
data class LevelOrigin(
    /** "generator", "imported" or "custom". */
    val type: String,
    val generatorVersion: Int? = null,
    /** Hexadecimal, because 64-bit numbers do not survive every JSON tool. See [formatSeed]. */
    val seed: String? = null,
    val difficulty: Int? = null,
    val mode: String? = null,
    val pathLevel: Int? = null,
    /** "procedural", "classic:<id>" or "custom:<id>". */
    val layout: String? = null
)

/** Informative only; ignored on import. */
@Serializable
data class LevelMetrics(val tileCount: Int, val layers: Int, val score: Double? = null, val successRate: Double? = null)

/** Parallel arrays: `positions[i]` holds the tile `tiles[i]`. */
@Serializable
data class BoardData(val positions: List<List<Int>>, val tiles: List<String>) {
    companion object {
        fun of(board: Board) = BoardData(board.layout.positions.toTriples(), board.faces.map { it.id })
    }
}

/** A single level file (design §7.1). */
@Serializable
data class LevelDocument(
    val format: String,
    val formatVersion: Int,
    val id: String = "",
    val name: String? = null,
    val createdAt: String? = null,
    val app: AppInfo? = null,
    val origin: LevelOrigin? = null,
    val metrics: LevelMetrics? = null,
    val board: BoardData,
    /** Only in backups: whether an imported level was proven solvable (design §7.3 step 5). */
    val verified: Boolean? = null
) {
    companion object {
        const val FORMAT = "ultimatemahjong-level"
        const val VERSION = 1
    }
}

/** A level pack file (design §7.2). */
@Serializable
data class PackDocument(
    val format: String,
    val formatVersion: Int,
    val name: String? = null,
    val createdAt: String? = null,
    val app: AppInfo? = null,
    val levels: List<LevelDocument>
) {
    companion object {
        const val FORMAT = "ultimatemahjong-pack"
        const val VERSION = 1
        const val MAX_EXPORT_LEVELS = 500
        const val MAX_IMPORT_LEVELS = 2000
    }
}

/**
 * The canonical id of a board (design §7.1): it depends only on which face lies where, not on the order of the tiles.
 * Positions are unique, so sorting by them alone gives the order of `(z, y, x, face)`.
 */
fun levelId(board: Board): String {
    val canonical = board.layout.positions.indices
        .sortedWith(
            compareBy(
                { board.layout.positions[it].z },
                { board.layout.positions[it].y },
                { board.layout.positions[it].x }
            )
        )
        .joinToString("") {
            val position = board.layout.positions[it]
            "${position.z},${position.y},${position.x},${board.faces[it].id};"
        }
    val digest = MessageDigest.getInstance("SHA-256").digest(canonical.encodeToByteArray())
    return digest.joinToString("") { "%02x".format(it) }.take(ID_LENGTH)
}

fun formatSeed(seed: Long): String = SEED_PREFIX + java.lang.Long.toHexString(seed).padStart(HEX, '0')

fun parseSeed(text: String): Long? = text.takeIf { it.startsWith(SEED_PREFIX) }
    ?.removePrefix(SEED_PREFIX)
    ?.takeIf { digits -> digits.length in 1..HEX && digits.all { it.digitToIntOrNull(HEX) != null } }
    ?.let { java.lang.Long.parseUnsignedLong(it, HEX) }
