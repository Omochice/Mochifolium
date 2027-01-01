package io.github.omochice.mochifolium.reader

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DebouncedSaverTest {
    private val saved = mutableListOf<Int>()

    @Test
    fun `rapid updates are saved once with the latest value after the delay`() = runTest {
        val saver = DebouncedSaver<Int>(this, delayMillis = 500) { saved += it }

        saver.update(1)
        advanceTimeBy(100)
        saver.update(2)
        advanceTimeBy(100)
        saver.update(3)
        advanceTimeBy(501)

        assertEquals(listOf(3), saved)
    }

    @Test
    fun `nothing is saved before the delay elapses`() = runTest {
        val saver = DebouncedSaver<Int>(this, delayMillis = 500) { saved += it }

        saver.update(1)
        advanceTimeBy(499)

        assertEquals(emptyList<Int>(), saved)
    }

    @Test
    fun `flush saves the pending value without waiting`() = runTest {
        val saver = DebouncedSaver<Int>(this, delayMillis = 500) { saved += it }

        saver.update(1)
        saver.flush()
        runCurrent()
        advanceTimeBy(1_000)

        assertEquals(listOf(1), saved)
    }

    @Test
    fun `flush without a pending value saves nothing`() = runTest {
        val saver = DebouncedSaver<Int>(this, delayMillis = 500) { saved += it }

        saver.update(1)
        advanceTimeBy(501)
        saver.flush()
        runCurrent()

        assertEquals(listOf(1), saved)
    }
}
