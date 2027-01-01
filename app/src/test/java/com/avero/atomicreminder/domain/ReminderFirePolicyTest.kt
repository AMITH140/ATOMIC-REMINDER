package com.avero.atomicreminder.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderFirePolicyTest {
    private val due = 1_000L

    @Test
    fun firesWhenDueAndNotYetNotified() {
        assertTrue(ReminderFirePolicy.shouldFire(sample(), nowMillis = 1_000L))
        assertTrue(ReminderFirePolicy.shouldFire(sample(), nowMillis = 2_000L))
    }

    @Test
    fun doesNotRefireSameDueInstant() {
        val fired = sample().copy(lastFiredDueMillis = due)
        assertFalse(ReminderFirePolicy.shouldFire(fired, nowMillis = 5_000L))
    }

    @Test
    fun doesNotFireFutureOrCompletedOneOff() {
        assertFalse(ReminderFirePolicy.shouldFire(sample(), nowMillis = 500L))
        assertFalse(ReminderFirePolicy.shouldFire(sample().copy(completed = true), nowMillis = 2_000L))
    }

    @Test
    fun snoozeCreatesANewDueInstantThatCanFireAgain() {
        val snoozed = sample().copy(snoozedUntilMillis = 3_000L, lastFiredDueMillis = due)
        assertFalse(ReminderFirePolicy.shouldFire(snoozed, nowMillis = 2_000L))
        assertTrue(ReminderFirePolicy.shouldFire(snoozed, nowMillis = 3_000L))
    }

    private fun sample() = Reminder(
        id = 1,
        title = "Water",
        category = "Health",
        dueAtMillis = due,
        createdAtMillis = 0L,
    )
}
