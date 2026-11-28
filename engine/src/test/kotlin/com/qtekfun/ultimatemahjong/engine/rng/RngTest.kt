// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.engine.rng

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.doubles.shouldBeGreaterThanOrEqual
import io.kotest.matchers.doubles.shouldBeLessThan
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.junit.jupiter.api.Test

class RngTest {
    private fun Pcg32.take(n: Int) = List(n) { nextInt() }

    @Test
    fun `SplitMix64 matches published vectors`() {
        val zero = SplitMix64(0)
        List(3) { zero.next().toULong() } shouldBe
            listOf(0xe220a8397b1dcdafuL, 0x6e789e6aa1b965f4uL, 0x06c45d188009454fuL)

        val other = SplitMix64(1234567)
        List(5) { other.next().toULong() } shouldBe listOf(
            6457827717110365317uL,
            3203168211198807973uL,
            9817491932198370423uL,
            4593380528125082431uL,
            16408922859458223821uL
        )
    }

    @Test
    fun `PCG32 matches the reference demo vectors`() {
        Pcg32(seed = 42, sequence = 54).take(6).map { it.toUInt() } shouldBe
            listOf(0xa15c02b7u, 0x7b47f409u, 0xba1d3330u, 0x83d2f293u, 0xbfa4784bu, 0xcbed606eu)
        Pcg32(seed = 42).take(6) shouldBe Pcg32(seed = 42, sequence = 54).take(6)
    }

    @Test
    fun `FNV-1a matches published vectors`() {
        fnv1a64("").toULong() shouldBe 0xcbf29ce484222325uL
        fnv1a64("a").toULong() shouldBe 0xaf63dc4c8601ec8cuL
        fnv1a64("foobar").toULong() shouldBe 0x85944171f73967e8uL
    }

    @Test
    fun `bounded values stay in range and are uniform`() {
        val rng = Pcg32(1)
        val counts = IntArray(6)
        repeat(60_000) { counts[rng.nextInt(6)]++ }

        counts.forEach { it shouldBeInRange 9_500..10_500 }
        shouldThrow<IllegalArgumentException> { rng.nextInt(0) }
    }

    @Test
    fun `a bound that is not a divisor of 2 to the 32 has no bias`() {
        // With a plain modulo, values below 2^32 - bound would be twice as likely.
        val bound = 3 shl 29
        val rng = Pcg32(2)
        val low = (0 until 30_000).count { rng.nextInt(bound) < (1 shl 30) }

        low shouldBeInRange 19_500..20_500
    }

    @Test
    fun `doubles are in the unit interval`() {
        val rng = Pcg32(3)
        repeat(10_000) {
            val value = rng.nextDouble()
            value shouldBeGreaterThanOrEqual 0.0
            value shouldBeLessThan 1.0
        }
    }

    @Test
    fun `weighted choice follows the weights`() {
        val rng = Pcg32(4)
        val counts = IntArray(4)
        repeat(40_000) { counts[rng.nextWeighted(doubleArrayOf(1.0, 0.0, 3.0, 100.0), count = 3)]++ }

        counts[0] shouldBeInRange 9_500..10_500
        counts[1] shouldBe 0
        counts[2] shouldBeInRange 29_500..30_500
        counts[3] shouldBe 0
    }

    @Test
    fun `weighted choice rejects invalid weights`() {
        val rng = Pcg32(5)
        listOf(
            doubleArrayOf(),
            doubleArrayOf(0.0, 0.0),
            doubleArrayOf(-1.0, 2.0),
            doubleArrayOf(Double.NaN),
            doubleArrayOf(Double.POSITIVE_INFINITY),
            doubleArrayOf(Double.MAX_VALUE, Double.MAX_VALUE)
        ).forEach { shouldThrow<IllegalArgumentException> { rng.nextWeighted(it) } }
        shouldThrow<IllegalArgumentException> { rng.nextWeighted(doubleArrayOf(1.0), count = 2) }
    }

    @Test
    fun `forks are repeatable, differ by label and do not advance the parent`() {
        val parent = Pcg32(6)
        val untouched = Pcg32(6)
        val layout = parent.fork("layout").take(4)

        parent.fork("layout").take(4) shouldBe layout
        parent.fork("faces").take(4) shouldNotBe layout
        parent.take(4) shouldBe untouched.take(4)
        // A fork depends on how far the parent has advanced.
        parent.fork("layout").take(4) shouldNotBe layout
    }

    @Test
    fun `the derived stream is pinned`() {
        // Values computed independently from the definition; a change here changes every generated level.
        Pcg32(7).fork("layout").take(4).map { it.toUInt() } shouldBe
            listOf(0xc8e30880u, 0xfe1c4c34u, 0xb0b661c3u, 0x4ead4cc8u)
    }
}
