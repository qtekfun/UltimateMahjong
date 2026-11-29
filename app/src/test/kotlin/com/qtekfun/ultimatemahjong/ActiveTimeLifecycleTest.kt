// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong

import android.os.Looper
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import com.qtekfun.ultimatemahjong.engine.model.Face
import com.qtekfun.ultimatemahjong.ui.game.rowOf
import java.time.Duration
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowSystemClock

// covers R-AA-3
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w400dp-h800dp-xhdpi")
class ActiveTimeLifecycleTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val autosave get() = (RuntimeEnvironment.getApplication() as UltimateMahjongApp).container.autosave

    /** Reads after the pending writes. Blocking here would deadlock, since they need the main thread. */
    private fun savedMillis(): Long {
        var millis: Long? = null
        MainScope().launch { millis = autosave.load()?.activeMs }
        // The database answers on its own thread, and the answer comes back through the main looper.
        val deadline = System.nanoTime() + Duration.ofSeconds(30).toNanos()
        while (millis == null && System.nanoTime() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(10)
        }
        return checkNotNull(millis) { "No saved game" }
    }

    @Test
    fun onlyTheTimeInTheForegroundCounts() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        compose.waitUntil(timeoutMillis = 30_000) {
            compose.onAllNodesWithText("Free mode").fetchSemanticsNodes().isNotEmpty()
        }
        scenario.onActivity { it.game.play(rowOf(Face.B1, Face.D1, Face.D1, Face.B1)) }
        // The game screen opens; time counts from then on.
        compose.waitForIdle()

        ShadowSystemClock.advanceBy(Duration.ofSeconds(10))
        scenario.moveToState(Lifecycle.State.STARTED)
        assertTrue(savedMillis() >= 10_000)
        ShadowSystemClock.advanceBy(Duration.ofHours(1))
        scenario.moveToState(Lifecycle.State.RESUMED)
        ShadowSystemClock.advanceBy(Duration.ofSeconds(5))
        scenario.moveToState(Lifecycle.State.STARTED)

        // The hour in the background is not counted.
        assertTrue(savedMillis() in 15_000L..60_000L)
        scenario.close()
    }
}
