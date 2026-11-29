// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.data

import org.junit.Assert.assertEquals
import org.junit.Test

// covers R-AA-3
class ActiveTimeTest {
    private var now = 1_000L
    private val time = ActiveTime { now }

    private fun pass(millis: Long) {
        now += millis
    }

    @Test
    fun itRunsOnlyWithTheScreenResumedAndAGameInPlay() {
        pass(10)
        time.screenResumed = true
        pass(20)
        assertEquals(0, time.millis)

        time.inPlay = true
        pass(30)
        assertEquals(30, time.millis)

        time.screenResumed = false
        pass(40)
        assertEquals(30, time.millis)

        time.screenResumed = true
        pass(5)
        time.inPlay = false
        pass(50)
        assertEquals(35, time.millis)
    }

    @Test
    fun repeatingASignalChangesNothing() {
        time.screenResumed = true
        time.inPlay = true
        pass(10)
        time.inPlay = true
        time.screenResumed = true
        pass(10)

        assertEquals(20, time.millis)
    }

    @Test
    fun resetStartsFromTheGivenTime() {
        time.reset(500)
        assertEquals(500, time.millis)

        time.screenResumed = true
        time.inPlay = true
        pass(10)
        time.reset()
        pass(7)

        assertEquals(7, time.millis)
    }
}
