package com.avero.atomicreminder.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class FocusClockTest {
    @Test
    fun remainingSecondsRoundsUpPartialSeconds() {
        assertEquals(2, FocusClock.remainingSeconds(endAtMillis = 1_500L, nowMillis = 0L))
        assertEquals(1, FocusClock.remainingSeconds(endAtMillis = 1_000L, nowMillis = 0L))
        assertEquals(0, FocusClock.remainingSeconds(endAtMillis = 1_000L, nowMillis = 1_000L))
        assertEquals(0, FocusClock.remainingSeconds(endAtMillis = 500L, nowMillis = 1_000L))
    }

    @Test
    fun restoreUsesWallClockWhenRunning() {
        val remaining = FocusClock.restoredRemaining(
            running = true,
            storedRemainingSeconds = 1_500,
            endAtMillis = 10_000L,
            nowMillis = 4_000L,
        )
        assertEquals(6, remaining)
    }

    @Test
    fun restoreKeepsPausedRemaining() {
        val remaining = FocusClock.restoredRemaining(
            running = false,
            storedRemainingSeconds = 42,
            endAtMillis = 10_000L,
            nowMillis = 9_000L,
        )
        assertEquals(42, remaining)
    }

    @Test
    fun endAtAddsWholeSeconds() {
        assertEquals(6_000L, FocusClock.endAtMillis(nowMillis = 1_000L, remainingSeconds = 5))
    }
}
