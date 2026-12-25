package com.avero.atomicreminder.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset

class FocusStatsTest {
    private val zone = ZoneOffset.UTC
    private val today = LocalDate.of(2026, 3, 16)

    @Test
    fun summarizeCountsCompletedMinutesAndTodayTotals() {
        val sessions = listOf(
            session(today, 25 * 60, completed = true),
            session(today, 10 * 60, completed = true),
            session(today.minusDays(1), 50 * 60, completed = true),
            session(today, 25 * 60, completed = false),
        )
        val summary = FocusStats.summarize(sessions, today, zone)
        assertEquals(85, summary.totalMinutes)
        assertEquals(3, summary.completedSessions)
        assertEquals(35, summary.minutesToday)
        assertEquals(2, summary.sessionsToday)
    }

    @Test
    fun plannedDurationsMatchModes() {
        assertEquals(25 * 60, FocusStats.plannedSeconds(FocusMode.POMODORO, 40))
        assertEquals(50 * 60, FocusStats.plannedSeconds(FocusMode.DEEP_WORK, 40))
        assertEquals(40 * 60, FocusStats.plannedSeconds(FocusMode.CUSTOM, 40))
        assertEquals(5 * 60, FocusStats.breakSeconds(FocusMode.POMODORO, 8))
        assertEquals(10 * 60, FocusStats.breakSeconds(FocusMode.DEEP_WORK, 8))
    }

    private fun session(date: LocalDate, seconds: Int, completed: Boolean): FocusSession {
        val end = LocalDateTime.of(date, java.time.LocalTime.of(10, 0)).toInstant(zone).toEpochMilli()
        return FocusSession(
            startedAtMillis = end - seconds * 1000L,
            endedAtMillis = end,
            plannedSeconds = seconds,
            actualSeconds = seconds,
            mode = FocusMode.POMODORO,
            completed = completed,
        )
    }
}
