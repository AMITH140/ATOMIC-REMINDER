package com.avero.atomicreminder.domain

object FocusClock {
    fun remainingSeconds(endAtMillis: Long, nowMillis: Long): Int {
        if (endAtMillis <= 0L) return 0
        val remaining = endAtMillis - nowMillis
        if (remaining <= 0L) return 0
        return ((remaining + 999L) / 1000L).toInt()
    }

    fun endAtMillis(nowMillis: Long, remainingSeconds: Int): Long =
        nowMillis + remainingSeconds.coerceAtLeast(0) * 1000L

    fun restoredRemaining(
        running: Boolean,
        storedRemainingSeconds: Int,
        endAtMillis: Long,
        nowMillis: Long,
    ): Int {
        if (!running) return storedRemainingSeconds.coerceAtLeast(0)
        if (endAtMillis > 0L) return remainingSeconds(endAtMillis, nowMillis)
        return storedRemainingSeconds.coerceAtLeast(0)
    }
}
