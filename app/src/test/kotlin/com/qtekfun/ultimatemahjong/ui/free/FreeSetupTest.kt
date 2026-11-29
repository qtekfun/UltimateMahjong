// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.free

import com.qtekfun.ultimatemahjong.data.NewGame
import com.qtekfun.ultimatemahjong.data.origin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

// covers R-MODE-4 R-MODE-7 R-END-3
class FreeSetupTest {
    @Test
    fun theDefaultsAreAProceduralGameWithANewSeed() {
        assertEquals(NewGame(difficulty = 5, seed = 42), FreeSetup().toGame({ 42 }))
    }

    @Test
    fun thereIsNoUpperLimitOnTheDifficultyButItStartsAtOne() {
        assertEquals(123_456_789, FreeSetup(difficultyText = "123456789").difficulty)
        for (text in listOf("", "0", "x")) {
            val setup = FreeSetup(difficultyText = text)
            assertNull(text, setup.difficulty)
            assertFalse(text, setup.complete)
            assertNull(text, setup.toGame({ 1 }))
        }
    }

    @Test
    fun aTypedSeedMayBeDecimalOrHexadecimal() {
        fun seed(text: String) = FreeSetup(randomSeed = false, seedText = text).toGame({ error("not random") })

        assertEquals(NewGame(5, -7, typedSeed = true), seed(" -7 "))
        assertEquals(255L, seed("0xff")?.seed)
        assertNull(seed(""))
        assertNull(seed("seven"))
    }

    @Test
    fun theChosenLayoutAndLargeBoardsGoWithTheGame() {
        val game = FreeSetup(layoutId = "turtle").toGame({ 3 }, largeBoards = true)

        assertEquals(NewGame(5, 3, "turtle", largeBoards = true), game)
    }

    @Test
    fun theSetupOfAGameIsRebuiltFromIt() {
        val typed = NewGame(difficulty = 30, seed = -7, layoutId = "turtle", typedSeed = true)
        val random = NewGame(difficulty = 12, seed = 99)

        val first = FreeSetup("30", "turtle", randomSeed = false, "-7", followsSuggestion = false)
        assertEquals(first, FreeSetup.of(typed.origin(), true))
        val second = FreeSetup("12", followsSuggestion = false)
        assertEquals(second, FreeSetup.of(random.origin(), false))
        assertEquals(FreeSetup(), FreeSetup.of(null, false))
    }

    @Test
    fun theSuggestionIsPreselectedUntilThePlayerChooses() {
        assertEquals("12", FreeSetup().suggesting(12).difficultyText)
        assertEquals("5", FreeSetup().suggesting(null).difficultyText)
        assertEquals("3", FreeSetup("3", followsSuggestion = false).suggesting(12).difficultyText)
    }
}
