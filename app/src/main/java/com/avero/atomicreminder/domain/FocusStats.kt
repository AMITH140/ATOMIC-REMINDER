package com.avero.atomicreminder.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class FocusSummary(
    val totalMinutes: Int,
    val completedSessions: Int,
    val minutesToday: Int,
    val sessionsToday: Int,
)

object FocusStats {
    fun summarize(
        sessions: List<FocusSession>,
        today: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): FocusSummary {
        val completed = sessions.filter { it.completed && it.actualSeconds > 0 }
        val totalSeconds = completed.sumOf { it.actualSeconds }
        val todaySessions = completed.filter {
            Instant.ofEpochMilli(it.endedAtMillis).atZone(zoneId).toLocalDate() == today
        }
        return FocusSummary(
            totalMinutes = totalSeconds / 60,
            completedSessions = completed.size,
            minutesToday = todaySessions.sumOf { it.actualSeconds } / 60,
            sessionsToday = todaySessions.size,
        )
    }

    fun plannedSeconds(mode: FocusMode, customFocusMinutes: Int): Int = when (mode) {
        FocusMode.POMODORO -> 25 * 60
        FocusMode.DEEP_WORK -> 50 * 60
        FocusMode.CUSTOM -> customFocusMinutes.coerceIn(5, 120) * 60
    }

    fun breakSeconds(mode: FocusMode, customBreakMinutes: Int): Int = when (mode) {
        FocusMode.POMODORO -> 5 * 60
        FocusMode.DEEP_WORK -> 10 * 60
        FocusMode.CUSTOM -> customBreakMinutes.coerceIn(1, 45) * 60
    }
}
