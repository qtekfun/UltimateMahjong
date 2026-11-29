// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.free

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import com.qtekfun.ultimatemahjong.data.CUSTOM_PREFIX
import com.qtekfun.ultimatemahjong.data.NewGame
import com.qtekfun.ultimatemahjong.engine.format.LevelOrigin
import com.qtekfun.ultimatemahjong.engine.format.parseSeed

private const val DEFAULT_DIFFICULTY = 5
private const val CLASSIC_PREFIX = "classic:"

/**
 * What the player has chosen on the free mode setup (R-MODE-4), with the fields as typed. A null [layoutId] is a
 * procedural layout.
 */
data class FreeSetup(
    val difficultyText: String = "$DEFAULT_DIFFICULTY",
    val layoutId: String? = null,
    val randomSeed: Boolean = true,
    val seedText: String = "",
    /** Whether the difficulty is still the suggested one: the player has not chosen another. */
    val followsSuggestion: Boolean = true
) {
    /** Any whole number from 1 up, or null. */
    val difficulty: Int? get() = difficultyText.toIntOrNull()?.takeIf { it >= 1 }

    /** The typed seed, decimal or as written in level files ("0x…"), or null if it is neither. */
    val typedSeed: Long? get() = parseSeed(seedText.trim()) ?: seedText.trim().toLongOrNull()

    val complete: Boolean get() = difficulty != null && (randomSeed || typedSeed != null)

    /** These choices with [suggested] preselected, if the player has not chosen a difficulty. */
    fun suggesting(suggested: Int?): FreeSetup =
        if (followsSuggestion && suggested != null) copy(difficultyText = "$suggested") else this

    /** The game of these choices, or null while they are incomplete. [newSeed] is asked only for a random seed. */
    fun toGame(newSeed: () -> Long, largeBoards: Boolean = false): NewGame? {
        val level = difficulty
        val seed = if (randomSeed) null else typedSeed
        return if (level == null || !complete) {
            null
        } else {
            NewGame(level, seed ?: newSeed(), layoutId, typedSeed = !randomSeed, largeBoards = largeBoards)
        }
    }

    companion object {
        /** The choices that led to a free game, so that the setup can offer them again (R-END-3). */
        fun of(origin: LevelOrigin?, typed: Boolean): FreeSetup {
            val seed = origin?.seed?.let(::parseSeed).takeIf { typed }
            return FreeSetup(
                difficultyText = "${origin?.difficulty ?: DEFAULT_DIFFICULTY}",
                layoutId = layoutId(origin?.layout),
                randomSeed = seed == null,
                seedText = seed?.toString().orEmpty(),
                // The same parameters again (R-END-3), not whatever is suggested now.
                followsSuggestion = origin?.difficulty == null
            )
        }

        /** The layout of a game as the setup names it: custom ones keep their prefix, null is procedural. */
        private fun layoutId(layout: String?): String? = when {
            layout == null -> null
            layout.startsWith(CLASSIC_PREFIX) -> layout.removePrefix(CLASSIC_PREFIX)
            else -> layout.takeIf { it.startsWith(CUSTOM_PREFIX) }
        }

        val Saver: Saver<FreeSetup, Any> = listSaver(
            save = { listOf(it.difficultyText, it.layoutId, it.randomSeed, it.seedText, it.followsSuggestion) },
            restore = {
                FreeSetup(
                    difficultyText = it[0] as String,
                    layoutId = it[1] as String?,
                    randomSeed = it[2] as Boolean,
                    seedText = it[3] as String,
                    followsSuggestion = it[4] as Boolean
                )
            }
        )
    }
}
