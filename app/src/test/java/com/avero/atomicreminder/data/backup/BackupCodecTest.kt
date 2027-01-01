package com.avero.atomicreminder.data.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodecTest {
    @Test
    fun roundTripPreservesHabitsRemindersAndSessions() {
        val payload = sample()
        val decoded = BackupCodec.decode(BackupCodec.encode(payload))
        assertEquals(payload, decoded)
    }

    @Test
    fun malformedJsonIsRejected() {
        val result = runCatching { BackupCodec.decode("{not-json") }
        assertTrue(result.isFailure)
    }

    @Test
    fun emptyFileIsRejected() {
        val result = runCatching { BackupCodec.decode("   ") }
        assertTrue(result.isFailure)
    }

    @Test
    fun unknownKeysAreIgnored() {
        val raw = """
            {
              "version": 1,
              "exportedAtMillis": 10,
              "habits": [],
              "checkIns": [],
              "reminders": [],
              "focusSessions": [],
              "extra": true
            }
        """.trimIndent()
        val decoded = BackupCodec.decode(raw)
        assertEquals(1, decoded.version)
        assertEquals(10L, decoded.exportedAtMillis)
    }

    @Test
    fun unsupportedVersionIsRejected() {
        val raw = BackupCodec.encode(sample()).replace("\"version\": 1", "\"version\": 99")
        val result = runCatching { BackupCodec.decode(raw) }
        assertTrue(result.isFailure)
    }

    private fun sample() = BackupPayload(
        exportedAtMillis = 1_700_000_000_000L,
        habits = listOf(
            BackupHabit(
                id = 1,
                title = "Read",
                category = "Mind",
                daysMask = 127,
                reminderMinutes = 480,
                cueNote = "After coffee",
                createdEpochDay = 20_000,
            ),
        ),
        checkIns = listOf(BackupCheckIn(habitId = 1, epochDay = 20_001, completedAtMillis = 5)),
        reminders = listOf(
            BackupReminder(
                id = 2,
                title = "Stretch",
                category = "Health",
                priority = "NORMAL",
                dueAtMillis = 9,
                recurrence = "DAILY",
                daysMask = 127,
                completed = false,
                createdAtMillis = 1,
            ),
        ),
        focusSessions = listOf(
            BackupFocusSession(
                startedAtMillis = 1,
                endedAtMillis = 2,
                plannedSeconds = 1500,
                actualSeconds = 1500,
                mode = "POMODORO",
                completed = true,
            ),
        ),
    )
}
