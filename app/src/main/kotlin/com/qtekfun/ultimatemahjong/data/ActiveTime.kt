// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.data

/**
 * The active time of one game (design §9.4). It runs only while the screen is resumed and a game is in play. [now] must
 * be a monotonic clock in milliseconds that ignores changes to the date and time.
 */
class ActiveTime(private val now: () -> Long) {
    private var banked = 0L
    private var since: Long? = null

    /** Whether the app's screen is resumed. */
    var screenResumed = false
        set(value) {
            field = value
            update()
        }

    /** Whether an unsolved game is open. */
    var inPlay = false
        set(value) {
            field = value
            update()
        }

    val millis: Long get() = banked + (since?.let { now() - it } ?: 0L)

    /** Starts counting again from [from], for a new, restarted or restored game. */
    fun reset(from: Long = 0) {
        banked = from
        since = since?.let { now() }
    }

    private fun update() {
        val run = screenResumed && inPlay
        if (run == (since != null)) return
        if (run) {
            since = now()
        } else {
            banked = millis
            since = null
        }
    }
}
